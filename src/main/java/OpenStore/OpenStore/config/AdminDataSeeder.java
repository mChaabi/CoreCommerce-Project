package OpenStore.OpenStore.config;

import OpenStore.OpenStore.entity.User;
import OpenStore.OpenStore.enums.Role;
import OpenStore.OpenStore.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
@RequiredArgsConstructor
public class AdminDataSeeder {

    private static final String ADMIN_EMAIL = "AdminShop@email.com";
    private static final String ADMIN_RAW_PASSWORD = "123456789";
    private static final String ADMIN_FULL_NAME = "Veloura Store Admin";

    @Bean
    CommandLineRunner seedAdminUser(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder
    ) {
        return args -> {
            if (!userRepository.existsByEmailIgnoreCase(ADMIN_EMAIL)) {
                User admin = User.builder()
                        .email(ADMIN_EMAIL)
                        .passwordHash(passwordEncoder.encode(ADMIN_RAW_PASSWORD))
                        .fullName(ADMIN_FULL_NAME)
                        .role(Role.ROLE_ADMIN)
                        .build();

                userRepository.save(admin);
            }
        };
    }
}
