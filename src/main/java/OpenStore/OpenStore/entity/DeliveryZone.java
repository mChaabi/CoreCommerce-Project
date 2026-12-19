package OpenStore.OpenStore.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "delivery_zones")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DeliveryZone {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false, length = 80) private String cityName;                    // as you typed it
    @Column(nullable = false, unique = true, length = 80) private String cityKey;      // "tetouan"
    @Column(nullable = false, precision = 10, scale = 2) private BigDecimal fee;
}
