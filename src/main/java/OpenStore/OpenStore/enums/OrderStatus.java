package OpenStore.OpenStore.enums;

import java.util.List;

public enum OrderStatus {
    PENDING, CONFIRMED, SHIPPED, DELIVERED, CANCELLED;

    /** The only statuses an order may move to from this one. */
    public List<OrderStatus> next() {
        return switch (this) {
            case PENDING -> List.of(CONFIRMED, CANCELLED);
            case CONFIRMED -> List.of(SHIPPED, CANCELLED);
            case SHIPPED -> List.of(DELIVERED, CANCELLED);   // cancelled = customer refused it
            case DELIVERED, CANCELLED -> List.of();
        };
    }
}
