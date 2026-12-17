package OpenStore.OpenStore.mapper;


import OpenStore.OpenStore.dto.OrderDtos;
import OpenStore.OpenStore.entity.Order;
import OpenStore.OpenStore.entity.OrderItem;
import OpenStore.OpenStore.entity.Payment;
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
        return new OrderDtos.OrderItemResponse(
                item.getId(),
                item.getProduct().getId(),
                item.getProduct().getName()
                        + (item.getSizeLabel() != null ? " (" + item.getColorName() + ", " + item.getSizeLabel() + ")" : ""),
                item.getProduct().getSku(),
                item.getQuantity(),
                item.getUnitPrice(),
                lineTotal
        );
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
                order.getUser().getEmail()
        );
    }
}
