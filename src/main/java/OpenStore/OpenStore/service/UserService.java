package OpenStore.OpenStore.service;

import OpenStore.OpenStore.dto.UserDtos;
import OpenStore.OpenStore.entity.User;
import OpenStore.OpenStore.exception.DuplicateResourceException;
import OpenStore.OpenStore.exception.ResourceNotFoundException;
import OpenStore.OpenStore.mapper.UserMapper;
import OpenStore.OpenStore.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    public UserDtos.UserResponse findById(Long id) {
        return userMapper.toResponse(getUserEntity(id));
    }

    public UserDtos.UserResponse findByEmail(String email) {
        User user = userRepository.findByEmailIgnoreCase(email.trim())
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", email));
        return userMapper.toResponse(user);
    }

    @Transactional
    public UserDtos.UserResponse register(UserDtos.RegisterUserRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new DuplicateResourceException("Email is already registered: " + normalizedEmail);
        }

        User saved = userRepository.save(userMapper.toEntity(request, passwordEncoder));
        return userMapper.toResponse(saved);
    }

    @Transactional
    public UserDtos.UserResponse updateProfile(Long userId, UserDtos.UpdateUserProfileRequest request) {
        User user = getUserEntity(userId);
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);

        if (!user.getEmail().equalsIgnoreCase(normalizedEmail)
                && userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new DuplicateResourceException("Email is already in use: " + normalizedEmail);
        }

        userMapper.updateProfile(request, user);
        return userMapper.toResponse(user);
    }

    public User getUserEntity(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", id));
    }
}
