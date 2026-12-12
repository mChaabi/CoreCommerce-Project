package OpenStore.OpenStore.service;

import OpenStore.OpenStore.dto.AddressDtos;
import OpenStore.OpenStore.entity.Address;
import OpenStore.OpenStore.entity.User;
import OpenStore.OpenStore.exception.ResourceNotFoundException;
import OpenStore.OpenStore.mapper.AddressMapper;
import OpenStore.OpenStore.repository.AddressRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AddressService {

    private final AddressRepository addressRepository;
    private final UserService userService;
    private final AddressMapper addressMapper;

    public List<AddressDtos.AddressResponse> findUserAddresses(Long userId) {
        return addressRepository.findByUser_IdAndActiveTrueOrderByIsDefaultDescIdDesc(userId).stream()
                .map(addressMapper::toResponse)
                .toList();
    }

    @Transactional
    public AddressDtos.AddressResponse create(Long userId, AddressDtos.AddressRequest request) {
        User user = userService.getUserEntity(userId);
        List<Address> existing = addressRepository.findByUser_IdAndActiveTrueOrderByIsDefaultDescIdDesc(userId);

        boolean makeDefault = Boolean.TRUE.equals(request.isDefault()) || existing.isEmpty();
        if (makeDefault) {
            clearDefaultForUser(existing, null);
        }

        Address address = addressMapper.toEntity(request, user);
        address.setIsDefault(makeDefault);

        Address saved = addressRepository.save(address);
        return addressMapper.toResponse(saved);
    }

    @Transactional
    public AddressDtos.AddressResponse update(Long userId, Long addressId, AddressDtos.AddressRequest request) {
        Address address = getActiveUserAddress(userId, addressId);
        List<Address> existing = addressRepository.findByUser_IdAndActiveTrueOrderByIsDefaultDescIdDesc(userId);

        if (Boolean.TRUE.equals(request.isDefault())) {
            clearDefaultForUser(existing, addressId);
        }

        addressMapper.updateEntity(request, address);
        return addressMapper.toResponse(address);
    }

    @Transactional
    public void softDelete(Long userId, Long addressId) {
        Address address = getActiveUserAddress(userId, addressId);
        address.setActive(false);
        address.setIsDefault(false);
    }

    public Address getActiveUserAddress(Long userId, Long addressId) {
        return addressRepository.findByIdAndUser_IdAndActiveTrue(addressId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Address", "id", addressId));
    }

    private void clearDefaultForUser(List<Address> addresses, Long excludeAddressId) {
        for (Address addr : addresses) {
            if (excludeAddressId == null || !addr.getId().equals(excludeAddressId)) {
                addr.setIsDefault(false);
            }
        }
    }
}
