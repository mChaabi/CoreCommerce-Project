package OpenStore.OpenStore.repository;

import OpenStore.OpenStore.entity.Review;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    @Query("select r from Review r join fetch r.user where r.product.id = :productId order by r.id desc")
    List<Review> findByProduct(@Param("productId") Long productId);

    boolean existsByUser_IdAndProduct_Id(Long userId, Long productId);

    @Query("select avg(r.rating), count(r) from Review r where r.product.id = :productId")
    List<Object[]> summary(@Param("productId") Long productId);
}
