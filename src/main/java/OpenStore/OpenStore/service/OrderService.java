package OpenStore.OpenStore.service;

import OpenStore.OpenStore.dto.OrderDtos;
import OpenStore.OpenStore.dto.OrderPlacedEvent;
import OpenStore.OpenStore.entity.*;
import OpenStore.OpenStore.enums.OrderStatus;
import OpenStore.OpenStore.enums.PaymentMethod;
import OpenStore.OpenStore.enums.PaymentStatus;
import OpenStore.OpenStore.exception.InsufficientStockException;
import OpenStore.OpenStore.exception.InvalidOrderStateException;
import OpenStore.OpenStore.exception.ResourceNotFoundException;
import OpenStore.OpenStore.mapper.OrderMapper;
import OpenStore.OpenStore.repository.OrderRepository;
import OpenStore.OpenStore.repository.ProductRepository;
import OpenStore.OpenStore.repository.ProductVariantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrderService {

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final UserService userService;
    private final AddressService addressService;
    private final OrderMapper orderMapper;
    private final ProductVariantRepository variantRepository;
    private final DeliveryService delivery;
    private final InventoryService inventory;
    private final ApplicationEventPublisher events;

    public List<OrderDtos.OrderResponse> findUserOrders(Long userId) {
        return orderRepository.findByUser_IdOrderByCreatedAtDesc(userId).stream()
                .map(orderMapper::toResponse)
                .toList();
    }

    public OrderDtos.OrderResponse findUserOrderDetails(Long userId, Long orderId) {
        Order order = orderRepository.findUserOrderDetails(orderId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", "id", orderId));
        return orderMapper.toResponse(order);
    }

    @Transactional
    public OrderDtos.OrderResponse createOrder(Long userId, OrderDtos.CreateOrderRequest request) {
        User user = userService.getUserEntity(userId);
        Address shippingAddress = addressService.getActiveUserAddress(userId, request.addressId());

        Order order = Order.builder()
                .orderNumber(generateOrderNumber())
                .status(OrderStatus.PENDING)
                .totalAmount(BigDecimal.ZERO)
                .user(user)
                .address(shippingAddress)
                .build();

        BigDecimal computedTotal = BigDecimal.ZERO;

        for (OrderDtos.OrderItemRequest itemReq : request.items()) {
            ProductVariant variant = variantRepository.findById(itemReq.variantId())
                    .orElseThrow(() -> new ResourceNotFoundException("Variant", "id", itemReq.variantId()));
            Product product = variant.getProduct();

            if (!product.getActive()
                    || variantRepository.decrementStockIfAvailable(variant.getId(), itemReq.quantity()) == 0) {
                throw new InsufficientStockException(variant.getId(), itemReq.quantity());
            }
            inventory.record(variant.getId(), -itemReq.quantity(), "WEB", order.getOrderNumber());

            computedTotal = computedTotal.add(product.getPrice().multiply(BigDecimal.valueOf(itemReq.quantity())));
            order.getItems().add(OrderItem.builder()
                    .order(order).product(product).variant(variant)
                    .sizeLabel(variant.getSize()).colorName(variant.getColor())
                    .quantity(itemReq.quantity()).unitPrice(product.getPrice())
                    .build());
        }
        BigDecimal fee = delivery.feeFor(shippingAddress.getCity(), computedTotal);
        BigDecimal total = computedTotal.add(fee);
        order.setDeliveryFee(fee);
        order.setTotalAmount(total);

        PaymentStatus initialPaymentStatus = request.paymentMethod() == PaymentMethod.CASH_ON_DELIVERY
                ? PaymentStatus.PENDING
                : PaymentStatus.PENDING;

        Payment payment = Payment.builder()
                .order(order)
                .method(request.paymentMethod())
                .status(initialPaymentStatus)
                .amount(computedTotal)
                .paidAt(null)
                .build();
        order.setPayment(payment);

        Order saved = orderRepository.save(order);
        var response = orderMapper.toResponse(saved);
        events.publishEvent(new OrderPlacedEvent(response));
        return response;
    }

    // ---------- admin ----------
    public List<OrderDtos.OrderResponse> findAllForAdmin(OrderStatus status) {
        var orders = status == null
                ? orderRepository.findAllByOrderByCreatedAtDesc()
                : orderRepository.findByStatusOrderByCreatedAtDesc(status);
        return orders.stream().map(orderMapper::toResponse).toList();
    }

    public OrderDtos.OrderResponse findForAdmin(Long id) {
        return orderMapper.toResponse(orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order", "id", id)));
    }

    public Map<OrderStatus, Long> countByStatus() {
        Map<OrderStatus, Long> counts = new EnumMap<>(OrderStatus.class);
        for (OrderStatus s : OrderStatus.values()) counts.put(s, orderRepository.countByStatus(s));
        return counts;
    }

    @Transactional
    public OrderDtos.OrderResponse updateStatus(Long orderId, OrderStatus nextStatus) {
        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", "id", orderId));
        return move(order, nextStatus);
    }

    // ---------- customer ----------
    @Transactional
    public OrderDtos.OrderResponse cancelOwnOrder(Long userId, Long orderId) {
        Order order = orderRepository.findByIdForUpdate(orderId)
                .filter(o -> o.getUser().getId().equals(userId))
                .orElseThrow(() -> new ResourceNotFoundException("Order", "id", orderId));
        if (order.getStatus() != OrderStatus.PENDING) {
            throw new InvalidOrderStateException("Only an order that is still pending can be cancelled. Please contact us.");
        }
        return move(order, OrderStatus.CANCELLED);
    }

    // ---------- the one place where status rules live ----------
    private OrderDtos.OrderResponse move(Order order, OrderStatus next) {
        if (!order.getStatus().next().contains(next)) {
            throw new InvalidOrderStateException("An order that is " + order.getStatus() + " cannot become " + next);
        }
        Payment payment = order.getPayment();

        if (next == OrderStatus.CANCELLED) {
            for (OrderItem item : order.getItems()) {            // the stock goes back to the shop
                if (item.getVariant() != null) {
                    variantRepository.incrementStock(item.getVariant().getId(), item.getQuantity());
                    inventory.record(item.getVariant().getId(), item.getQuantity(), "CANCEL", order.getOrderNumber());
                }
            }
            if (payment != null && payment.getStatus() == PaymentStatus.COMPLETED) payment.setStatus(PaymentStatus.REFUNDED);
            else if (payment != null && payment.getStatus() == PaymentStatus.PENDING) payment.setStatus(PaymentStatus.FAILED);
        }

        if (next == OrderStatus.DELIVERED && payment != null
                && payment.getMethod() == PaymentMethod.CASH_ON_DELIVERY
                && payment.getStatus() == PaymentStatus.PENDING) {   // the driver collected the cash
            payment.setStatus(PaymentStatus.COMPLETED);
            payment.setPaidAt(LocalDateTime.now());
        }

        order.setStatus(next);
        return orderMapper.toResponse(order);
    }

    private String generateOrderNumber() {
        return "ORD-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }
}