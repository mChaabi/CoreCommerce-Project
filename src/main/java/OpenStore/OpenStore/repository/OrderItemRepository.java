package OpenStore.OpenStore.repository;

import OpenStore.OpenStore.entity.OrderItem;
import OpenStore.OpenStore.enums.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {

    @Query("""
            SELECT oi FROM OrderItem oi
            JOIN FETCH oi.product p
            WHERE oi.order.id = :orderId
            """)
    List<OrderItem> findByOrderIdWithProduct(@Param("orderId") Long orderId);



    @Query("""
            SELECT COALESCE(SUM(oi.quantity), 0)
            FROM OrderItem oi
            WHERE oi.product.id = :productId
              AND oi.order.status <> :excludedStatus
            """)
    Long countSoldUnitsByProductId(
            @Param("productId") Long productId,
            @Param("excludedStatus") OrderStatus excludedStatus
    );

    @Query("select count(oi) > 0 from OrderItem oi where oi.order.user.id = :userId " +
            "and oi.product.id = :productId and oi.order.status = :status")
    boolean hasReceived(@Param("userId") Long userId, @Param("productId") Long productId,
                        @Param("status") OrderStatus status);
}