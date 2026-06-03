using System.ComponentModel.DataAnnotations.Schema;

namespace RestaurantAPI.Models
{
    [Table("dishes")]
    public class Dish
    {
        [Column("id")] public int Id { get; set; }
        [Column("category_id")] public int? CategoryId { get; set; }
        [Column("name")] public string Name { get; set; }
        [Column("description")] public string? Description { get; set; }
        [Column("price")] public decimal Price { get; set; }
        [Column("weight")] public int? Weight { get; set; }
        [Column("photo_url")] public string? PhotoUrl { get; set; }
        [Column("status_id")] public int? StatusId { get; set; }
        [Column("is_new")] public bool IsNew { get; set; }
        [Column("is_promo")] public bool IsPromo { get; set; }
    }
}