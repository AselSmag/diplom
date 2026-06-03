using BCrypt.Net;
using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;
using RestaurantAPI.Data;
using RestaurantAPI.Models;

namespace RestaurantAPI.Controllers
{
    [ApiController]
    [Route("api/[controller]")]
    public class StaffController : ControllerBase
    {
        private readonly AppDbContext _db;
        public StaffController(AppDbContext db) { _db = db; }

        // Получить все профили персонала (роли 2,3,4)
        [HttpGet("profiles")]
        public async Task<IActionResult> GetProfiles()
        {
            var profiles = await _db.Profiles
                .Where(p => p.RoleId == 2 || p.RoleId == 3 || p.RoleId == 4)
                .OrderBy(p => p.FullName)
                .Select(p => new
                {
                    id = p.Id,
                    phone = p.Phone,
                    full_name = p.FullName,
                    role_id = p.RoleId
                })
                .ToListAsync();
            return Ok(profiles);
        }

        // Получить все учётные данные
        [HttpGet("credentials")]
        public async Task<IActionResult> GetCredentials()
        {
            var creds = await _db.EmployeeCredentials
                .Select(c => new
                {
                    id = c.Id,
                    profile_id = c.ProfileId,
                    email = c.Email,
                    is_active = c.IsActive
                })
                .ToListAsync();
            return Ok(creds);
        }

        // Создать нового сотрудника
        [HttpPost("create")]
        public async Task<IActionResult> Create([FromBody] StaffCreateRequest req)
        {
            if (await _db.EmployeeCredentials.AnyAsync(c => c.Email == req.Email))
                return BadRequest(new { message = "Сотрудник с таким email уже существует" });

            // Проверяем уникальность телефона
            if (!string.IsNullOrEmpty(req.Phone) &&
                await _db.Profiles.AnyAsync(p => p.Phone == req.Phone))
                return BadRequest(new { message = "Сотрудник с таким номером телефона уже существует" });

            var profile = new Profile
            {
                Id = Guid.NewGuid(),
                FullName = req.FullName,
                Phone = req.Phone,
                RoleId = req.RoleId,
                CreatedAt = DateTime.UtcNow
            };
            _db.Profiles.Add(profile);
            await _db.SaveChangesAsync();

            var cred = new EmployeeCredential
            {
                ProfileId = profile.Id,
                Email = req.Email,
                PasswordHash = BCrypt.Net.BCrypt.HashPassword(req.Password),
                IsActive = req.IsActive
            };
            _db.EmployeeCredentials.Add(cred);
            await _db.SaveChangesAsync();

            return Ok(new { message = "Сотрудник создан", id = profile.Id });
        }

        // Обновить сотрудника
        [HttpPut("update")]
        public async Task<IActionResult> Update([FromBody] StaffUpdateRequest req)
        {
            var profile = await _db.Profiles.FindAsync(req.ProfileId);
            if (profile == null)
                return NotFound(new { message = "Профиль не найден" });

            var cred = await _db.EmployeeCredentials.FindAsync(req.CredentialId);
            if (cred == null)
                return NotFound(new { message = "Учётные данные не найдены" });

            // Проверяем уникальность email (кроме текущего)
            if (await _db.EmployeeCredentials
                .AnyAsync(c => c.Email == req.Email && c.Id != req.CredentialId))
                return BadRequest(new { message = "Этот email уже занят" });

            // Обновляем профиль
            profile.FullName = req.FullName;
            profile.Phone = req.Phone;
            profile.RoleId = req.RoleId;

            // Обновляем учётные данные
            cred.Email = req.Email;
            cred.IsActive = req.IsActive;

            // Пароль меняем только если передан
            if (!string.IsNullOrEmpty(req.Password))
                cred.PasswordHash = BCrypt.Net.BCrypt.HashPassword(req.Password);

            await _db.SaveChangesAsync();
            return Ok(new { message = "Данные обновлены" });
        }

        // Удалить сотрудника
        [HttpDelete("delete/{profileId}")]
        public async Task<IActionResult> Delete(Guid profileId)
        {
            var profile = await _db.Profiles.FindAsync(profileId);
            if (profile == null)
                return NotFound(new { message = "Сотрудник не найден" });

            // Удаляем учётные данные (каскадно настроено в БД)
            var creds = _db.EmployeeCredentials
                .Where(c => c.ProfileId == profileId);
            _db.EmployeeCredentials.RemoveRange(creds);
            _db.Profiles.Remove(profile);

            await _db.SaveChangesAsync();
            return Ok(new { message = "Сотрудник удалён" });
        }
    }

    public record StaffCreateRequest(
        string FullName,
        string Phone,
        string Email,
        string Password,
        int RoleId,
        bool IsActive);

    public record StaffUpdateRequest(
    Guid ProfileId,      // ← было string, стало Guid
    int CredentialId,
    string FullName,
    string Phone,
    string Email,
    string? Password,
    int RoleId,
    bool IsActive);
}