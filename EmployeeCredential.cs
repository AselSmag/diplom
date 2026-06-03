using System.ComponentModel.DataAnnotations;
using System.ComponentModel.DataAnnotations.Schema;

namespace RestaurantAPI.Models
{
    [Table("employee_credentials")]
    public class EmployeeCredential
    {
        [Key]
        [Column("id")]
        public int Id { get; set; }

        [Column("profile_id")]
        public Guid? ProfileId { get; set; }

        [Column("email")]
        public string Email { get; set; } = null!;

        [Column("password_hash")]
        public string PasswordHash { get; set; } = null!;

        [Column("is_active")]
        public bool IsActive { get; set; } = true;
    }
}