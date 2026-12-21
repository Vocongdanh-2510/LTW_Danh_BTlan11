package vn.iotstar.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import vn.iotstar.dto.*;
import vn.iotstar.security.CustomUserDetails;
import vn.iotstar.service.AuthService;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<AuthResponse>> register(@Valid @RequestBody RegisterRequest request) {
        AuthResponse res = authService.register(request);
        return ResponseEntity.ok(ApiResponse.ok("Đăng ký thành công và đã cấp cặp Nimbus JWT.", res));
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>> login(@Valid @RequestBody LoginRequest request) {
        AuthResponse res = authService.login(request);
        return ResponseEntity.ok(ApiResponse.ok("Đăng nhập thành công.", res));
    }

    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<AuthResponse>> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        AuthResponse res = authService.refreshToken(request);
        return ResponseEntity.ok(ApiResponse.ok("Làm mới token thành công (đã rotate Refresh Token cũ).", res));
    }

    @PostMapping({"/logout", "/revoke"})
    public ResponseEntity<ApiResponse<Void>> logout(HttpServletRequest httpRequest,
                                                    @RequestBody(required = false) RevokeTokenRequest body) {
        String authHeader = httpRequest.getHeader("Authorization");
        String accessToken = (authHeader != null && authHeader.startsWith("Bearer "))
                ? authHeader.substring(7).trim()
                : null;
        String refreshToken = body != null ? body.getRefreshToken() : null;
        authService.revokeCurrentTokens(accessToken, refreshToken);
        return ResponseEntity.ok(ApiResponse.ok("Đã thu hồi (revoke) token hiện tại trong database.", null));
    }

    @PostMapping("/revoke-all")
    public ResponseEntity<ApiResponse<Void>> revokeAll(Authentication authentication) {
        CustomUserDetails user = (CustomUserDetails) authentication.getPrincipal();
        authService.revokeAllUserTokens(user.getId());
        return ResponseEntity.ok(ApiResponse.ok("Đã thu hồi toàn bộ token của tài khoản " + user.getUsername() + ".", null));
    }
}
