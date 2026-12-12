package OpenStore.OpenStore.dto;

import OpenStore.OpenStore.enums.PaymentMethod;
import OpenStore.OpenStore.enums.PaymentStatus;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public final class PaymentDtos {

    private PaymentDtos() {}

    public record PaymentUpdateRequest(
            @NotNull(message = "Order ID is required")
            @Positive(message = "Order ID must be positive")
            Long orderId,

            @NotNull(message = "Payment method is required")
            PaymentMethod method,

            @NotNull(message = "Payment status is required")
            PaymentStatus status,

            @NotNull(message = "Amount is required")
            @DecimalMin(value = "0.01", message = "Amount must be at least 0.01")
            @Digits(integer = 8, fraction = 2, message = "Amount format is invalid")
            BigDecimal amount,

            @Size(max = 120, message = "Transaction reference must not exceed 120 characters")
            String transactionRef
    ) {}

    public record PaymentResponse(
            Long id,
            Long orderId,
            String orderNumber,
            PaymentMethod method,
            PaymentStatus status,
            BigDecimal amount,
            String transactionRef,
            LocalDateTime paidAt
    ) {}
}
