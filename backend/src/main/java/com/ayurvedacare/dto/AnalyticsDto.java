package com.ayurvedacare.dto;

import java.math.BigDecimal;
import java.util.List;

public class AnalyticsDto {

    public static class MerchantMetricsDto {
        private BigDecimal totalGrossRevenue;
        private long totalCompletedOrders;
        private long totalOrders;
        private long activeCustomersCount;
        private BigDecimal averageOrderValue;
        private int lowStockItemCount;
        private List<ProductDto> lowStockProducts;

        public BigDecimal getTotalGrossRevenue() { return totalGrossRevenue; }
        public void setTotalGrossRevenue(BigDecimal totalGrossRevenue) { this.totalGrossRevenue = totalGrossRevenue; }

        public long getTotalCompletedOrders() { return totalCompletedOrders; }
        public void setTotalCompletedOrders(long totalCompletedOrders) { this.totalCompletedOrders = totalCompletedOrders; }

        public long getTotalOrders() { return totalOrders; }
        public void setTotalOrders(long totalOrders) { this.totalOrders = totalOrders; }

        public long getActiveCustomersCount() { return activeCustomersCount; }
        public void setActiveCustomersCount(long activeCustomersCount) { this.activeCustomersCount = activeCustomersCount; }

        public BigDecimal getAverageOrderValue() { return averageOrderValue; }
        public void setAverageOrderValue(BigDecimal averageOrderValue) { this.averageOrderValue = averageOrderValue; }

        public int getLowStockItemCount() { return lowStockItemCount; }
        public void setLowStockItemCount(int lowStockItemCount) { this.lowStockItemCount = lowStockItemCount; }

        public List<ProductDto> getLowStockProducts() { return lowStockProducts; }
        public void setLowStockProducts(List<ProductDto> lowStockProducts) { this.lowStockProducts = lowStockProducts; }
    }

    public static class PlatformTelemetryDto {
        private long totalBusinesses;
        private long activeStorefronts;
        private long totalOrders;
        private long totalUsers;
        private long totalAiRequests;

        public long getTotalBusinesses() { return totalBusinesses; }
        public void setTotalBusinesses(long totalBusinesses) { this.totalBusinesses = totalBusinesses; }

        public long getActiveStorefronts() { return activeStorefronts; }
        public void setActiveStorefronts(long activeStorefronts) { this.activeStorefronts = activeStorefronts; }

        public long getTotalOrders() { return totalOrders; }
        public void setTotalOrders(long totalOrders) { this.totalOrders = totalOrders; }

        public long getTotalUsers() { return totalUsers; }
        public void setTotalUsers(long totalUsers) { this.totalUsers = totalUsers; }

        public long getTotalAiRequests() { return totalAiRequests; }
        public void setTotalAiRequests(long totalAiRequests) { this.totalAiRequests = totalAiRequests; }
    }
}
