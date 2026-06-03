using System.ComponentModel.DataAnnotations.Schema;

namespace RestaurantAPI.Models
{
    [Table("promotions")]
    public class Promotion
    {
        [Column("id")] public int Id { get; set; }
        [Column("name")] public string Name { get; set; }
        [Column("description")] public string? Description { get; set; }
        [Column("photo_url")] public string? PhotoUrl { get; set; }
        [Column("is_active")] public bool IsActive { get; set; }
    }
}