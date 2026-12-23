package OpenStore.OpenStore.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "stock_movements")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StockMovement {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    private Long variantId;
    private Long productId;
    @Column(length = 150) private String productName;
    @Column(length = 80) private String label;          // "Black / 40"
    private int delta;                                   // -1 = one sold
    private int stockAfter;
    @Column(length = 20) private String source;          // WEB, POS, DESKTOP, ADMIN, CANCEL
    @Column(length = 160) private String reason;
    @CreationTimestamp
    @Column(updatable = false) private LocalDateTime createdAt;
}
