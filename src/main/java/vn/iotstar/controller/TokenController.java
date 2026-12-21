package vn.iotstar.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import vn.iotstar.dto.ApiResponse;
import vn.iotstar.dto.TokenInfoDTO;
import vn.iotstar.security.CustomUserDetails;
import vn.iotstar.service.TokenService;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class TokenController {

    private final TokenService tokenService;

    @GetMapping("/tokens/my")
    public ResponseEntity<ApiResponse<List<TokenInfoDTO>>> myTokens(Authentication authentication) {
        CustomUserDetails user = (CustomUserDetails) authentication.getPrincipal();
        return ResponseEntity.ok(ApiResponse.ok("Danh sách token của bạn trong database.", tokenService.findMyTokens(user.getId())));
    }

    @PostMapping("/tokens/{id}/revoke")
    public ResponseEntity<ApiResponse<Void>> revokeMyToken(@PathVariable Long id, Authentication authentication) {
        CustomUserDetails user = (CustomUserDetails) authentication.getPrincipal();
        tokenService.revokeTokenByIdForUser(id, user.getId());
        return ResponseEntity.ok(ApiResponse.ok("Đã thu hồi token ID " + id + ".", null));
    }

    @GetMapping("/admin/tokens")
    public ResponseEntity<ApiResponse<List<TokenInfoDTO>>> allTokens() {
        return ResponseEntity.ok(ApiResponse.ok("Danh sách toàn bộ token trong database (ADMIN).", tokenService.findAllTokens()));
    }

    @PostMapping("/admin/tokens/{id}/revoke")
    public ResponseEntity<ApiResponse<Void>> adminRevokeToken(@PathVariable Long id) {
        tokenService.revokeTokenById(id);
        return ResponseEntity.ok(ApiResponse.ok("ADMIN đã thu hồi token ID " + id + ".", null));
    }
}
