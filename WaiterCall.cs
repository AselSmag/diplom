using System.ComponentModel.DataAnnotations.Schema;

namespace RestaurantAPI.Models
{
    [Table("waiter_calls")]
    public class WaiterCall
    {
        [Column("id")] public int Id { get; set; }
        [Column("table_id")] public int? TableId { get; set; }
        [Column("call_type_id")] public int? CallTypeId { get; set; }
        [Column("order_item_id")] public int? OrderItemId { get; set; }
        [Column("is_accepted")] public bool IsAccepted { get; set; }
        [Column("created_at")] public DateTime? CreatedAt { get; set; }
    }
}