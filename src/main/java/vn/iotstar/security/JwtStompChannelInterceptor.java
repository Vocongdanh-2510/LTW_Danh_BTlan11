package vn.iotstar.security;

import com.nimbusds.jwt.JWTClaimsSet;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;
import vn.iotstar.entity.TokenType;
import vn.iotstar.repository.TokenRepository;
import vn.iotstar.service.SupportChatService;

import java.security.Principal;

@Component
@RequiredArgsConstructor
public class JwtStompChannelInterceptor implements ChannelInterceptor {

    private final NimbusJwtService jwtService;
    private final CustomUserDetailsService userDetailsService;
    private final TokenRepository tokenRepository;
    private final SupportChatService supportChatService;

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null || accessor.getCommand() == null) {
            return message;
        }

        StompCommand command = accessor.getCommand();
        if (StompCommand.CONNECT.equals(command)) {
            authenticateStompConnect(accessor);
        } else if (StompCommand.SUBSCRIBE.equals(command)) {
            authorizeSubscribe(accessor);
        } else if (StompCommand.SEND.equals(command)) {
            authorizeSend(accessor);
        }
        return message;
    }

    private void authenticateStompConnect(StompHeaderAccessor accessor) {
        String authHeader = accessor.getFirstNativeHeader("Authorization");
        if (authHeader == null || authHeader.isBlank()) {
            authHeader = accessor.getFirstNativeHeader("authorization");
        }
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            throw new AccessDeniedException("Thiếu JWT Access Token khi kết nối WebSocket.");
        }

        String token = authHeader.substring(7).trim();
        try {
            JWTClaimsSet claims = jwtService.parseAndValidate(token);
            String tokenType = claims.getStringClaim("tokenType");
            if (!TokenType.ACCESS.name().equals(tokenType)) {
                throw new AccessDeniedException("Token WebSocket không phải loại ACCESS.");
            }
            String jti = claims.getJWTID();
            boolean validInDb = tokenRepository.findByJti(jti)
                    .map(t -> !t.isRevoked() && !t.isExpired())
                    .orElse(false);
            if (!validInDb) {
                throw new AccessDeniedException("Token WebSocket đã hết hạn hoặc bị thu hồi.");
            }

            UserDetails userDetails = userDetailsService.loadUserByUsername(claims.getSubject());
            if (!userDetails.isEnabled()) {
                throw new AccessDeniedException("Tài khoản đã bị vô hiệu hóa.");
            }
            UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                    userDetails, null, userDetails.getAuthorities());
            accessor.setUser(auth);
        } catch (AccessDeniedException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new AccessDeniedException("Không thể xác thực JWT cho phiên WebSocket.");
        }
    }

    private void authorizeSubscribe(StompHeaderAccessor accessor) {
        Principal principal = accessor.getUser();
        if (principal == null) {
            throw new AccessDeniedException("Phiên WebSocket chưa được xác thực.");
        }
        String destination = accessor.getDestination();
        if (destination == null) {
            throw new AccessDeniedException("Destination không hợp lệ.");
        }
        boolean isAdmin = isAdmin(principal);
        String username = principal.getName();

        if ("/topic/rooms".equals(destination) || "/topic/notify.admins".equals(destination)) {
            if (!isAdmin) {
                throw new AccessDeniedException("Chỉ quản trị viên mới được đăng ký hàng đợi hỗ trợ.");
            }
            return;
        }

        if (destination.startsWith("/topic/rooms.")) {
            String roomCode = destination.substring("/topic/rooms.".length());
            if (!supportChatService.canAccessRoom(roomCode, username, isAdmin)) {
                throw new AccessDeniedException("Bạn không có quyền theo dõi phòng hỗ trợ " + roomCode);
            }
            return;
        }

        if (destination.startsWith("/topic/notify.")) {
            String targetUser = destination.substring("/topic/notify.".length());
            if (!isAdmin && !username.equalsIgnoreCase(targetUser)) {
                throw new AccessDeniedException("Không thể đăng ký thông báo của tài khoản khác.");
            }
            return;
        }

        if (destination.startsWith("/user/queue/")) {
            return;
        }

        throw new AccessDeniedException("Destination không được phép subscribe: " + destination);
    }

    private void authorizeSend(StompHeaderAccessor accessor) {
        Principal principal = accessor.getUser();
        if (principal == null) {
            throw new AccessDeniedException("Phiên WebSocket chưa được xác thực.");
        }
        String destination = accessor.getDestination();
        if (destination == null || !destination.startsWith("/app/chat.")) {
            throw new AccessDeniedException("Destination gửi không hợp lệ.");
        }
        int lastSlash = destination.lastIndexOf('/');
        if (lastSlash < 0 || lastSlash == destination.length() - 1) {
            throw new AccessDeniedException("Thiếu mã phòng trong destination.");
        }
        String roomCode = destination.substring(lastSlash + 1);
        if (!supportChatService.canAccessRoom(roomCode, principal.getName(), isAdmin(principal))) {
            throw new AccessDeniedException("Bạn không có quyền gửi tin vào phòng " + roomCode);
        }
    }

    private boolean isAdmin(Principal principal) {
        if (principal instanceof Authentication auth) {
            return auth.getAuthorities().stream()
                    .map(GrantedAuthority::getAuthority)
                    .anyMatch("ROLE_ADMIN"::equals);
        }
        return false;
    }
}
