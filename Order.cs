using System.ComponentModel.DataAnnotations.Schema;

namespace RestaurantAPI.Models
{
    [Table("orders")]
    public class Order
    {
        [Column("id")] public int Id { get; set; }
        [Column("client_profile_id")] public Guid? ClientProfileId { get; set; }
        [Column("table_id")] public int? TableId { get; set; }
        [Column("created_at")] public DateTime? CreatedAt { get; set; }
        [Column("total_amount")] public decimal? TotalAmount { get; set; }
        [Column("order_status_id")] public int? OrderStatusId { get; set; }
        [Column("payment_status_id")] public int? PaymentStatusId { get; set; }
        [Column("guests_count")] public int? GuestsCount { get; set; }
    }
}