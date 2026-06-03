using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;
using RestaurantAPI.Data;
using RestaurantAPI.Models;

namespace RestaurantAPI.Controllers
{
    [ApiController]
    [Route("api/[controller]")]
    public class WaiterController : ControllerBase
    {
        private readonly AppDbContext _db;
        public WaiterController(AppDbContext db) { _db = db; }

        // GET /api/Waiter/tables — все столы с заказами
        [HttpGet("tables")]
        public async Task<IActionResult> GetTables()
        {
            var tables = await _db.RestaurantTables
                .OrderBy(t => t.TableNumber)
                .ToListAsync();

            var result = new List<object>();
            foreach (var t in tables)
            {
                // Ищем активный заказ на столе
                var order = await _db.Orders
                    .Where(o => o.TableId == t.Id && o.OrderStatusId != 5)
                    .OrderByDescending(o => o.CreatedAt)
                    .FirstOrDefaultAsync();

                result.Add(new
                {
                    id = t.Id,
                    table_number = t.TableNumber,
                    capacity = t.Capacity,
                    status = t.Status,
                    order_id = order?.Id,
                    order_status_id = order?.OrderStatusId
                });
            }
            return Ok(result);
        }

        // GET /api/Waiter/table/{tableId}/order — заказ стола
        [HttpGet("table/{tableId}/order")]
        public async Task<IActionResult> GetTableOrder(int tableId)
        {
            var order = await _db.Orders
                .Where(o => o.TableId == tableId && o.OrderStatusId != 5)
                .OrderByDescending(o => o.CreatedAt)
                .FirstOrDefaultAsync();

            if (order == null)
                return NotFound(new { message = "Активный заказ не найден" });

            var items = await _db.OrderItems
                .Where(i => i.OrderId == order.Id)
                .ToListAsync();

            var dishIds = items
                .Where(i => i.DishId.HasValue)
                .Select(i => i.DishId.Value)
                .Distinct().ToList();

            var dishes = await _db.Dishes
                .Where(d => dishIds.Contains(d.Id))
                .ToListAsync();

            var readinessNames = new Dictionary<int, string>
            {
                { 1, "Ожидает" }, { 2, "Готовится" },
                { 3, "Готово" },  { 4, "Подано" }
            };

            var statusNames = new Dictionary<int, string>
            {
                { 1, "Принят" }, { 2, "Готовится" },
                { 3, "Готов" },  { 4, "Подан" }, { 5, "Отменён" }
            };

            var itemsResult = items.Select(i => new {
                id = i.Id,
                dish_id = i.DishId,
                dish_name = dishes.FirstOrDefault(d => d.Id == i.DishId)?.Name ?? "—",
                dish_price = dishes.FirstOrDefault(d => d.Id == i.DishId)?.Price ?? 0,
                dish_photo = dishes.FirstOrDefault(d => d.Id == i.DishId)?.PhotoUrl,
                quantity = i.Quantity,
                readiness_status = readinessNames.ContainsKey(i.ReadinessStatusId ?? 0)
                                      ? readinessNames[i.ReadinessStatusId ?? 0] : "—",
                readiness_status_id = i.ReadinessStatusId
            });

            return Ok(new
            {
                order_id = order.Id,
                table_id = order.TableId,
                total_amount = order.TotalAmount,
                guests_count = order.GuestsCount,
                order_status = statusNames.ContainsKey(order.OrderStatusId ?? 0)
                                  ? statusNames[order.OrderStatusId ?? 0] : "—",
                order_status_id = order.OrderStatusId,
                items = itemsResult
            });
        }

        // PATCH /api/Waiter/item/{itemId}/serve — отметить блюдо как поданное
        [HttpPatch("item/{itemId}/serve")]
        public async Task<IActionResult> ServeItem(int itemId)
        {
            var item = await _db.OrderItems.FindAsync(itemId);
            if (item == null)
                return NotFound(new { message = "Позиция не найдена" });

            item.ReadinessStatusId = 4; // подано
            await _db.SaveChangesAsync();

            // Проверяем — все ли блюда поданы
            var allItems = await _db.OrderItems
                .Where(i => i.OrderId == item.OrderId)
                .ToListAsync();

            bool allServed = allItems.All(i => i.ReadinessStatusId == 4);
            if (allServed)
            {
                var order = await _db.Orders.FindAsync(item.OrderId);
                if (order != null)
                {
                    order.OrderStatusId = 4; // подан
                    var table = await _db.RestaurantTables.FindAsync(order.TableId);
                    if (table != null) table.Status = "free";
                    await _db.SaveChangesAsync();
                }
            }

            return Ok(new { message = "Блюдо отмечено как поданное" });
        }

