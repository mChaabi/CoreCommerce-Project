package OpenStore.OpenStore.dto;


import OpenStore.OpenStore.enums.OrderStatus;
import OpenStore.OpenStore.enums.PaymentMethod;
import OpenStore.OpenStore.enums.PaymentStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class OrderDtos {

    private OrderDtos() {}

    public record OrderItemRequest(
            @NotNull(message = "Product ID is required")
            @Positive(message = "Product ID must be positive")
            Long variantId,

            @NotNull(message = "Quantity is required")
            @Min(value = 1, message = "Quantity must be at least 1")
            @Max(value = 999, message = "Quantity cannot exceed 999 per line item")
            Integer quantity
    ) {}

    public record CreateOrderRequest(
            @NotNull(message = "Shipping address ID is required")
            @Positive(message = "Shipping address ID must be positive")
            Long addressId,

            @NotNull(message = "Payment method is required")
            PaymentMethod paymentMethod,

            @NotEmpty(message = "Order must contain at least one item")
            @Size(max = 100, message = "Order cannot contain more than 100 distinct items")
            @Valid
            List<OrderItemRequest> items
    ) {}

    public record UpdateOrderStatusRequest(
            @NotNull(message = "Order status is required")
            OrderStatus status
    ) {}

    public record OrderItemResponse(
            Long id, Long productId, String productName, String sku, Integer quantity,
            BigDecimal unitPrice, BigDecimal lineTotal,
            String imageUrl, String color, String size
    ) {
        public String label() {
            if (color == null) return "";
            return size == null || "One size".equals(size) ? color : color + " · " + size;
        }
    }

    public record PaymentSummaryResponse(
            Long id,
            PaymentMethod method,
            PaymentStatus status,
            BigDecimal amount,
            String transactionRef,
            LocalDateTime paidAt
    ) {}

    public record OrderResponse(
            Long id,
            String orderNumber,
            OrderStatus status,
            BigDecimal totalAmount,
            LocalDateTime createdAt,
            AddressDtos.AddressResponse shippingAddress,
            List<OrderItemResponse> items,
            PaymentSummaryResponse payment,
            String customerEmail,
            BigDecimal deliveryFee
    ) {public BigDecimal subtotal() { return totalAmount.subtract(deliveryFee); }}


}
