using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;
using RestaurantAPI.Data;
using RestaurantAPI.Models;
using System.Text.Json.Serialization;

namespace RestaurantAPI.Controllers
{
    [ApiController]
    [Route("api/[controller]")]
    public class OrderController : ControllerBase
    {
        private readonly AppDbContext _db;

        public OrderController(AppDbContext db)
        {
            _db = db;
        }

        // POST /api/Order — создать заказ
        [HttpPost]
        public async Task<IActionResult> Create([FromBody] CreateOrderRequest req)
        {
            if (req.Items == null || req.Items.Count == 0)
                return BadRequest(new { message = "Заказ не может быть пустым" });

            if (req.TableId <= 0)
                return BadRequest(new { message = "Выберите стол" });

            // Проверяем что стол существует
            var table = await _db.RestaurantTables.FindAsync(req.TableId);
            if (table == null)
                return NotFound(new { message = "Стол не найден" });

            // Создаём заказ
            // Парсим profileId из строки
            Guid? clientProfileId = null;
            if (!string.IsNullOrEmpty(req.ClientProfileId) &&
                Guid.TryParse(req.ClientProfileId, out Guid parsedGuid))
            {
                clientProfileId = parsedGuid;
            }

            var order = new Order
            {
                ClientProfileId = clientProfileId,
                TableId = req.TableId,
                CreatedAt = DateTime.UtcNow,
                TotalAmount = req.TotalAmount,
                GuestsCount = req.GuestsCount,
                OrderStatusId = 1,
                PaymentStatusId = 1
            };

            _db.Orders.Add(order);
            await _db.SaveChangesAsync();

            // Добавляем позиции заказа
            foreach (var item in req.Items)
            {
                var orderItem = new OrderItem
                {
                    OrderId = order.Id,
                    DishId = item.DishId,
                    Quantity = item.Quantity,
                    ClientComment = item.ClientComment,
                    ReadinessStatusId = 1 // waiting
                };
                _db.OrderItems.Add(orderItem);
            }

            // Помечаем стол как занятый
            table.Status = "occupied";

            await _db.SaveChangesAsync();

            return Ok(new { message = "Заказ создан", id = order.Id });
        }

        // GET /api/Order/{id} — получить заказ по id
        [HttpGet("{id}")]
        public async Task<IActionResult> GetById(int id)
        {
            var order = await _db.Orders.FindAsync(id);
            if (order == null)
                return NotFound(new { message = "Заказ не найден" });

            var items = await _db.OrderItems
                .Where(i => i.OrderId == id)
                .ToListAsync();

            // Получаем названия блюд
            var dishIds = items
                .Where(i => i.DishId.HasValue)
                .Select(i => i.DishId.Value)
                .Distinct()
                .ToList();

            var dishes = await _db.Dishes
                .Where(d => dishIds.Contains(d.Id))
                .ToListAsync();

            var statusNames = new Dictionary<int, string>
            {
                { 1, "Принят" },
                { 2, "Готовится" },
                { 3, "Готов" },
                { 4, "Подан" },
                { 5, "Отменён" }
            };

            var readinessNames = new Dictionary<int, string>
            {
                { 1, "Ожидает" },
                { 2, "Готовится" },
                { 3, "Готово" },
                { 4, "Подано" }
            };

            var itemsResult = items.Select(i => new {
                id = i.Id,
                dish_id = i.DishId,
                dish_name = dishes.FirstOrDefault(d => d.Id == i.DishId)?.Name ?? "—",
                quantity = i.Quantity,
                client_comment = i.ClientComment,
                readiness_status = readinessNames.ContainsKey(i.ReadinessStatusId ?? 0)
                                    ? readinessNames[i.ReadinessStatusId ?? 0] : "—"
            });

            return Ok(new
            {
                id = order.Id,
                table_id = order.TableId,
                created_at = order.CreatedAt,
                total_amount = order.TotalAmount,
                guests_count = order.GuestsCount,
                order_status = statusNames.ContainsKey(order.OrderStatusId ?? 0)
                                  ? statusNames[order.OrderStatusId ?? 0] : "—",
                order_status_id = order.OrderStatusId,
                payment_status_id = order.PaymentStatusId,
                items = itemsResult
            });
        }

