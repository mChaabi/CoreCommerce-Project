package OpenStore.OpenStore.mapper;


import OpenStore.OpenStore.dto.UserDtos;
import OpenStore.OpenStore.entity.User;
import OpenStore.OpenStore.enums.Role;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Locale;

@Component
public class UserMapper {

    public User toEntity(UserDtos.RegisterUserRequest request, PasswordEncoder passwordEncoder) {
        return User.builder()
                .fullName(request.fullName().trim())
                .email(request.email().trim().toLowerCase(Locale.ROOT))
                .passwordHash(passwordEncoder.encode(request.password()))
                .role(Role.ROLE_USER)
                .build();
    }

    public void updateProfile(UserDtos.UpdateUserProfileRequest request, User user) {
        user.setFullName(request.fullName().trim());
        user.setEmail(request.email().trim().toLowerCase(Locale.ROOT));
    }

    public UserDtos.UserResponse toResponse(User user) {
        return new UserDtos.UserResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole(),
                user.getCreatedAt()
        );
    }
}
