package OpenStore.OpenStore.service;

import OpenStore.OpenStore.dto.PaymentDtos;
import OpenStore.OpenStore.entity.Order;
import OpenStore.OpenStore.entity.Payment;
import OpenStore.OpenStore.enums.OrderStatus;
import OpenStore.OpenStore.enums.PaymentStatus;
import OpenStore.OpenStore.exception.InvalidOrderStateException;
import OpenStore.OpenStore.exception.ResourceNotFoundException;
import OpenStore.OpenStore.mapper.PaymentMapper;
import OpenStore.OpenStore.repository.OrderRepository;
import OpenStore.OpenStore.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;
    private final PaymentMapper paymentMapper;

    public PaymentDtos.PaymentResponse findByOrderId(Long orderId) {
        Payment payment = paymentRepository.findByOrder_Id(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment", "orderId", orderId));
        return paymentMapper.toResponse(payment);
    }

    @Transactional
    public PaymentDtos.PaymentResponse updatePayment(PaymentDtos.PaymentUpdateRequest request) {
        Order order = orderRepository.findById(request.orderId())
                .orElseThrow(() -> new ResourceNotFoundException("Order", "id", request.orderId()));

        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new InvalidOrderStateException("Cannot update payment for a cancelled order");
        }

        Payment payment = paymentRepository.findByOrder_Id(order.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Payment", "orderId", order.getId()));

        payment.setMethod(request.method());
        payment.setStatus(request.status());
        payment.setAmount(request.amount());
        payment.setTransactionRef(request.transactionRef());

        if (request.status() == PaymentStatus.COMPLETED && payment.getPaidAt() == null) {
            payment.setPaidAt(LocalDateTime.now());
            if (order.getStatus() == OrderStatus.PENDING) {
                order.setStatus(OrderStatus.CONFIRMED);
            }
        }

        return paymentMapper.toResponse(payment);
    }
}
