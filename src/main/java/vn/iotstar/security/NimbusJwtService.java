package vn.iotstar.security;

import com.nimbusds.jose.*;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import jakarta.annotation.PostConstruct;
import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import vn.iotstar.entity.TokenType;
import vn.iotstar.entity.User;

import java.nio.charset.StandardCharsets;
import java.text.ParseException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.UUID;

@Service
public class NimbusJwtService {

    @Value("${jwt.secret}")
    private String jwtSecret;

    @Value("${jwt.issuer:vn.iotstar.ltws10}")
    private String issuer;

    @Getter
    @Value("${jwt.access-expiration:900000}")
    private long accessExpirationMs;

    @Getter
    @Value("${jwt.refresh-expiration:604800000}")
    private long refreshExpirationMs;

    private byte[] secretBytes;

    @PostConstruct
    public void init() {
        this.secretBytes = jwtSecret.getBytes(StandardCharsets.UTF_8);
        if (this.secretBytes.length < 32) {
            throw new IllegalStateException("JWT_SECRET phải có độ dài tối thiểu 32 bytes (256 bits) cho HS256.");
        }
    }

    public record GeneratedJwt(String token, String jti, TokenType tokenType, LocalDateTime expiresAt) {
    }

    public GeneratedJwt generateAccessToken(User user) {
        return generateToken(user, TokenType.ACCESS, accessExpirationMs);
    }

    public GeneratedJwt generateRefreshToken(User user) {
        return generateToken(user, TokenType.REFRESH, refreshExpirationMs);
    }

    private GeneratedJwt generateToken(User user, TokenType tokenType, long expirationMs) {
        try {
            String jti = UUID.randomUUID().toString();
            Instant now = Instant.now();
            Instant exp = now.plusMillis(expirationMs);

            JWSHeader header = new JWSHeader.Builder(JWSAlgorithm.HS256)
                    .type(JOSEObjectType.JWT)
                    .build();

            JWTClaimsSet.Builder claimsBuilder = new JWTClaimsSet.Builder()
                    .subject(user.getUsername())
                    .issuer(issuer)
                    .jwtID(jti)
                    .issueTime(Date.from(now))
                    .expirationTime(Date.from(exp))
                    .claim("userId", user.getId())
                    .claim("email", user.getEmail())
                    .claim("fullName", user.getFullName())
                    .claim("role", user.getRole().getName())
                    .claim("tokenType", tokenType.name());

            SignedJWT signedJWT = new SignedJWT(header, claimsBuilder.build());
            JWSSigner signer = new MACSigner(secretBytes);
            signedJWT.sign(signer);

            LocalDateTime expiresAt = LocalDateTime.ofInstant(exp, ZoneId.systemDefault());
            return new GeneratedJwt(signedJWT.serialize(), jti, tokenType, expiresAt);
        } catch (JOSEException e) {
            throw new IllegalStateException("Không thể tạo Nimbus JWT token", e);
        }
    }

    public JWTClaimsSet parseAndValidate(String token) {
        try {
            SignedJWT signedJWT = SignedJWT.parse(token);
            JWSVerifier verifier = new MACVerifier(secretBytes);
            if (!signedJWT.verify(verifier)) {
                throw new IllegalArgumentException("Chữ ký JWT không hợp lệ.");
            }
            JWTClaimsSet claims = signedJWT.getJWTClaimsSet();
            Date exp = claims.getExpirationTime();
            if (exp == null || exp.before(new Date())) {
                throw new IllegalArgumentException("JWT đã hết hạn.");
            }
            if (issuer != null && !issuer.equals(claims.getIssuer())) {
                throw new IllegalArgumentException("Issuer của JWT không hợp lệ.");
            }
            return claims;
        } catch (ParseException | JOSEException e) {
            throw new IllegalArgumentException("JWT không đúng định dạng hoặc không thể xác thực.", e);
        }
    }

    public String extractJti(String token) {
        try {
            return SignedJWT.parse(token).getJWTClaimsSet().getJWTID();
        } catch (ParseException e) {
            return null;
        }
    }
}
