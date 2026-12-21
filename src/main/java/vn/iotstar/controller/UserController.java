package vn.iotstar.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.iotstar.dto.ApiResponse;
import vn.iotstar.dto.UserDTO;
import vn.iotstar.mapper.UserMapper;
import vn.iotstar.repository.UserRepository;
import vn.iotstar.security.CustomUserDetails;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class UserController {

    private final UserRepository userRepository;
    private final UserMapper userMapper;

    @GetMapping("/users/me")
    public ResponseEntity<ApiResponse<UserDTO>> getCurrentUser(Authentication authentication) {
        CustomUserDetails principal = (CustomUserDetails) authentication.getPrincipal();
        UserDTO dto = userRepository.findById(principal.getId())
                .map(userMapper::toDTO)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy người dùng."));
        return ResponseEntity.ok(ApiResponse.ok("Lấy thông tin hồ sơ thành công.", dto));
    }

    @GetMapping("/admin/users")
    public ResponseEntity<ApiResponse<List<UserDTO>>> getAllUsers() {
        List<UserDTO> list = userRepository.findAll().stream().map(userMapper::toDTO).toList();
        return ResponseEntity.ok(ApiResponse.ok("Lấy danh sách tất cả user thành công (ADMIN).", list));
    }
}
