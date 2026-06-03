using System.ComponentModel.DataAnnotations;
using System.ComponentModel.DataAnnotations.Schema;

namespace RestaurantAPI.Models
{
    [Table("profiles")]
    public class Profile
    {
        [Key]
        [Column("id")]
        public Guid Id { get; set; }

        [Column("phone")]
        public string? Phone { get; set; }

        [Column("full_name")]
        public string? FullName { get; set; }

        [Column("birthday")]
        public DateOnly? Birthday { get; set; }

        [Column("role_id")]
        public int? RoleId { get; set; }

        [Column("created_at")]
        public DateTime? CreatedAt { get; set; }
    }
}