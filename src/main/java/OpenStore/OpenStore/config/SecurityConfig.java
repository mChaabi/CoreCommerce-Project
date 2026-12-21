package OpenStore.OpenStore.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;

@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, LoginSuccessHandler loginSuccess) throws Exception {
        // CSRF is skipped only for calls that carry a Basic Authorization header (Postman),
        // never for browser sessions
        RequestMatcher basicAuthCall = request -> {
            String header = request.getHeader("Authorization");
            return header != null && header.startsWith("Basic ");
        };
        RequestMatcher register = PathPatternRequestMatcher.withDefaults()
                .matcher(HttpMethod.POST, "/api/v1/users/register");

        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/admin/**", "/api/v1/products/low-stock").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/v1/products/**", "/api/v1/categories/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/users/register").permitAll()
                        .requestMatchers(HttpMethod.POST, "/shop").permitAll()
                        .requestMatchers("/api/admin/**").permitAll()
                        .requestMatchers("/api/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/products/*/reviews").authenticated()
                        .requestMatchers("/", "/shop", "/help", "/products/**", "/cart/**", "/wishlist/**", "/contact", "/register", "/login",
                                "/sitemap.xml", "/robots.txt", "/css/**", "/js/**", "/images/**", "/uploads/**", "/error").permitAll()
                        .anyRequest().authenticated()
                )
                .csrf(csrf -> csrf.ignoringRequestMatchers(basicAuthCall, register))
                .httpBasic(Customizer.withDefaults())
                .formLogin(form -> form.loginPage("/login").successHandler(loginSuccess).permitAll())
                .logout(logout -> logout.logoutSuccessUrl("/").permitAll());
        return http.build();
    }
}