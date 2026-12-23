package vn.iotstar.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import vn.iotstar.dto.ApiResponse;
import vn.iotstar.dto.ProductDTO;
import vn.iotstar.security.CustomUserDetails;
import vn.iotstar.service.ProductService;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    @GetMapping("/api/products")
    public ResponseEntity<ApiResponse<List<ProductDTO>>> list(
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String sort) {
        List<ProductDTO> results = (categoryId == null && (q == null || q.isBlank()) && (sort == null || sort.isBlank()))
                ? productService.findAll()
                : productService.search(categoryId, q, sort);
        return ResponseEntity.ok(ApiResponse.ok("Lấy danh sách sản phẩm thành công.", results));
    }

    @GetMapping("/api/products/{id}")
    public ResponseEntity<ApiResponse<ProductDTO>> detail(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Lấy chi tiết sản phẩm thành công.", productService.findById(id)));
    }

    @PostMapping({"/api/products", "/api/admin/products"})
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<ProductDTO>> create(@Valid @RequestBody ProductDTO dto,
                                                          Authentication authentication) {
        CustomUserDetails user = (CustomUserDetails) authentication.getPrincipal();
        ProductDTO created = productService.create(dto, user.getId());
        return ResponseEntity.ok(ApiResponse.ok("Tạo sản phẩm thành công.", created));
    }

    @PutMapping({"/api/products/{id}", "/api/admin/products/{id}"})
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<ProductDTO>> update(@PathVariable Long id,
                                                          @Valid @RequestBody ProductDTO dto) {
        return ResponseEntity.ok(ApiResponse.ok("Cập nhật sản phẩm thành công.", productService.update(id, dto)));
    }

    @DeleteMapping({"/api/products/{id}", "/api/admin/products/{id}"})
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long id) {
        productService.delete(id);
        return ResponseEntity.ok(ApiResponse.ok("Xóa sản phẩm thành công.", null));
    }
}