        // GET /api/Order/client/{profileId} — последний активный заказ клиента
        [HttpGet("client/{profileId}")]
        public async Task<IActionResult> GetActiveByClient(Guid profileId)
        {
            var order = await _db.Orders
                .Where(o => o.ClientProfileId == profileId
                         && o.OrderStatusId != 5) // не отменён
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
                .Distinct()
                .ToList();

            var dishes = await _db.Dishes
                .Where(d => dishIds.Contains(d.Id))
                .ToListAsync();

            var readinessNames = new Dictionary<int, string>
            {
                { 1, "Ожидает" },
                { 2, "Готовится" },
                { 3, "Готово" },
                { 4, "Подано" }
            };

            var statusNames = new Dictionary<int, string>
            {
                { 1, "Принят" },
                { 2, "Готовится" },
                { 3, "Готов" },
                { 4, "Подан" },
                { 5, "Отменён" }
            };

            var itemsResult = items.Select(i => new {
                id = i.Id,
                dish_id = i.DishId,
                dish_name = dishes.FirstOrDefault(d => d.Id == i.DishId)?.Name ?? "—",
                quantity = i.Quantity,
                client_comment = i.ClientComment,
                readiness_status = readinessNames.ContainsKey(i.ReadinessStatusId ?? 0)
                                   ? readinessNames[i.ReadinessStatusId ?? 0] : "—",
                readiness_status_id = i.ReadinessStatusId
            });

            return Ok(new
            {
                id = order.Id,
                table_id = order.TableId,
                created_at = order.CreatedAt,
                total_amount = order.TotalAmount,
                guests_count = order.GuestsCount,
                order_status = statusNames.ContainsKey(order.OrderStatusId ?? 0)
                                   ? statusNames[order.OrderStatusId ?? 0] : "—",
                order_status_id = order.OrderStatusId,
                payment_status_id = order.PaymentStatusId,
                items = itemsResult
            });
        }

        // PATCH /api/Order/{id}/status — обновить статус заказа
        [HttpPatch("{id}/status")]
        public async Task<IActionResult> UpdateStatus(int id,
            [FromBody] OrderStatusRequest req)
        {
            var order = await _db.Orders.FindAsync(id);
            if (order == null)
                return NotFound(new { message = "Заказ не найден" });

            order.OrderStatusId = req.OrderStatusId;

            // Если заказ подан или отменён — освобождаем стол
            if (req.OrderStatusId == 4 || req.OrderStatusId == 5)
            {
                var table = await _db.RestaurantTables.FindAsync(order.TableId);
                if (table != null) table.Status = "free";
            }

            await _db.SaveChangesAsync();
            return Ok(new { message = "Статус обновлён" });
        }

        // GET /api/Order/client/{profileId}/history — история заказов клиента
        [HttpGet("client/{profileId}/history")]
        public async Task<IActionResult> GetHistory(Guid profileId)
        {
            var orders = await _db.Orders
                .Where(o => o.ClientProfileId == profileId)
                .OrderByDescending(o => o.CreatedAt)
                .ToListAsync();

            var statusNames = new Dictionary<int, string>
    {
        { 1, "Принят" }, { 2, "Готовится" },
        { 3, "Готов" },  { 4, "Подан" }, { 5, "Отменён" }
    };

            var result = orders.Select(o => new {
                id = o.Id,
                created_at = o.CreatedAt,
                total_amount = o.TotalAmount,
                order_status = statusNames.ContainsKey(o.OrderStatusId ?? 0)
                               ? statusNames[o.OrderStatusId ?? 0] : "—",
                order_status_id = o.OrderStatusId
            });

            return Ok(result);
        }

    }

    // ── DTO ──────────────────────────────────────────────────────────────────

    public class CreateOrderRequest
    {
        public string? ClientProfileId { get; set; }
        public int TableId { get; set; }
        public decimal TotalAmount { get; set; }
        public int GuestsCount { get; set; }
        public List<OrderItemRequest> Items { get; set; } = new();
    }

    public class OrderItemRequest
    {
        public int DishId { get; set; }
        public int Quantity { get; set; }
        public string? ClientComment { get; set; }
    }

    public class OrderStatusRequest
    {
        public int OrderStatusId { get; set; }
    }
}