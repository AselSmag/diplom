using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;
using RestaurantAPI.Data;
using RestaurantAPI.Models;

namespace RestaurantAPI.Controllers
{
    [ApiController]
    [Route("api/[controller]")]
    public class PromotionController : ControllerBase
    {
        private readonly AppDbContext _db;

        public PromotionController(AppDbContext db)
        {
            _db = db;
        }

        // GET /api/Promotion — все акции
        [HttpGet]
        public async Task<IActionResult> GetAll()
        {
            var promos = await _db.Promotions
                .OrderByDescending(p => p.IsActive)
                .ThenBy(p => p.Name)
                .Select(p => new {
                    id = p.Id,
                    name = p.Name,
                    description = p.Description,
                    photo_url = p.PhotoUrl,
                    is_active = p.IsActive
                })
                .ToListAsync();
            return Ok(promos);
        }

        // POST /api/Promotion — создать акцию
        [HttpPost]
        public async Task<IActionResult> Create([FromBody] PromotionRequest req)
        {
            if (string.IsNullOrWhiteSpace(req.Name))
                return BadRequest(new { message = "Введите название акции" });

            var promo = new Promotion
            {
                Name = req.Name.Trim(),
                Description = req.Description?.Trim(),
                PhotoUrl = req.PhotoUrl,
                IsActive = req.IsActive
            };

            _db.Promotions.Add(promo);
            await _db.SaveChangesAsync();
            return Ok(new { message = "Акция создана", id = promo.Id });
        }

        // PUT /api/Promotion/{id} — обновить акцию
        [HttpPut("{id}")]
        public async Task<IActionResult> Update(int id, [FromBody] PromotionRequest req)
        {
            if (string.IsNullOrWhiteSpace(req.Name))
                return BadRequest(new { message = "Введите название акции" });

            var promo = await _db.Promotions.FindAsync(id);
            if (promo == null)
                return NotFound(new { message = "Акция не найдена" });

            promo.Name = req.Name.Trim();
            promo.Description = req.Description?.Trim();
            promo.IsActive = req.IsActive;

            if (!string.IsNullOrEmpty(req.PhotoUrl))
                promo.PhotoUrl = req.PhotoUrl;

            await _db.SaveChangesAsync();
            return Ok(new { message = "Акция обновлена" });
        }

        // PATCH /api/Promotion/{id}/toggle — переключить is_active
        [HttpPatch("{id}/toggle")]
        public async Task<IActionResult> Toggle(int id)
        {
            var promo = await _db.Promotions.FindAsync(id);
            if (promo == null)
                return NotFound(new { message = "Акция не найдена" });

            promo.IsActive = !promo.IsActive;
            await _db.SaveChangesAsync();
            return Ok(new { message = promo.IsActive ? "Акция активирована" : "Акция деактивирована", is_active = promo.IsActive });
        }

        // DELETE /api/Promotion/{id} — удалить акцию
        [HttpDelete("{id}")]
        public async Task<IActionResult> Delete(int id)
        {
            var promo = await _db.Promotions.FindAsync(id);
            if (promo == null)
                return NotFound(new { message = "Акция не найдена" });

            // Удаляем фото с диска если есть
            if (!string.IsNullOrEmpty(promo.PhotoUrl))
            {
                var fileName = Path.GetFileName(promo.PhotoUrl);
                var filePath = Path.Combine("/data", "images", "promotions", fileName);
                if (System.IO.File.Exists(filePath))
                    System.IO.File.Delete(filePath);
            }

            _db.Promotions.Remove(promo);
            await _db.SaveChangesAsync();
            return Ok(new { message = "Акция удалена" });
        }

        // POST /api/Promotion/upload-photo — загрузка фото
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

            var folder = Path.Combine("/data", "images", "promotions");
            Directory.CreateDirectory(folder);

            var fileName = $"{Guid.NewGuid()}{ext}";
            var fullPath = Path.Combine(folder, fileName);

            using (var stream = new FileStream(fullPath, FileMode.Create))
                await file.CopyToAsync(stream);

            var url = $"https://restaurant-api-smagulovaasel.amvera.io/api/Promotion/photo/{fileName}";
            return Ok(new { url });
        }

        // GET /api/Promotion/photo/{fileName} — отдать фото
        [HttpGet("photo/{fileName}")]
        public IActionResult GetPhoto(string fileName)
        {
            var filePath = Path.Combine("/data", "images", "promotions", fileName);
            if (!System.IO.File.Exists(filePath))
                return NotFound();

            var ext = Path.GetExtension(fileName).ToLower();
            var contentType = ext == ".png" ? "image/png" : "image/jpeg";
            return PhysicalFile(filePath, contentType);
        }
    }

    public record PromotionRequest(
        string Name,
        string? Description,
        string? PhotoUrl,
        bool IsActive);
}