        // GET /api/Waiter/calls — активные вызовы
        [HttpGet("calls")]
        public async Task<IActionResult> GetCalls()
        {
            var calls = await _db.WaiterCalls
                .Where(c => !c.IsAccepted)
                .OrderByDescending(c => c.CreatedAt)
                .ToListAsync();

            var callTypeNames = new Dictionary<int, string>
            {
                { 1, "Блюдо готово" },
                { 2, "Нужна помощь" },
                { 3, "Нужен счёт" }
            };

            var tableIds = calls
                .Where(c => c.TableId.HasValue)
                .Select(c => c.TableId.Value)
                .Distinct().ToList();

            var tables = await _db.RestaurantTables
                .Where(t => tableIds.Contains(t.Id))
                .ToListAsync();

            var result = calls.Select(c => new {
                id = c.Id,
                table_id = c.TableId,
                table_number = tables.FirstOrDefault(t => t.Id == c.TableId)?.TableNumber ?? 0,
                call_type_id = c.CallTypeId,
                call_type = callTypeNames.ContainsKey(c.CallTypeId ?? 0)
                               ? callTypeNames[c.CallTypeId ?? 0] : "—",
                is_accepted = c.IsAccepted,
                created_at = c.CreatedAt
            });

            return Ok(result);
        }

        // POST /api/Waiter/calls — создать вызов (от клиента)
        [HttpPost("calls")]
        public async Task<IActionResult> CreateCall([FromBody] CreateCallRequest req)
        {
            var call = new WaiterCall
            {
                TableId = req.TableId,
                CallTypeId = req.CallTypeId,
                OrderItemId = req.OrderItemId,
                IsAccepted = false,
                CreatedAt = DateTime.UtcNow
            };
            _db.WaiterCalls.Add(call);
            await _db.SaveChangesAsync();
            return Ok(new { message = "Вызов создан", id = call.Id });
        }

        // PATCH /api/Waiter/calls/{id}/accept — принять вызов
        [HttpPatch("calls/{id}/accept")]
        public async Task<IActionResult> AcceptCall(int id)
        {
            var call = await _db.WaiterCalls.FindAsync(id);
            if (call == null)
                return NotFound(new { message = "Вызов не найден" });

            call.IsAccepted = true;
            await _db.SaveChangesAsync();
            return Ok(new { message = "Вызов принят" });
        }

        // PATCH /api/Waiter/order/{orderId}/bill — выдать счёт
        [HttpPatch("order/{orderId}/bill")]
        public async Task<IActionResult> IssueBill(int orderId)
        {
            var order = await _db.Orders.FindAsync(orderId);
            if (order == null)
                return NotFound(new { message = "Заказ не найден" });

            order.PaymentStatusId = 2; // оплачен
            order.OrderStatusId = 4; // подан

            var table = await _db.RestaurantTables.FindAsync(order.TableId);
            if (table != null) table.Status = "free";

            await _db.SaveChangesAsync();
            return Ok(new { message = "Счёт выдан" });
        }

        // GET /api/Waiter/stats/{profileId} — статистика официанта за сегодня
        [HttpGet("stats/{profileId}")]
        public async Task<IActionResult> GetStats(Guid profileId)
        {
            var today = DateTime.UtcNow.Date;

            // Принятые вызовы за сегодня
            var callsAccepted = await _db.WaiterCalls
                .CountAsync(c => c.IsAccepted &&
                            c.CreatedAt.HasValue &&
                            c.CreatedAt.Value.Date == today);

            // Обслуженные столы за сегодня — заказы со статусом "Подан"
            var tablesServed = await _db.Orders
                .CountAsync(o => o.OrderStatusId == 4 &&
                            o.CreatedAt.HasValue &&
                            o.CreatedAt.Value.Date == today);

            return Ok(new
            {
                calls_accepted = callsAccepted,
                tables_served = tablesServed
            });
        }

    }


    public class CreateCallRequest
    {
        public int TableId { get; set; }
        public int CallTypeId { get; set; }
        public int? OrderItemId { get; set; }
    }
}