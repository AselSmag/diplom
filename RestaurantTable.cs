using System.ComponentModel.DataAnnotations.Schema;

namespace RestaurantAPI.Models
{
    [Table("restaurant_tables")]
    public class RestaurantTable
    {
        [Column("id")] public int Id { get; set; }
        [Column("table_number")] public int TableNumber { get; set; }
        [Column("capacity")] public int Capacity { get; set; }
        [Column("status")] public string Status { get; set; } = "free";
    }
}