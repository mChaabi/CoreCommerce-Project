package OpenStore.OpenStore.repository;

import OpenStore.OpenStore.entity.DeliveryZone;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DeliveryZoneRepository extends JpaRepository<DeliveryZone, Long> {
    List<DeliveryZone> findAllByOrderByCityNameAsc();
    Optional<DeliveryZone> findByCityKey(String cityKey);
}