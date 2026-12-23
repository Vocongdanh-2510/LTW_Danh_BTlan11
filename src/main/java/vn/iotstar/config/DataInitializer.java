package vn.iotstar.config;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import vn.iotstar.entity.Category;
import vn.iotstar.entity.Product;
import vn.iotstar.entity.Role;
import vn.iotstar.entity.User;
import vn.iotstar.repository.CategoryRepository;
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
                               CategoryRepository categoryRepository,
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
                            .email("admin@danhtech.vn")
                            .password(passwordEncoder.encode("123456"))
                            .fullName("Quản trị viên DanhTech")
                            .role(adminRole)
                            .enabled(true)
                            .build()
            ));

            userRepository.findByUsername("user01").orElseGet(() -> userRepository.save(
                    User.builder()
                            .username("user01")
                            .email("24110010@student.hcmute.edu.vn")
                            .password(passwordEncoder.encode("123456"))
                            .fullName("Võ Công Danh")
                            .role(userRole)
                            .enabled(true)
                            .build()
            ));

            Category laptopCat = categoryRepository.findBySlug("laptop-ultrabook").orElseGet(() ->
                    categoryRepository.save(Category.builder()
                            .name("Laptop & Ultrabook")
                            .slug("laptop-ultrabook")
                            .description("Laptop học tập, lập trình và đồ họa hiệu năng cao")
                            .icon("💻")
                            .build()));

            Category gearCat = categoryRepository.findBySlug("ban-phim-chuot").orElseGet(() ->
                    categoryRepository.save(Category.builder()
                            .name("Bàn phím & Chuột")
                            .slug("ban-phim-chuot")
                            .description("Bàn phím cơ custom, chuột không dây công thái học")
                            .icon("⌨️")
                            .build()));

            Category audioCat = categoryRepository.findBySlug("am-thanh-tai-nghe").orElseGet(() ->
                    categoryRepository.save(Category.builder()
                            .name("Âm thanh & Tai nghe")
                            .slug("am-thanh-tai-nghe")
                            .description("Tai nghe chống ồn chủ động, micro thu âm và loa để bàn")
                            .icon("🎧")
                            .build()));

            Category monitorCat = categoryRepository.findBySlug("man-hinh-phu-kien").orElseGet(() ->
                    categoryRepository.save(Category.builder()
                            .name("Màn hình & Phụ kiện")
                            .slug("man-hinh-phu-kien")
                            .description("Màn hình IPS 4K chuẩn màu, dock USB-C và giá đỡ")
                            .icon("🖥️")
                            .build()));

            if (productRepository.count() == 0) {
                productRepository.save(Product.builder()
                        .name("Laptop Dell XPS 15 OLED")
                        .sku("DT-XPS15-2026")
                        .description("Intel Core Ultra 7, RAM 32GB, SSD 1TB NVMe, màn hình 3.5K OLED cảm ứng, bảo hành chính hãng 24 tháng.")
                        .price(new BigDecimal("36990000.00"))
                        .stockQuantity(8)
                        .imageUrl("/images/product-laptop.svg")
                        .category(laptopCat)
                        .user(admin)
                        .build());

                productRepository.save(Product.builder()
                        .name("MacBook Pro 14 M4 Pro")
                        .sku("DT-MBP14-M4")
                        .description("Chip Apple M4 Pro 12-core, RAM 24GB Unified, SSD 512GB, màn hình Liquid Retina XDR 120Hz.")
                        .price(new BigDecimal("47990000.00"))
                        .stockQuantity(5)
                        .imageUrl("/images/product-laptop.svg")
                        .category(laptopCat)
                        .user(admin)
                        .build());

                productRepository.save(Product.builder()
                        .name("Bàn phím cơ Keychron Q1 Max")
                        .sku("DT-KCQ1-MAX")
                        .description("Khung nhôm CNC nguyên khối, kết nối 3 chế độ 2.4GHz/Bluetooth/USB-C, hot-swap, gasket mount êm ái.")
                        .price(new BigDecimal("4290000.00"))
                        .stockQuantity(18)
                        .imageUrl("/images/product-keyboard.svg")
                        .category(gearCat)
                        .user(admin)
                        .build());

                productRepository.save(Product.builder()
                        .name("Chuột không dây Logitech MX Master 3S")
                        .sku("DT-MX3S-BLK")
                        .description("Cảm biến 8000 DPI, nút bấm Quiet Clicks siêu êm, con lăn điện từ MagSpeed, sạc USB-C.")
                        .price(new BigDecimal("2490000.00"))
                        .stockQuantity(24)
                        .imageUrl("/images/product-keyboard.svg")
                        .category(gearCat)
                        .user(admin)
                        .build());

                productRepository.save(Product.builder()
                        .name("Tai nghe Sony WH-1000XM5 ANC")
                        .sku("DT-XM5-SLV")
                        .description("Chống ồn chủ động 8 micro, hỗ trợ LDAC Hi-Res Audio, pin 30 giờ, sạc nhanh 3 phút nghe 3 giờ.")
                        .price(new BigDecimal("7490000.00"))
                        .stockQuantity(12)
                        .imageUrl("/images/product-audio.svg")
                        .category(audioCat)
                        .user(admin)
                        .build());

                productRepository.save(Product.builder()
                        .name("Màn hình Dell UltraSharp U2723QE 27\" 4K")
                        .sku("DT-U2723QE")
                        .description("Tấm nền IPS Black độ tương phản 2000:1, 98% DCI-P3, tích hợp Hub USB-C sạc ngược 90W.")
                        .price(new BigDecimal("13490000.00"))
                        .stockQuantity(9)
                        .imageUrl("/images/product-monitor.svg")
                        .category(monitorCat)
                        .user(admin)
                        .build());
            }
        };
    }
}
