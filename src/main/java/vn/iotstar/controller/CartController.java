package vn.iotstar.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import vn.iotstar.dto.ApiResponse;
import vn.iotstar.dto.CartSummaryDTO;
import vn.iotstar.security.CustomUserDetails;
import vn.iotstar.service.CartService;

import java.util.Map;

@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;

    @GetMapping
    public ResponseEntity<ApiResponse<CartSummaryDTO>> getCart(Authentication authentication) {
        CustomUserDetails user = (CustomUserDetails) authentication.getPrincipal();
        return ResponseEntity.ok(ApiResponse.ok("Lấy giỏ hàng thành công.", cartService.getCart(user.getId())));
    }

    @PostMapping("/items")
    public ResponseEntity<ApiResponse<CartSummaryDTO>> addItem(
            @RequestBody Map<String, Object> body,
            Authentication authentication) {
        CustomUserDetails user = (CustomUserDetails) authentication.getPrincipal();
        Long productId = Long.valueOf(String.valueOf(body.get("productId")));
        int quantity = body.get("quantity") != null ? Integer.parseInt(String.valueOf(body.get("quantity"))) : 1;
        return ResponseEntity.ok(ApiResponse.ok("Đã thêm sản phẩm vào giỏ hàng.",
                cartService.addItem(user.getId(), productId, quantity)));
    }

    @PutMapping("/items/{productId}")
    public ResponseEntity<ApiResponse<CartSummaryDTO>> updateQuantity(
            @PathVariable Long productId,
            @RequestBody Map<String, Integer> body,
            Authentication authentication) {
        CustomUserDetails user = (CustomUserDetails) authentication.getPrincipal();
        int quantity = body.getOrDefault("quantity", 1);
        return ResponseEntity.ok(ApiResponse.ok("Đã cập nhật số lượng giỏ hàng.",
                cartService.updateQuantity(user.getId(), productId, quantity)));
    }

    @DeleteMapping("/items/{productId}")
    public ResponseEntity<ApiResponse<CartSummaryDTO>> removeItem(
            @PathVariable Long productId,
            Authentication authentication) {
        CustomUserDetails user = (CustomUserDetails) authentication.getPrincipal();
        return ResponseEntity.ok(ApiResponse.ok("Đã xóa sản phẩm khỏi giỏ hàng.",
                cartService.removeItem(user.getId(), productId)));
    }

    @DeleteMapping
    public ResponseEntity<ApiResponse<Void>> clearCart(Authentication authentication) {
        CustomUserDetails user = (CustomUserDetails) authentication.getPrincipal();
        cartService.clearCart(user.getId());
        return ResponseEntity.ok(ApiResponse.ok("Đã làm trống giỏ hàng.", null));
    }
}
