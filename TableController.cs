using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;
using RestaurantAPI.Data;
using RestaurantAPI.Models;

namespace RestaurantAPI.Controllers
{
    [ApiController]
    [Route("api/[controller]")]
    public class TableController : ControllerBase
    {
        private readonly AppDbContext _db;

        public TableController(AppDbContext db)
        {
            _db = db;
        }

        // GET /api/Table — все столы
        [HttpGet]
        public async Task<IActionResult> GetAll()
        {
            var tables = await _db.RestaurantTables
                .OrderBy(t => t.TableNumber)
                .Select(t => new {
                    id = t.Id,
                    table_number = t.TableNumber,
                    capacity = t.Capacity,
                    status = t.Status
                })
                .ToListAsync();
            return Ok(tables);
        }

        // POST /api/Table — добавить стол
        [HttpPost]
        public async Task<IActionResult> Create([FromBody] TableRequest req)
        {
            if (req.TableNumber <= 0)
                return BadRequest(new { message = "Номер стола должен быть больше нуля" });

            if (req.Capacity <= 0)
                return BadRequest(new { message = "Вместимость должна быть больше нуля" });

            if (await _db.RestaurantTables.AnyAsync(t => t.TableNumber == req.TableNumber))
                return BadRequest(new { message = $"Стол №{req.TableNumber} уже существует" });

            var table = new RestaurantTable
            {
                TableNumber = req.TableNumber,
                Capacity = req.Capacity,
                Status = "free"
            };

            _db.RestaurantTables.Add(table);
            await _db.SaveChangesAsync();
            return Ok(new { message = "Стол добавлен", id = table.Id });
        }

        // PUT /api/Table/{id} — обновить стол
        [HttpPut("{id}")]
        public async Task<IActionResult> Update(int id, [FromBody] TableRequest req)
        {
            if (req.TableNumber <= 0)
                return BadRequest(new { message = "Номер стола должен быть больше нуля" });

            if (req.Capacity <= 0)
                return BadRequest(new { message = "Вместимость должна быть больше нуля" });

            var table = await _db.RestaurantTables.FindAsync(id);
            if (table == null)
                return NotFound(new { message = "Стол не найден" });

            if (await _db.RestaurantTables.AnyAsync(
                t => t.TableNumber == req.TableNumber && t.Id != id))
                return BadRequest(new { message = $"Стол №{req.TableNumber} уже существует" });

            table.TableNumber = req.TableNumber;
            table.Capacity = req.Capacity;

            await _db.SaveChangesAsync();
            return Ok(new { message = "Стол обновлён" });
        }

        // PATCH /api/Table/{id}/status — изменить статус
        [HttpPatch("{id}/status")]
        public async Task<IActionResult> UpdateStatus(int id, [FromBody] TableStatusRequest req)
        {
            var allowed = new[] { "free", "occupied" };
            if (!allowed.Contains(req.Status))
                return BadRequest(new { message = "Допустимые статусы: free, occupied" });

            var table = await _db.RestaurantTables.FindAsync(id);
            if (table == null)
                return NotFound(new { message = "Стол не найден" });

            table.Status = req.Status;
            await _db.SaveChangesAsync();
            return Ok(new { message = "Статус обновлён", status = table.Status });
        }

        // DELETE /api/Table/{id} — удалить стол
        [HttpDelete("{id}")]
        public async Task<IActionResult> Delete(int id)
        {
            var table = await _db.RestaurantTables.FindAsync(id);
            if (table == null)
                return NotFound(new { message = "Стол не найден" });

            if (table.Status == "occupied")
                return BadRequest(new { message = "Нельзя удалить занятый стол" });

            _db.RestaurantTables.Remove(table);
            await _db.SaveChangesAsync();
            return Ok(new { message = "Стол удалён" });
        }
    }

    public record TableRequest(int TableNumber, int Capacity);

    public record TableStatusRequest(string Status);
}