using System.ComponentModel.DataAnnotations.Schema;

namespace RestaurantAPI.Models
{
    [Table("order_items")]
    public class OrderItem
    {
        [Column("id")] public int Id { get; set; }
        [Column("order_id")] public int? OrderId { get; set; }
        [Column("dish_id")] public int? DishId { get; set; }
        [Column("quantity")] public int? Quantity { get; set; }
        [Column("client_comment")] public string? ClientComment { get; set; }
        [Column("readiness_status_id")] public int? ReadinessStatusId { get; set; }
    }
}