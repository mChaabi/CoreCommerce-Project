package OpenStore.OpenStore.repository;

import OpenStore.OpenStore.entity.StockMovement;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {}