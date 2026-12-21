package vn.iotstar.config;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import vn.iotstar.entity.Product;
import vn.iotstar.entity.Role;
import vn.iotstar.entity.User;
import vn.iotstar.repository.ProductRepository;
import vn.iotstar.repository.RoleRepository;
import vn.iotstar.repository.UserRepository;

import java.math.BigDecimal;

@Configuration
@RequiredArgsConstructor
public class DataInitializer {

    @Bean
    CommandLineRunner initData(RoleRepository roleRepository,
                               UserRepository userRepository,
                               ProductRepository productRepository,
                               PasswordEncoder passwordEncoder) {
        return args -> {
            Role userRole = roleRepository.findByName("ROLE_USER")
                    .orElseGet(() -> roleRepository.save(Role.builder().name("ROLE_USER").build()));
            Role adminRole = roleRepository.findByName("ROLE_ADMIN")
                    .orElseGet(() -> roleRepository.save(Role.builder().name("ROLE_ADMIN").build()));

            User admin = userRepository.findByUsername("admin").orElseGet(() -> userRepository.save(
                    User.builder()
                            .username("admin")
                            .email("trungnh@hcmute.edu.vn")
                            .password(passwordEncoder.encode("123456"))
                            .fullName("System Administrator")
                            .role(adminRole)
                            .enabled(true)
                            .build()
            ));

            userRepository.findByUsername("user01").orElseGet(() -> userRepository.save(
                    User.builder()
                            .username("user01")
                            .email("user01@gmail.com")
                            .password(passwordEncoder.encode("123456"))
                            .fullName("Võ Công Danh")
                            .role(userRole)
                            .enabled(true)
                            .build()
            ));

            if (productRepository.count() == 0) {
                productRepository.save(Product.builder()
                        .name("Laptop Dell XPS 15")
                        .description("Sản phẩm mẫu demo JWT API")
                        .price(new BigDecimal("32500000.00"))
                        .user(admin)
                        .build());
                productRepository.save(Product.builder()
                        .name("Bàn phím cơ Keychron K2")
                        .description("Bàn phím cơ không dây Bluetooth")
                        .price(new BigDecimal("2150000.00"))
                        .user(admin)
                        .build());
            }
        };
    }
}
