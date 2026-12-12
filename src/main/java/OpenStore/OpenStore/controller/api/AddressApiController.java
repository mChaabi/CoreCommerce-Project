package OpenStore.OpenStore.controller.api;

import OpenStore.OpenStore.dto.AddressDtos;
import OpenStore.OpenStore.service.AddressService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/users/{userId}/addresses")
@RequiredArgsConstructor
public class AddressApiController {

    private final AddressService addressService;

    @GetMapping
    public ResponseEntity<List<AddressDtos.AddressResponse>> list(@PathVariable Long userId) {
        return ResponseEntity.ok(addressService.findUserAddresses(userId));
    }

    @PostMapping
    public ResponseEntity<AddressDtos.AddressResponse> create(
            @PathVariable Long userId,
            @Valid @RequestBody AddressDtos.AddressRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(addressService.create(userId, request));
    }

    @PutMapping("/{addressId}")
    public ResponseEntity<AddressDtos.AddressResponse> update(
            @PathVariable Long userId,
            @PathVariable Long addressId,
            @Valid @RequestBody AddressDtos.AddressRequest request
    ) {
        return ResponseEntity.ok(addressService.update(userId, addressId, request));
    }

    @DeleteMapping("/{addressId}")
    public ResponseEntity<Void> delete(@PathVariable Long userId, @PathVariable Long addressId) {
        addressService.softDelete(userId, addressId);
        return ResponseEntity.noContent().build();
    }
}