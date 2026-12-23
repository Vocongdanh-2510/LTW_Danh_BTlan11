package vn.iotstar.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "dt_accounts",
        indexes = {
                @Index(name = "idx_dt_accounts_login", columnList = "login_name"),
                @Index(name = "idx_dt_accounts_email", columnList = "email_addr")
        })
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "account_id")
    private Long id;

    @Column(name = "login_name", nullable = false, unique = true, length = 50)
    private String username;

    @Column(name = "email_addr", nullable = false, unique = true, length = 150)
    private String email;

    @Column(name = "password_hash", nullable = false)
    private String password;

    @Column(name = "display_name", columnDefinition = "nvarchar(500)")
    private String fullName;

    @Column(name = "avatar_url", length = 500)
    private String images;

    @Builder.Default
    @Column(name = "is_active", nullable = false)
    private boolean enabled = true;

    @Builder.Default
    @Column(name = "registered_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "role_id", nullable = false)
    private Role role;

    @Builder.Default
    @OneToMany(mappedBy = "user", fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Product> products = new ArrayList<>();

    @Builder.Default
    @OneToMany(mappedBy = "user", fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Token> tokens = new ArrayList<>();
}
