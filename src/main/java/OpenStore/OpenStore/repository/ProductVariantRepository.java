package OpenStore.OpenStore.repository;

import OpenStore.OpenStore.entity.ProductVariant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProductVariantRepository extends JpaRepository<ProductVariant, Long> {

    List<ProductVariant> findByProduct_IdOrderByIdAsc(Long productId);

    @Modifying(flushAutomatically = true)
    @Query("UPDATE ProductVariant v SET v.stockQty = v.stockQty - :qty WHERE v.id = :id AND v.stockQty >= :qty")
    int decrementStockIfAvailable(@Param("id") Long id, @Param("qty") int qty);

    @Modifying(flushAutomatically = true)
    @Query("UPDATE ProductVariant v SET v.stockQty = v.stockQty + :qty WHERE v.id = :id")
    int incrementStock(@Param("id") Long id, @Param("qty") int qty);

    Optional<ProductVariant> findByProduct_IdAndSizeAndColor(Long productId, String size, String color);
}