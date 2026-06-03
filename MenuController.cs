using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;
using RestaurantAPI.Data;
using RestaurantAPI.Models;

namespace RestaurantAPI.Controllers
{
    [ApiController]
    [Route("api/[controller]")]
    public class MenuController : ControllerBase
    {
        private readonly AppDbContext _db;
        private readonly IWebHostEnvironment _env;

        public MenuController(AppDbContext db, IWebHostEnvironment env)
        {
            _db = db;
            _env = env;
        }

        // ── КАТЕГОРИИ ────────────────────────────────────────────────────────

        [HttpGet("categories")]
        public async Task<IActionResult> GetCategories()
        {
            var cats = await _db.DishCategories
                .OrderBy(c => c.Name)
                .Select(c => new { id = c.Id, name = c.Name })
                .ToListAsync();
            return Ok(cats);
        }

        [HttpPost("categories")]
        public async Task<IActionResult> CreateCategory([FromBody] CategoryRequest req)
        {
            if (string.IsNullOrWhiteSpace(req.Name))
                return BadRequest(new { message = "Введите название категории" });

            if (await _db.DishCategories.AnyAsync(c => c.Name == req.Name))
                return BadRequest(new { message = "Категория с таким названием уже существует" });

            var cat = new DishCategory { Name = req.Name.Trim() };
            _db.DishCategories.Add(cat);
            await _db.SaveChangesAsync();
            return Ok(new { id = cat.Id, name = cat.Name });
        }

        [HttpPut("categories/{id}")]
        public async Task<IActionResult> UpdateCategory(int id, [FromBody] CategoryRequest req)
        {
            if (string.IsNullOrWhiteSpace(req.Name))
                return BadRequest(new { message = "Введите название категории" });

            var cat = await _db.DishCategories.FindAsync(id);
            if (cat == null)
                return NotFound(new { message = "Категория не найдена" });

            if (await _db.DishCategories.AnyAsync(c => c.Name == req.Name && c.Id != id))
                return BadRequest(new { message = "Категория с таким названием уже существует" });

            cat.Name = req.Name.Trim();
            await _db.SaveChangesAsync();
            return Ok(new { id = cat.Id, name = cat.Name });
        }

        [HttpDelete("categories/{id}")]
        public async Task<IActionResult> DeleteCategory(int id)
        {
            var cat = await _db.DishCategories.FindAsync(id);
            if (cat == null)
                return NotFound(new { message = "Категория не найдена" });

            bool hasDishes = await _db.Dishes.AnyAsync(d => d.CategoryId == id);
            if (hasDishes)
                return BadRequest(new { message = "Нельзя удалить категорию с блюдами. Сначала удалите или переместите блюда." });

            _db.DishCategories.Remove(cat);
            await _db.SaveChangesAsync();
            return Ok(new { message = "Категория удалена" });
        }

        // ── БЛЮДА ────────────────────────────────────────────────────────────

        [HttpGet("dishes")]
        public async Task<IActionResult> GetDishes([FromQuery] int? categoryId)
        {
            var query = _db.Dishes.AsQueryable();

            if (categoryId.HasValue)
                query = query.Where(d => d.CategoryId == categoryId.Value);

            var dishes = await query
                .OrderBy(d => d.Name)
                .Select(d => new {
                    id = d.Id,
                    category_id = d.CategoryId,
                    name = d.Name,
                    description = d.Description,
                    price = d.Price,
                    weight = d.Weight,
                    photo_url = d.PhotoUrl,
                    status_id = d.StatusId,
                    is_new = d.IsNew,
                    is_promo = d.IsPromo
                })
                .ToListAsync();

            return Ok(dishes);
        }

        [HttpPost("dishes")]
        public async Task<IActionResult> CreateDish([FromBody] DishRequest req)
        {
            if (string.IsNullOrWhiteSpace(req.Name))
                return BadRequest(new { message = "Введите название блюда" });

            if (req.Price <= 0)
                return BadRequest(new { message = "Цена должна быть больше нуля" });

            var dish = new Dish
            {
                CategoryId = req.CategoryId,
                Name = req.Name.Trim(),
                Description = req.Description?.Trim(),
                Price = req.Price,
                Weight = req.Weight,
                PhotoUrl = req.PhotoUrl,
                StatusId = req.StatusId ?? 1,
                IsNew = req.IsNew,
                IsPromo = req.IsPromo
            };

            _db.Dishes.Add(dish);
            await _db.SaveChangesAsync();
            return Ok(new { message = "Блюдо добавлено", id = dish.Id });
        }

