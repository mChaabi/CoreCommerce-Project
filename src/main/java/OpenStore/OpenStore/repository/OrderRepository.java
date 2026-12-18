package OpenStore.OpenStore.repository;


import OpenStore.OpenStore.entity.Order;
import OpenStore.OpenStore.enums.OrderStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {

    Optional<Order> findByOrderNumber(String orderNumber);

    // All orders for a specific user (newest first)
    List<Order> findByUser_IdOrderByCreatedAtDesc(Long userId);

    // Filter orders by status
    List<Order> findByStatusOrderByCreatedAtDesc(OrderStatus status);

    // Load single order with user, address, and payment in one query
    @Query("""
            SELECT o FROM Order o
            JOIN FETCH o.user
            JOIN FETCH o.address
            LEFT JOIN FETCH o.payment
            WHERE o.id = :orderId AND o.user.id = :userId
            """)
    Optional<Order> findUserOrderDetails(@Param("orderId") Long orderId, @Param("userId") Long userId);

    List<Order> findAllByOrderByCreatedAtDesc();

    long countByStatus(OrderStatus status);

    // Locks the row, so two people changing the same order at once can't restock it twice
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM Order o WHERE o.id = :id")
    Optional<Order> findByIdForUpdate(@Param("id") Long id);

    @Query("select o.createdAt, o.totalAmount from Order o where o.status <> :cancelled and o.createdAt >= :from")
    List<Object[]> salesSince(@Param("from") LocalDateTime from, @Param("cancelled") OrderStatus cancelled);

    @Query("select sum(o.totalAmount) from Order o where o.status = :status")
    BigDecimal sumByStatus(@Param("status") OrderStatus status);

    List<Order> findTop6ByOrderByCreatedAtDesc();
}
