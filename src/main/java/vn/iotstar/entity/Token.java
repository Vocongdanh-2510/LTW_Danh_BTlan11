package vn.iotstar.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "dt_jwt_tokens",
        indexes = {
                @Index(name = "idx_dt_jwt_jti", columnList = "jwt_id"),
                @Index(name = "idx_dt_jwt_account_kind", columnList = "account_id,token_kind")
        })
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Token {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "token_id")
    private Long id;

    @Column(name = "jwt_id", nullable = false, unique = true, length = 100)
    private String jti;

    @Column(name = "raw_token", nullable = false, length = 1500)
    private String token;

    @Enumerated(EnumType.STRING)
    @Column(name = "token_kind", nullable = false, length = 20)
    private TokenType tokenType;

    @Builder.Default
    @Column(name = "is_revoked", nullable = false)
    private boolean revoked = false;

    @Builder.Default
    @Column(name = "is_expired", nullable = false)
    private boolean expired = false;

    @Column(name = "expires_at", nullable = false)
    private LocalDateTime expiresAt;

    @Builder.Default
    @Column(name = "issued_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "account_id", nullable = false)
    private User user;
}
