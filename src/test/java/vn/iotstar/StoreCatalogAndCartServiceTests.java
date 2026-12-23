package vn.iotstar;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import vn.iotstar.dto.CartSummaryDTO;
import vn.iotstar.dto.CategoryDTO;
import vn.iotstar.dto.ProductDTO;
import vn.iotstar.entity.User;
import vn.iotstar.repository.UserRepository;
import vn.iotstar.service.AdminStatsService;
import vn.iotstar.service.CartService;
import vn.iotstar.service.CategoryService;
import vn.iotstar.service.ProductService;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = "app.open-browser=false")
@ActiveProfiles("test")
@Transactional
class StoreCatalogAndCartServiceTests {

    @Autowired
    private CategoryService categoryService;

    @Autowired
    private ProductService productService;

    @Autowired
    private CartService cartService;

    @Autowired
    private AdminStatsService adminStatsService;

    @Autowired
    private UserRepository userRepository;

    @Test
    void categoryProductAndCartLifecycleWorks() {
        User admin = userRepository.findByUsername("admin").orElseThrow();
        User customer = userRepository.findByUsername("user01").orElseThrow();

        CategoryDTO createdCat = categoryService.create(CategoryDTO.builder()
                .name("Phụ kiện Lập trình")
                .description("Các phụ kiện hỗ trợ dev")
                .icon("🛠️")
                .build());
        assertThat(createdCat.getSlug()).isEqualTo("phu-kien-lap-trinh");

        ProductDTO createdProd = productService.create(ProductDTO.builder()
                .name("Đế tản nhiệt Nhôm CNC")
                .sku("DT-STAND-01")
                .description("Nhôm nguyên khối tản nhiệt tốt")
                .price(new BigDecimal("850000.00"))
                .stockQuantity(5)
                .categoryId(createdCat.getId())
                .build(), admin.getId());
        assertThat(createdProd.getCategoryName()).isEqualTo("Phụ kiện Lập trình");

        List<ProductDTO> searched = productService.search(createdCat.getId(), "CNC", "price_asc");
        assertThat(searched).hasSize(1);
        assertThat(searched.get(0).getSku()).isEqualTo("DT-STAND-01");

        CartSummaryDTO cart = cartService.addItem(customer.getId(), createdProd.getId(), 2);
        assertThat(cart.getTotalQuantity()).isEqualTo(2);
        assertThat(cart.getGrandTotal()).isEqualByComparingTo("1700000.00");

        cart = cartService.updateQuantity(customer.getId(), createdProd.getId(), 3);
        assertThat(cart.getTotalQuantity()).isEqualTo(3);

        cart = cartService.removeItem(customer.getId(), createdProd.getId());
        assertThat(cart.getItems()).isEmpty();

        assertThat(adminStatsService.getStats().getTotalProducts()).isGreaterThan(0);
    }
}