        [HttpPut("dishes/{id}")]
        public async Task<IActionResult> UpdateDish(int id, [FromBody] DishRequest req)
        {
            if (string.IsNullOrWhiteSpace(req.Name))
                return BadRequest(new { message = "Введите название блюда" });

            if (req.Price <= 0)
                return BadRequest(new { message = "Цена должна быть больше нуля" });

            var dish = await _db.Dishes.FindAsync(id);
            if (dish == null)
                return NotFound(new { message = "Блюдо не найдено" });

            dish.CategoryId = req.CategoryId;
            dish.Name = req.Name.Trim();
            dish.Description = req.Description?.Trim();
            dish.Price = req.Price;
            dish.Weight = req.Weight;
            dish.StatusId = req.StatusId ?? dish.StatusId;
            dish.IsNew = req.IsNew;
            dish.IsPromo = req.IsPromo;

            // Фото меняем только если передано новое
            if (!string.IsNullOrEmpty(req.PhotoUrl))
                dish.PhotoUrl = req.PhotoUrl;

            await _db.SaveChangesAsync();
            return Ok(new { message = "Блюдо обновлено" });
        }

        [HttpDelete("dishes/{id}")]
        public async Task<IActionResult> DeleteDish(int id)
        {
            var dish = await _db.Dishes.FindAsync(id);
            if (dish == null)
                return NotFound(new { message = "Блюдо не найдено" });

            // Удаляем фото с диска если есть
            if (!string.IsNullOrEmpty(dish.PhotoUrl))
            {
                var fileName = Path.GetFileName(dish.PhotoUrl);
                var filePath = Path.Combine(_env.WebRootPath ?? "wwwroot",
                                            "images", "dishes", fileName);
                if (System.IO.File.Exists(filePath))
                    System.IO.File.Delete(filePath);
            }

            _db.Dishes.Remove(dish);
            await _db.SaveChangesAsync();
            return Ok(new { message = "Блюдо удалено" });
        }

        // ── ЗАГРУЗКА ФОТО ────────────────────────────────────────────────────

        [HttpPost("upload-photo")]
        public async Task<IActionResult> UploadPhoto(IFormFile file)
        {
            if (file == null || file.Length == 0)
                return BadRequest(new { message = "Файл не выбран" });

            var allowed = new[] { ".jpg", ".jpeg", ".png" };
            var ext = Path.GetExtension(file.FileName).ToLower();
            if (!allowed.Contains(ext))
                return BadRequest(new { message = "Допустимые форматы: JPG, PNG" });

            if (file.Length > 2 * 1024 * 1024)
                return BadRequest(new { message = "Файл слишком большой. Максимум 2 MB" });

            var folder = Path.Combine("/data", "images", "dishes");
            Directory.CreateDirectory(folder);

            var fileName = $"{Guid.NewGuid()}{ext}";
            var fullPath = Path.Combine(folder, fileName);

            using (var stream = new FileStream(fullPath, FileMode.Create))
                await file.CopyToAsync(stream);

            var url = $"https://restaurant-api-smagulovaasel.amvera.io/api/Menu/photo/{fileName}";
            return Ok(new { url });
        }

        [HttpGet("photo/{fileName}")]
        public IActionResult GetPhoto(string fileName)
        {
            var filePath = Path.Combine("/data", "images", "dishes", fileName);
            if (!System.IO.File.Exists(filePath))
                return NotFound();

            var ext = Path.GetExtension(fileName).ToLower();
            var contentType = ext == ".png" ? "image/png" : "image/jpeg";
            return PhysicalFile(filePath, contentType);
        }
    }

    // ── DTO ──────────────────────────────────────────────────────────────────

    public record CategoryRequest(string Name);

    public record DishRequest(
        int? CategoryId,
        string Name,
        string? Description,
        decimal Price,
        int? Weight,
        string? PhotoUrl,
        int? StatusId,
        bool IsNew,
        bool IsPromo);
}