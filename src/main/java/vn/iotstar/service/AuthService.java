package vn.iotstar.service;

import vn.iotstar.dto.AuthResponse;
import vn.iotstar.dto.LoginRequest;
import vn.iotstar.dto.RefreshTokenRequest;
import vn.iotstar.dto.RegisterRequest;

public interface AuthService {
    AuthResponse register(RegisterRequest request);

    AuthResponse login(LoginRequest request);

    AuthResponse refreshToken(RefreshTokenRequest request);

    void revokeCurrentTokens(String accessToken, String refreshToken);

    void revokeAllUserTokens(Long userId);
}
