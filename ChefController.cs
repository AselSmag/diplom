using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;
using RestaurantAPI.Data;
using RestaurantAPI.Models;

namespace RestaurantAPI.Controllers
{
    [ApiController]
    [Route("api/[controller]")]
    public class ChefController : ControllerBase
    {
        private readonly AppDbContext _db;
        public ChefController(AppDbContext db) { _db = db; }

        // GET /api/Chef/orders — лента активных заказов
        [HttpGet("orders")]
        public async Task<IActionResult> GetOrders()
        {
            var orders = await _db.Orders
                .Where(o => o.OrderStatusId == 1 || o.OrderStatusId == 2)
                .OrderBy(o => o.CreatedAt)
                .ToListAsync();

            var tableIds = orders
                .Where(o => o.TableId.HasValue)
                .Select(o => o.TableId.Value)
                .Distinct().ToList();

            var tables = await _db.RestaurantTables
                .Where(t => tableIds.Contains(t.Id))
                .ToListAsync();

            var readinessNames = new Dictionary<int, string>
            {
                { 1, "Ожидает" }, { 2, "Готовится" },
                { 3, "Готово" },  { 4, "Подано" }
            };

            var result = new List<object>();
            foreach (var order in orders)
            {
                var items = await _db.OrderItems
                    .Where(i => i.OrderId == order.Id
                             && i.ReadinessStatusId != 4) // не поданные
                    .ToListAsync();

                var dishIds = items
                    .Where(i => i.DishId.HasValue)
                    .Select(i => i.DishId.Value)
                    .Distinct().ToList();

                var dishes = await _db.Dishes
                    .Where(d => dishIds.Contains(d.Id))
                    .ToListAsync();

                var tableNumber = tables
                    .FirstOrDefault(t => t.Id == order.TableId)?.TableNumber ?? 0;

                var itemsResult = items.Select(i => new {
                    id = i.Id,
                    dish_id = i.DishId,
                    dish_name = dishes.FirstOrDefault(d => d.Id == i.DishId)?.Name ?? "—",
                    dish_photo = dishes.FirstOrDefault(d => d.Id == i.DishId)?.PhotoUrl,
                    quantity = i.Quantity,
                    client_comment = i.ClientComment,
                    readiness_status = readinessNames.ContainsKey(i.ReadinessStatusId ?? 0)
                                         ? readinessNames[i.ReadinessStatusId ?? 0] : "—",
                    readiness_status_id = i.ReadinessStatusId
                }).ToList();

                if (itemsResult.Any())
                {
                    result.Add(new
                    {
                        order_id = order.Id,
                        table_number = tableNumber,
                        created_at = order.CreatedAt,
                        items = itemsResult
                    });
                }
            }

            return Ok(result);
        }

        // PATCH /api/Chef/item/{itemId}/start — принять блюдо в работу
        [HttpPatch("item/{itemId}/start")]
        public async Task<IActionResult> StartItem(int itemId)
        {
            var item = await _db.OrderItems.FindAsync(itemId);
            if (item == null)
                return NotFound(new { message = "Позиция не найдена" });

            if (item.ReadinessStatusId != 1)
                return BadRequest(new { message = "Блюдо уже в работе" });

            item.ReadinessStatusId = 2; // готовится

            // Обновляем статус заказа на "Готовится"
            var order = await _db.Orders.FindAsync(item.OrderId);
            if (order != null && order.OrderStatusId == 1)
                order.OrderStatusId = 2;

            await _db.SaveChangesAsync();
            return Ok(new { message = "Блюдо принято в работу" });
        }

        // PATCH /api/Chef/item/{itemId}/ready — отметить готовность
        [HttpPatch("item/{itemId}/ready")]
        public async Task<IActionResult> MarkReady(int itemId)
        {
            var item = await _db.OrderItems.FindAsync(itemId);
            if (item == null)
                return NotFound(new { message = "Позиция не найдена" });

            item.ReadinessStatusId = 3; // готово

            // Создаём вызов официанту "Блюдо готово"
            _db.WaiterCalls.Add(new WaiterCall
            {
                TableId = (await _db.Orders.FindAsync(item.OrderId))?.TableId,
                CallTypeId = 1, // Блюдо готово
                OrderItemId = item.Id,
                IsAccepted = false,
                CreatedAt = DateTime.UtcNow
            });

            // Проверяем — все ли блюда готовы
            var allItems = await _db.OrderItems
                .Where(i => i.OrderId == item.OrderId)
                .ToListAsync();

            bool allReady = allItems.All(i =>
                i.Id == itemId || i.ReadinessStatusId >= 3);

            if (allReady)
            {
                var order = await _db.Orders.FindAsync(item.OrderId);
                if (order != null) order.OrderStatusId = 3; // готов
            }

            await _db.SaveChangesAsync();
            return Ok(new { message = "Блюдо готово, официант уведомлён" });
        }

        // GET /api/Chef/stoplist — все блюда
        [HttpGet("stoplist")]
        public async Task<IActionResult> GetStopList()
        {
            var dishes = await _db.Dishes
                .OrderBy(d => d.Name)
                .Select(d => new {
                    id = d.Id,
                    name = d.Name,
                    photo_url = d.PhotoUrl,
                    status_id = d.StatusId,
                    in_stop = d.StatusId == 2
                })
                .ToListAsync();
            return Ok(dishes);
        }

        // PATCH /api/Chef/dish/{dishId}/toggle-stop — переключить стоп-лист
        [HttpPatch("dish/{dishId}/toggle-stop")]
        public async Task<IActionResult> ToggleStop(int dishId)
        {
            var dish = await _db.Dishes.FindAsync(dishId);
            if (dish == null)
                return NotFound(new { message = "Блюдо не найдено" });

            dish.StatusId = dish.StatusId == 2 ? 1 : 2;
            await _db.SaveChangesAsync();

            return Ok(new
            {
                message = dish.StatusId == 2 ? "Блюдо в стоп-листе" : "Блюдо доступно",
                status_id = dish.StatusId
            });
        }

        // GET /api/Chef/stats/{profileId} — статистика повара за сегодня
        [HttpGet("stats/{profileId}")]
        public async Task<IActionResult> GetStats(Guid profileId)
        {
            var today = DateTime.UtcNow.Date;

            // Блюда со статусом "Готово" или "Подано" за сегодня
            var dishesCooked = await _db.OrderItems
                .Where(i => i.ReadinessStatusId >= 3)
                .Join(_db.Orders,
                      item => item.OrderId,
                      order => order.Id,
                      (item, order) => new { item, order })
                .CountAsync(x => x.order.CreatedAt.HasValue &&
                                 x.order.CreatedAt.Value.Date == today);

            return Ok(new { dishes_cooked = dishesCooked });
        }

    }
}