package OpenStore.OpenStore.repository;

import OpenStore.OpenStore.entity.Product;
import OpenStore.OpenStore.entity.WishlistItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Set;

public interface WishlistRepository extends JpaRepository<WishlistItem, Long> {

    @Query("select w.product.id from WishlistItem w where w.user.id = :userId and w.product.active = true")
    Set<Long> findProductIds(@Param("userId") Long userId);

    @Query("select p from WishlistItem w join w.product p join fetch p.category " +
            "where w.user.id = :userId and p.active = true order by w.id desc")
    List<Product> findProducts(@Param("userId") Long userId);

    long countByUser_Id(Long userId);

    @Modifying
    @Query("delete from WishlistItem w where w.user.id = :userId and w.product.id = :productId")
    int deleteByUserAndProduct(@Param("userId") Long userId, @Param("productId") Long productId);
}
