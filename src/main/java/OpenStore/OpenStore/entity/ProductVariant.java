package OpenStore.OpenStore.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "product_variants",
        uniqueConstraints = @UniqueConstraint(columnNames = {"product_id", "size_label", "color_name"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductVariant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "size_label", nullable = false, length = 20)
    private String size;                 // "38", "M" or "One size"

    @Column(name = "color_name", nullable = false, length = 40)
    private String color;

    @Column(name = "color_hex", length = 7)
    private String colorHex;             // swatch colour, e.g. "#c19a6b"

    @Column(nullable = false)
    private Integer stockQty;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;
}
