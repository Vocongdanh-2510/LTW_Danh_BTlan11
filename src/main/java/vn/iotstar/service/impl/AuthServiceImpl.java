package vn.iotstar.service.impl;

import com.nimbusds.jwt.JWTClaimsSet;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.iotstar.dto.AuthResponse;
import vn.iotstar.dto.LoginRequest;
import vn.iotstar.dto.RefreshTokenRequest;
import vn.iotstar.dto.RegisterRequest;
import vn.iotstar.entity.Role;
import vn.iotstar.entity.Token;
import vn.iotstar.entity.TokenType;
import vn.iotstar.entity.User;
import vn.iotstar.mapper.UserMapper;
import vn.iotstar.repository.RoleRepository;
import vn.iotstar.repository.TokenRepository;
import vn.iotstar.repository.UserRepository;
import vn.iotstar.security.NimbusJwtService;
import vn.iotstar.service.AuthService;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final TokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final NimbusJwtService jwtService;
    private final UserMapper userMapper;

    @Override
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new IllegalArgumentException("Username đã tồn tại.");
        }
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new IllegalArgumentException("Email đã tồn tại.");
        }

        Role userRole = roleRepository.findByName("ROLE_USER")
                .orElseThrow(() -> new IllegalStateException("Chưa khởi tạo ROLE_USER."));

        User user = User.builder()
                .username(request.getUsername().trim())
                .email(request.getEmail().trim().toLowerCase())
                .password(passwordEncoder.encode(request.getPassword()))
                .fullName(request.getFullName().trim())
                .enabled(true)
                .role(userRole)
                .build();
        User saved = userRepository.save(user);
        return issueTokenPair(saved);
    }

    @Override
    @Transactional
    public AuthResponse login(LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword())
        );

        User user = userRepository.findByUsernameOrEmail(request.getUsername(), request.getUsername())
                .orElseThrow(() -> new IllegalArgumentException("Tài khoản không tồn tại."));

        return issueTokenPair(user);
    }

    @Override
    @Transactional
    public AuthResponse refreshToken(RefreshTokenRequest request) {
        String rawRefreshToken = request.getRefreshToken().trim();
        JWTClaimsSet claims = jwtService.parseAndValidate(rawRefreshToken);

        String tokenType;
        try {
            tokenType = claims.getStringClaim("tokenType");
        } catch (Exception e) {
            throw new IllegalArgumentException("Token không hợp lệ.");
        }
        if (!TokenType.REFRESH.name().equals(tokenType)) {
            throw new IllegalArgumentException("Token gửi lên không phải là Refresh Token.");
        }

        String jti = claims.getJWTID();
        Token storedToken = tokenRepository.findByJti(jti)
                .orElseThrow(() -> new IllegalArgumentException("Refresh Token không tồn tại trong hệ thống."));

        if (storedToken.isRevoked() || storedToken.isExpired()
                || storedToken.getExpiresAt().isBefore(LocalDateTime.now())) {
            storedToken.setExpired(true);
            tokenRepository.save(storedToken);
            throw new IllegalArgumentException("Refresh Token đã bị thu hồi hoặc hết hạn. Vui lòng đăng nhập lại.");
        }

        // Rotate token: thu hồi refresh token cũ trước khi cấp cặp mới
        storedToken.setRevoked(true);
        storedToken.setExpired(true);
        tokenRepository.save(storedToken);

        User user = storedToken.getUser();
        return issueTokenPair(user);
    }

    @Override
    @Transactional
    public void revokeCurrentTokens(String accessToken, String refreshToken) {
        if (accessToken != null && !accessToken.isBlank()) {
            String jti = jwtService.extractJti(accessToken);
            if (jti != null) {
                tokenRepository.findByJti(jti).ifPresent(t -> {
                    t.setRevoked(true);
                    t.setExpired(true);
                    tokenRepository.save(t);
                });
            }
        }
        if (refreshToken != null && !refreshToken.isBlank()) {
            String refreshJti = jwtService.extractJti(refreshToken);
            if (refreshJti != null) {
                tokenRepository.findByJti(refreshJti).ifPresent(t -> {
                    t.setRevoked(true);
                    t.setExpired(true);
                    tokenRepository.save(t);
                });
            }
        }
    }

    @Override
    @Transactional
    public void revokeAllUserTokens(Long userId) {
        List<Token> validTokens = tokenRepository.findAllValidTokensByUser(userId);
        if (validTokens.isEmpty()) {
            return;
        }
        validTokens.forEach(t -> {
            t.setRevoked(true);
            t.setExpired(true);
        });
        tokenRepository.saveAll(validTokens);
    }

    private AuthResponse issueTokenPair(User user) {
        NimbusJwtService.GeneratedJwt access = jwtService.generateAccessToken(user);
        NimbusJwtService.GeneratedJwt refresh = jwtService.generateRefreshToken(user);

        saveToken(user, access);
        saveToken(user, refresh);

        return AuthResponse.builder()
                .tokenType("Bearer")
                .accessToken(access.token())
                .refreshToken(refresh.token())
                .accessExpiresInMs(jwtService.getAccessExpirationMs())
                .refreshExpiresInMs(jwtService.getRefreshExpirationMs())
                .user(userMapper.toDTO(user))
                .build();
    }

    private void saveToken(User user, NimbusJwtService.GeneratedJwt generated) {
        Token entity = Token.builder()
                .jti(generated.jti())
                .token(generated.token())
                .tokenType(generated.tokenType())
                .revoked(false)
                .expired(false)
                .expiresAt(generated.expiresAt())
                .user(user)
                .build();
        tokenRepository.save(entity);
    }
}
