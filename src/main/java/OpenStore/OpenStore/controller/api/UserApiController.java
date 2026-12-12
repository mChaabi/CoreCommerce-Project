package OpenStore.OpenStore.controller.api;

import OpenStore.OpenStore.dto.UserDtos;
import OpenStore.OpenStore.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserApiController {

    private final UserService userService;

    @PostMapping("/register")
    public ResponseEntity<UserDtos.UserResponse> register(@Valid @RequestBody UserDtos.RegisterUserRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(userService.register(request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<UserDtos.UserResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(userService.findById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<UserDtos.UserResponse> updateProfile(
            @PathVariable Long id,
            @Valid @RequestBody UserDtos.UpdateUserProfileRequest request
    ) {
        return ResponseEntity.ok(userService.updateProfile(id, request));
    }
}
