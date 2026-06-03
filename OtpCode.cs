using System.ComponentModel.DataAnnotations;
using System.ComponentModel.DataAnnotations.Schema;

namespace RestaurantAPI.Models
{
    [Table("otp_codes")]
    public class OtpCode
    {
        [Key]
        [Column("id")]
        public long Id { get; set; }

        [Column("phone")]
        public string Phone { get; set; } = null!;

        [Column("code")]
        public string Code { get; set; } = null!;

        [Column("created_at")]
        public DateTime? CreatedAt { get; set; }
    }
}