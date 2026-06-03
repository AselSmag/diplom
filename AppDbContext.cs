using Microsoft.EntityFrameworkCore;
using RestaurantAPI.Models;

namespace RestaurantAPI.Data
{
    public class AppDbContext : DbContext
    {
        public AppDbContext(DbContextOptions<AppDbContext> options) : base(options) { }

        public DbSet<Profile> Profiles { get; set; }
        public DbSet<OtpCode> OtpCodes { get; set; }
        public DbSet<EmployeeCredential> EmployeeCredentials { get; set; }
        public DbSet<DishCategory> DishCategories { get; set; }  
        public DbSet<Dish> Dishes { get; set; }
        public DbSet<Promotion> Promotions { get; set; }
        public DbSet<RestaurantTable> RestaurantTables { get; set; }
        public DbSet<Order> Orders { get; set; }
        public DbSet<OrderItem> OrderItems { get; set; }
        public DbSet<WaiterCall> WaiterCalls { get; set; }
    }
}