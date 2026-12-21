package vn.iotstar.ltws11.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        // Endpoint SockJS cho trình duyệt (hỗ trợ fallback nếu mạng chặn WebSocket)
        registry.addEndpoint("/ws")
                .setAllowedOriginPatterns("*")
                .withSockJS();

        // Endpoint WebSocket thuần cho các client STOMP native hoặc integration test
        registry.addEndpoint("/ws-native")
                .setAllowedOriginPatterns("*");
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        // Client đăng ký nhận tin nhắn qua /topic/... hoặc /queue/...
        registry.enableSimpleBroker("/topic", "/queue");
        // Client gửi tin nhắn lên server qua tiền tố /app/...
        registry.setApplicationDestinationPrefixes("/app");
    }
}
