package OpenStore.OpenStore.mapper;

import OpenStore.OpenStore.dto.AddressDtos;
import OpenStore.OpenStore.entity.Address;
import OpenStore.OpenStore.entity.User;
import org.springframework.stereotype.Component;

@Component
public class AddressMapper {

    public Address toEntity(AddressDtos.AddressRequest request, User user) {
        return Address.builder()
                .fullName(request.fullName().trim())
                .phone(request.phone().trim())
                .street(request.street().trim())
                .city(request.city().trim())
                .postalCode(request.postalCode() != null && !request.postalCode().isBlank() ? request.postalCode().trim() : null)
                .country(request.country().trim())
                .isDefault(request.isDefault())
                .active(true)
                .user(user)
                .build();
    }

    public void updateEntity(AddressDtos.AddressRequest request, Address address) {
        address.setFullName(request.fullName().trim());
        address.setPhone(request.phone().trim());
        address.setStreet(request.street().trim());
        address.setCity(request.city().trim());
        address.setPostalCode(request.postalCode() != null && !request.postalCode().isBlank() ? request.postalCode().trim() : null);
        address.setCountry(request.country().trim());
        address.setIsDefault(request.isDefault());
    }

    public AddressDtos.AddressResponse toResponse(Address address) {
        return new AddressDtos.AddressResponse(
                address.getId(),
                address.getFullName(),
                address.getPhone(),
                address.getStreet(),
                address.getCity(),
                address.getPostalCode(),
                address.getCountry(),
                address.getIsDefault()
        );
    }
}
