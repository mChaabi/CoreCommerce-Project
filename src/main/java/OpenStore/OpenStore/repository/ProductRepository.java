package OpenStore.OpenStore.repository;

import OpenStore.OpenStore.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {

    @EntityGraph(attributePaths = "category")
    Page<Product> findAll(Specification<Product> spec, Pageable pageable);

    @Query("select min(p.price) from Product p where p.active = true")
    BigDecimal findMinPrice();

    @Query("select max(p.price) from Product p where p.active = true")
    BigDecimal findMaxPrice();

    Optional<Product> findBySku(String sku);

    // Fetch product with its category in one query (avoids lazy-load issues)
    @Query("SELECT p FROM Product p JOIN FETCH p.category WHERE p.id = :id")
    Optional<Product> findByIdWithCategory(@Param("id") Long id);

    // Active products in a category by category slug
    List<Product> findByActiveTrueAndCategory_SlugOrderByNameAsc(String slug);

    // Search active products by name
    List<Product> findByActiveTrueAndNameContainingIgnoreCase(String keyword);

    // Low stock products for admin dashboard
    List<Product> findByActiveTrueAndStockQtyLessThanEqual(int threshold);

    // Atomic stock reduction: ONLY succeeds if stockQty >= qty
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE Product p
            SET p.stockQty = p.stockQty - :qty
            WHERE p.id = :productId
              AND p.active = true
              AND p.stockQty >= :qty
            """)
    int decrementStockIfAvailable(@Param("productId") Long productId, @Param("qty") int qty);

    // Restore stock if an order is cancelled
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE Product p
            SET p.stockQty = p.stockQty + :qty
            WHERE p.id = :productId
            """)
    int incrementStock(@Param("productId") Long productId, @Param("qty") int qty);

    List<Product> findByActiveTrueOrderByNameAsc();

    @Query("SELECT p FROM Product p JOIN FETCH p.category ORDER BY p.id DESC")
    List<Product> findAllWithCategory();

    boolean existsByCategory_Id(Long categoryId);
    List<Product> findTop4ByActiveTrueAndCategory_IdAndIdNotOrderByIdDesc(Long categoryId, Long id);
}
