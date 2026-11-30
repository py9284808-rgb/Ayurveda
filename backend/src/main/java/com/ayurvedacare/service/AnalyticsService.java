package com.ayurvedacare.service;

import com.ayurvedacare.dto.AnalyticsDto;
import com.ayurvedacare.dto.ProductDto;
import com.ayurvedacare.model.Order;
import com.ayurvedacare.model.OrderItem;
import com.ayurvedacare.model.OrderStatus;
import com.ayurvedacare.model.Product;
import com.ayurvedacare.repository.OrderRepository;
import com.ayurvedacare.repository.ProductRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class AnalyticsService {

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;

    public AnalyticsService(OrderRepository orderRepository, ProductRepository productRepository) {
        this.orderRepository = orderRepository;
        this.productRepository = productRepository;
    }

    /**
     * Computes merchant sales KPIs & low-stock alerts (FR-32, FR-33)
     */
    public AnalyticsDto.MerchantMetricsDto getMerchantMetrics(Long businessId) {
        List<Order> orders = orderRepository.findByBusinessIdOrderByCreatedAtDesc(businessId);

        BigDecimal totalRevenue = BigDecimal.ZERO;
        long completedCount = 0;

        for (Order o : orders) {
            if (o.getOrderStatus() != OrderStatus.CANCELLED) {
                totalRevenue = totalRevenue.add(o.getTotalAmount());
            }
            if (o.getOrderStatus() == OrderStatus.DELIVERED) {
                completedCount++;
            }
        }

        long totalOrders = orders.size();
        long activeCustomers = orderRepository.countDistinctCustomersByBusinessId(businessId);
        BigDecimal aov = totalOrders > 0
                ? totalRevenue.divide(BigDecimal.valueOf(totalOrders), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        // Low stock warning threshold < 5 (FR-33)
        List<Product> lowStockEntities = productRepository.findByBusinessIdAndArchivedFalseAndStockQuantityLessThan(businessId, 5);
        List<ProductDto> lowStockDtos = lowStockEntities.stream().map(ProductDto::new).collect(Collectors.toList());

        AnalyticsDto.MerchantMetricsDto metrics = new AnalyticsDto.MerchantMetricsDto();
        metrics.setTotalGrossRevenue(totalRevenue);
        metrics.setTotalCompletedOrders(completedCount);
        metrics.setTotalOrders(totalOrders);
        metrics.setActiveCustomersCount(activeCustomers);
        metrics.setAverageOrderValue(aov);
        metrics.setLowStockItemCount(lowStockDtos.size());
        metrics.setLowStockProducts(lowStockDtos);

        return metrics;
    }

    /**
     * Generates downloadable UTF-8 CSV manifest of orders (FR-35 & Section 3.10)
     */
    public byte[] generateOrdersCsv(Long businessId) {
        List<Order> orders = orderRepository.findByBusinessIdOrderByCreatedAtDesc(businessId);
        StringBuilder sb = new StringBuilder();
        sb.append("OrderNumber,Date,Recipient,Items,TotalAmount,PaymentStatus,OrderStatus\n");

        for (Order o : orders) {
            String itemsSummary = o.getItems() != null
                    ? o.getItems().stream()
                        .map(i -> i.getFrozenProductName() + " (x" + i.getQuantity() + ")")
                        .collect(Collectors.joining("; "))
                    : "";

            sb.append("\"").append(o.getOrderNumber()).append("\",")
              .append("\"").append(o.getCreatedAt()).append("\",")
              .append("\"").append(escapeCsv(o.getShippingName())).append("\",")
              .append("\"").append(escapeCsv(itemsSummary)).append("\",")
              .append(o.getTotalAmount()).append(",")
              .append("\"").append(o.getPaymentStatus()).append("\",")
              .append("\"").append(o.getOrderStatus()).append("\"\n");
        }

        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    private String escapeCsv(String str) {
        if (str == null) return "";
        return str.replace("\"", "\"\"");
    }
}
