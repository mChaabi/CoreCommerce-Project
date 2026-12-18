package OpenStore.OpenStore.mapper;


import OpenStore.OpenStore.dto.OrderDtos;
import OpenStore.OpenStore.entity.Order;
import OpenStore.OpenStore.entity.OrderItem;
import OpenStore.OpenStore.entity.Payment;
import OpenStore.OpenStore.entity.Product;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

@Component
@RequiredArgsConstructor
public class OrderMapper {

    private final AddressMapper addressMapper;

    public OrderDtos.OrderItemResponse toItemResponse(OrderItem item) {
        BigDecimal lineTotal = item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity()));
        Product product = item.getProduct();
        return new OrderDtos.OrderItemResponse(item.getId(), product.getId(), product.getName(), product.getSku(),
                item.getQuantity(), item.getUnitPrice(), lineTotal,
                product.getImageUrl(), item.getColorName(), item.getSizeLabel());
    }

    public OrderDtos.PaymentSummaryResponse toPaymentSummary(Payment payment) {
        if (payment == null) {
            return null;
        }
        return new OrderDtos.PaymentSummaryResponse(
                payment.getId(),
                payment.getMethod(),
                payment.getStatus(),
                payment.getAmount(),
                payment.getTransactionRef(),
                payment.getPaidAt()
        );
    }

    public OrderDtos.OrderResponse toResponse(Order order) {
        List<OrderDtos.OrderItemResponse> itemResponses = order.getItems().stream()
                .map(this::toItemResponse)
                .toList();

        return new OrderDtos.OrderResponse(
                order.getId(),
                order.getOrderNumber(),
                order.getStatus(),
                order.getTotalAmount(),
                order.getCreatedAt(),
                addressMapper.toResponse(order.getAddress()),
                itemResponses,
                toPaymentSummary(order.getPayment()),
                order.getUser().getEmail(),
                order.getDeliveryFee() == null ? BigDecimal.ZERO : order.getDeliveryFee()
        );
    }
}
