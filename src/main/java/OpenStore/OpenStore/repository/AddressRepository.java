package OpenStore.OpenStore.repository;

import OpenStore.OpenStore.entity.Address;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AddressRepository extends JpaRepository<Address, Long> {

    List<Address> findByUser_IdAndActiveTrueOrderByIsDefaultDescIdDesc(Long userId);

    Optional<Address> findByIdAndUser_IdAndActiveTrue(Long addressId, Long userId);

    Optional<Address> findByUser_IdAndIsDefaultTrueAndActiveTrue(Long userId);
}
