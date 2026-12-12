package OpenStore.OpenStore.controller.api;

import OpenStore.OpenStore.dto.OrderDtos;
import OpenStore.OpenStore.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
public class OrderApiController {

    private final OrderService orderService;

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<OrderDtos.OrderResponse>> getUserOrders(@PathVariable Long userId) {
        return ResponseEntity.ok(orderService.findUserOrders(userId));
    }

    @GetMapping("/{orderId}/user/{userId}")
    public ResponseEntity<OrderDtos.OrderResponse> getOrderDetails(
            @PathVariable Long orderId,
            @PathVariable Long userId
    ) {
        return ResponseEntity.ok(orderService.findUserOrderDetails(userId, orderId));
    }

    @PostMapping("/user/{userId}")
    public ResponseEntity<OrderDtos.OrderResponse> createOrder(
            @PathVariable Long userId,
            @Valid @RequestBody OrderDtos.CreateOrderRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(orderService.createOrder(userId, request));
    }

    @PatchMapping("/{orderId}/status")
    public ResponseEntity<OrderDtos.OrderResponse> updateStatus(
            @PathVariable Long orderId,
            @Valid @RequestBody OrderDtos.UpdateOrderStatusRequest request
    ) {
        return ResponseEntity.ok(orderService.updateStatus(orderId, request.status()));
    }
}
