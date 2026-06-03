using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;
using RestaurantAPI.Data;
using RestaurantAPI.Models;

namespace RestaurantAPI.Controllers
{
    [ApiController]
    [Route("api/[controller]")]
    public class AuthController : ControllerBase
    {
        private readonly AppDbContext _db;
        public AuthController(AppDbContext db) { _db = db; }

        // Отправить OTP код (тестовый — всегда 123456)
        [HttpPost("send-otp")]
        public async Task<IActionResult> SendOtp([FromBody] SendOtpRequest req)
        {
            // Удаляем старый код
            var old = await _db.OtpCodes
                .Where(o => o.Phone == req.Phone)
                .ToListAsync();
            _db.OtpCodes.RemoveRange(old);

            // Создаём новый тестовый код
            _db.OtpCodes.Add(new OtpCode
            {
                Phone = req.Phone,
                Code = "123456",
                CreatedAt = DateTime.UtcNow
            });
            await _db.SaveChangesAsync();
            return Ok(new { message = "Код отправлен" });
        }

        // Проверить OTP код
        [HttpPost("verify-otp")]
        public async Task<IActionResult> VerifyOtp([FromBody] VerifyOtpRequest req)
        {
            var otp = await _db.OtpCodes
                .FirstOrDefaultAsync(o => o.Phone == req.Phone && o.Code == req.Code);

            if (otp == null)
                return BadRequest(new { message = "Неверный код" });

            // Ищем профиль
            var profile = await _db.Profiles
                .FirstOrDefaultAsync(p => p.Phone == req.Phone);

            if (profile == null)
                return Ok(new { status = "new_user" });

            if (profile.RoleId != 1)
                return Ok(new { status = "staff", role_id = profile.RoleId });

            return Ok(new { status = "client", profile });
        }

        // Авторизация персонала по email + пароль
        [HttpPost("login-staff")]
        public async Task<IActionResult> LoginStaff([FromBody] LoginStaffRequest req)
        {
            var cred = await _db.EmployeeCredentials
                .FirstOrDefaultAsync(e => e.Email == req.Email && e.IsActive);

            if (cred == null)
                return Unauthorized(new { message = "Пользователь не найден" });

            bool valid = BCrypt.Net.BCrypt.Verify(req.Password, cred.PasswordHash);
            if (!valid)
                return Unauthorized(new { message = "Неверный пароль" });

            var profile = await _db.Profiles
                .FirstOrDefaultAsync(p => p.Id == cred.ProfileId);

            if (profile == null)
                return Unauthorized(new { message = "Профиль не найден" });

            // Проверяем телефон только если он передан (для Android)
            if (!string.IsNullOrEmpty(req.Phone) && profile.Phone != req.Phone)
                return Unauthorized(new { message = "Аккаунт не соответствует номеру телефона" });

            return Ok(new { status = "ok", profile });
        }

        // Регистрация нового клиента
        [HttpPost("register")]
        public async Task<IActionResult> Register([FromBody] RegisterRequest req)
        {
            var exists = await _db.Profiles
                .AnyAsync(p => p.Phone == req.Phone);
            if (exists)
                return BadRequest(new { message = "Номер уже зарегистрирован" });

            var profile = new Profile
            {
                Id = Guid.NewGuid(),
                Phone = req.Phone,
                FullName = req.FullName,
                Birthday = req.Birthday,
                RoleId = 1,
                CreatedAt = DateTime.UtcNow
            };
            _db.Profiles.Add(profile);
            await _db.SaveChangesAsync();

            return Ok(new { status = "ok", profile });
        }
    }

    public record SendOtpRequest(string Phone);
    public record VerifyOtpRequest(string Phone, string Code);
    public record LoginStaffRequest(string Phone, string Email, string Password);
    public record RegisterRequest(string Phone, string FullName, DateOnly? Birthday);
}