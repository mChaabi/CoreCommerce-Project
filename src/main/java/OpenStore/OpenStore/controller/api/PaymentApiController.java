package OpenStore.OpenStore.controller.api;

import OpenStore.OpenStore.dto.PaymentDtos;
import OpenStore.OpenStore.service.PaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/payments")
@RequiredArgsConstructor
public class PaymentApiController {

    private final PaymentService paymentService;

    @GetMapping("/order/{orderId}")
    public ResponseEntity<PaymentDtos.PaymentResponse> getByOrderId(@PathVariable Long orderId) {
        return ResponseEntity.ok(paymentService.findByOrderId(orderId));
    }

    @PutMapping
    public ResponseEntity<PaymentDtos.PaymentResponse> updatePayment(@Valid @RequestBody PaymentDtos.PaymentUpdateRequest request) {
        return ResponseEntity.ok(paymentService.updatePayment(request));
    }
}
