package vn.iotstar;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.messaging.converter.JacksonJsonMessageConverter;
import org.springframework.messaging.simp.stomp.StompFrameHandler;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;
import vn.iotstar.dto.ChatMessageDTO;
import vn.iotstar.dto.SupportRoomDTO;
import vn.iotstar.entity.ChatMessage;
import vn.iotstar.entity.SupportRoom;
import vn.iotstar.service.SupportChatService;

import java.lang.reflect.Type;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "app.open-browser=false"
)
@ActiveProfiles("test")
class WebSocketSupportChatTests {

    @LocalServerPort
    private int port;

    @Autowired
    private SupportChatService supportChatService;

    @Test
    void stompWebSocketPersistsAndBroadcastsSupportMessages() throws Exception {
        String roomCode = "ROOM-TEST-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        SupportRoomDTO created = supportChatService.createOrGetRoom(roomCode, "user01", "Võ Công Danh", "Hỗ trợ đơn hàng");
        assertThat(created.getStatus()).isEqualTo(SupportRoom.RoomStatus.WAITING);

        WebSocketStompClient stompClient = new WebSocketStompClient(new StandardWebSocketClient());
        stompClient.setMessageConverter(new JacksonJsonMessageConverter());

        String url = "ws://localhost:" + port + "/ws-native";
        StompSession session = stompClient.connectAsync(url, new StompSessionHandlerAdapter() {})
                .get(5, TimeUnit.SECONDS);

        BlockingQueue<ChatMessageDTO> received = new LinkedBlockingQueue<>();
        session.subscribe("/topic/rooms." + roomCode, new StompFrameHandler() {
            @Override
            public Type getPayloadType(StompHeaders headers) {
                return ChatMessageDTO.class;
            }

            @Override
            public void handleFrame(StompHeaders headers, Object payload) {
                received.offer((ChatMessageDTO) payload);
            }
        });

        Thread.sleep(200);

        session.send("/app/chat.send/" + roomCode, ChatMessageDTO.builder()
                .senderUsername("user01")
                .senderName("Võ Công Danh")
                .senderRole(ChatMessage.SenderRole.CUSTOMER)
                .content("Kiểm tra đơn hàng giúp mình!")
                .type(ChatMessage.MessageType.CHAT)
                .build());

        ChatMessageDTO broadcast = received.poll(5, TimeUnit.SECONDS);
        assertThat(broadcast).isNotNull();
        assertThat(broadcast.getRoomCode()).isEqualTo(roomCode);
        assertThat(broadcast.getContent()).isEqualTo("Kiểm tra đơn hàng giúp mình!");

        assertThat(supportChatService.getMessages(roomCode))
                .anyMatch(m -> "Kiểm tra đơn hàng giúp mình!".equals(m.getContent()));

        session.disconnect();
        stompClient.stop();
    }
}
