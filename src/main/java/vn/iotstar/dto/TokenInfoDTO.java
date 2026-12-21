package vn.iotstar.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TokenInfoDTO {
    private Long id;
    private String jti;
    private String tokenType;
    private boolean revoked;
    private boolean expired;
    private LocalDateTime expiresAt;
    private LocalDateTime createdAt;
    private Long userId;
    private String username;
}
