using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;
using RestaurantAPI.Data;

namespace RestaurantAPI.Controllers
{
    [ApiController]
    [Route("api/[controller]")]
    public class AnalyticsController : ControllerBase
    {
        private readonly AppDbContext _db;

        public AnalyticsController(AppDbContext db)
        {
            _db = db;
        }

        // GET /api/Analytics/summary?days=7
        // Общая сводка за период
        [HttpGet("summary")]
        public async Task<IActionResult> GetSummary([FromQuery] int days = 7)
        {
            var from = DateTime.UtcNow.AddDays(-days);

            var orders = await _db.Orders
                .Where(o => o.CreatedAt >= from)
                .ToListAsync();

            var totalOrders = orders.Count;
            var totalRevenue = orders
                .Where(o => o.PaymentStatusId == 2)
                .Sum(o => o.TotalAmount ?? 0);
            var avgCheck = totalOrders > 0
                ? orders.Average(o => o.TotalAmount ?? 0)
                : 0;
            var cancelledCount = orders.Count(o => o.OrderStatusId == 5);

            var tablesOccupied = await _db.RestaurantTables
                .CountAsync(t => t.Status == "occupied");
            var tablesTotal = await _db.RestaurantTables.CountAsync();

            return Ok(new
            {
                total_orders = totalOrders,
                total_revenue = Math.Round(totalRevenue, 2),
                avg_check = Math.Round(avgCheck, 2),
                cancelled_count = cancelledCount,
                tables_occupied = tablesOccupied,
                tables_total = tablesTotal,
                period_days = days
            });
        }

        // GET /api/Analytics/orders-by-status
        // Количество заказов по статусам
        [HttpGet("orders-by-status")]
        public async Task<IActionResult> GetOrdersByStatus([FromQuery] int days = 7)
        {
            var from = DateTime.UtcNow.AddDays(-days);

            var statusNames = new Dictionary<int, string>
            {
                { 1, "Принят" },
                { 2, "Готовится" },
                { 3, "Готов" },
                { 4, "Подан" },
                { 5, "Отменён" }
            };

            var result = await _db.Orders
                .Where(o => o.CreatedAt >= from && o.OrderStatusId != null)
                .GroupBy(o => o.OrderStatusId)
                .Select(g => new {
                    status_id = g.Key,
                    count = g.Count()
                })
                .ToListAsync();

            var mapped = result.Select(r => new {
                status_id = r.status_id,
                status_name = statusNames.ContainsKey(r.status_id ?? 0)
                              ? statusNames[r.status_id ?? 0] : "Неизвестно",
                count = r.count
            });

            return Ok(mapped);
        }

        // GET /api/Analytics/orders-by-day?days=7
        // Динамика заказов по дням
        [HttpGet("orders-by-day")]
        public async Task<IActionResult> GetOrdersByDay([FromQuery] int days = 7)
        {
            var from = DateTime.UtcNow.AddDays(-days).Date;

            var orders = await _db.Orders
                .Where(o => o.CreatedAt >= from)
                .ToListAsync();

            var result = orders
                .GroupBy(o => o.CreatedAt.HasValue
                    ? o.CreatedAt.Value.Date
                    : DateTime.MinValue.Date)
                .OrderBy(g => g.Key)
                .Select(g => new {
                    date = g.Key.ToString("dd.MM"),
                    count = g.Count(),
                    revenue = Math.Round(g.Sum(o => o.TotalAmount ?? 0), 2)
                })
                .ToList();

            return Ok(result);
        }

        // GET /api/Analytics/top-dishes?limit=5
        // Топ популярных блюд
        [HttpGet("top-dishes")]
        public async Task<IActionResult> GetTopDishes([FromQuery] int limit = 5)
        {
            var result = await _db.OrderItems
                .Where(oi => oi.DishId != null)
                .GroupBy(oi => oi.DishId)
                .Select(g => new {
                    dish_id = g.Key,
                    quantity = g.Sum(oi => oi.Quantity ?? 0)
                })
                .OrderByDescending(x => x.quantity)
                .Take(limit)
                .ToListAsync();

            var dishIds = result.Select(r => r.dish_id).ToList();
            var dishes = await _db.Dishes
                .Where(d => dishIds.Contains(d.Id))
                .ToListAsync();

            var mapped = result.Select(r => new {
                dish_id = r.dish_id,
                dish_name = dishes.FirstOrDefault(d => d.Id == r.dish_id)?.Name ?? "—",
                quantity = r.quantity
            });

            return Ok(mapped);
        }

        // GET /api/Analytics/staff-summary
        // Сводка по персоналу
        [HttpGet("staff-summary")]
        public async Task<IActionResult> GetStaffSummary()
        {
            var roleNames = new Dictionary<int, string>
            {
                { 2, "Администраторы" },
                { 3, "Повара" },
                { 4, "Официанты" }
            };

            var result = await _db.Profiles
                .Where(p => p.RoleId == 2 || p.RoleId == 3 || p.RoleId == 4)
                .GroupBy(p => p.RoleId)
                .Select(g => new {
                    role_id = g.Key,
                    count = g.Count()
                })
                .ToListAsync();

            var mapped = result.Select(r => new {
                role_id = r.role_id,
                role_name = roleNames.ContainsKey(r.role_id ?? 0)
                            ? roleNames[r.role_id ?? 0] : "Неизвестно",
                count = r.count
            });

            return Ok(mapped);
        }

        // GET /api/Analytics/menu-summary
        // Сводка по меню
        [HttpGet("menu-summary")]
        public async Task<IActionResult> GetMenuSummary()
        {
            var totalDishes = await _db.Dishes.CountAsync();
            var stopListDishes = await _db.Dishes.CountAsync(d => d.StatusId == 2);
            var newDishes = await _db.Dishes.CountAsync(d => d.IsNew);
            var promoDishes = await _db.Dishes.CountAsync(d => d.IsPromo);
            var totalCategories = await _db.DishCategories.CountAsync();

            return Ok(new
            {
                total_dishes = totalDishes,
                stop_list_dishes = stopListDishes,
                new_dishes = newDishes,
                promo_dishes = promoDishes,
                total_categories = totalCategories
            });
        }
    }
}