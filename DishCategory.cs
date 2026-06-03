using System.ComponentModel.DataAnnotations.Schema;

namespace RestaurantAPI.Models
{
    [Table("dish_categories")]
    public class DishCategory
    {
        [Column("id")] public int Id { get; set; }
        [Column("name")] public string Name { get; set; }
    }
}