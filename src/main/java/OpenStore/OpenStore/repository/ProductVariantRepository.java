package OpenStore.OpenStore.repository;

import OpenStore.OpenStore.entity.ProductVariant;
import org.springframework.data.domain.Pageable;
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

    @Query("select distinct v.size from ProductVariant v where v.product.active = true and v.stockQty > 0 and v.size <> 'One size' order by v.size")
    List<String> findAvailableSizes();

    @Query("select v.color, min(v.colorHex) from ProductVariant v where v.product.active = true and v.stockQty > 0 group by v.color order by v.color")
    List<Object[]> findAvailableColors();

    @Query("select v from ProductVariant v join fetch v.product p where p.active = true and v.stockQty <= :limit order by v.stockQty asc, p.name asc")
    List<ProductVariant> findLowStock(@Param("limit") int limit, Pageable pageable);

    @Query("select v.product.id, v.color, min(v.colorHex) from ProductVariant v where v.stockQty > 0 and v.product.active = true " +
            "group by v.product.id, v.color order by v.product.id, v.color")
    List<Object[]> findInStockColors();

    @Modifying
    @Query("""
    UPDATE ProductVariant v
    SET v.stockQty = v.stockQty - :qty
    WHERE v.id = :id AND v.stockQty >= :qty
    """)
    int decreaseStockIfAvailable(@Param("id") Long id, @Param("qty") int qty);

    @Query("select p.id, p.name, v.color, v.size, v.stockQty from ProductVariant v join v.product p where v.id = :id")
    List<Object[]> snapshot(@Param("id") Long id);

    @Query("select v.stockQty from ProductVariant v where v.id = :id")
    Optional<Integer> stockOf(@Param("id") Long id);

    @Modifying(flushAutomatically = true)
    @Query("update ProductVariant v set v.stockQty = :stock where v.id = :id")
    int updateStock(@Param("id") Long id, @Param("stock") int stock);

    @Query("select v from ProductVariant v join fetch v.product p join fetch p.category order by p.name, v.color, v.size")
    List<ProductVariant> findAllForInventory();


}