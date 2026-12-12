package OpenStore.OpenStore.repository;


import OpenStore.OpenStore.entity.OrderItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {

    // Fetch items of an order along with product info
    @Query("""
            SELECT oi FROM OrderItem oi
            JOIN FETCH oi.product p
            WHERE oi.order.id = :orderId
            """)
    List<OrderItem> findByOrderIdWithProduct(@Param("orderId") Long orderId);

    // Total units sold for a given product
    @Query("""
            SELECT COALESCE(SUM(oi.quantity), 0)
            FROM OrderItem oi
            WHERE oi.product.id = :productId
              AND oi.order.status <> com.velocecommerce.entity.enums.OrderStatus.CANCELLED
            """)
    Long countSoldUnitsByProductId(@Param("productId") Long productId);
}
