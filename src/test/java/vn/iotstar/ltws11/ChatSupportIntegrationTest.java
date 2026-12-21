package vn.iotstar.ltws11;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.messaging.converter.JacksonJsonMessageConverter;
import org.springframework.messaging.simp.stomp.StompFrameHandler;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;
import vn.iotstar.ltws11.model.ChatMessage;
import vn.iotstar.ltws11.model.SupportRoom;
import vn.iotstar.ltws11.service.ChatRoomService;

import java.lang.reflect.Type;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ChatSupportIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private ChatRoomService chatRoomService;

    @Test
    void roomLifecycleTracksUnreadAndCloseState() {
        SupportRoom room = chatRoomService.createOrGetRoom("ROOM-UNIT-01", "Nguyễn Văn A", "Hỗ trợ đơn hàng");
        assertThat(room.getStatus()).isEqualTo(SupportRoom.RoomStatus.WAITING);

        chatRoomService.recordMessage(room.getRoomId(), ChatMessage.builder()
                .sender("Nguyễn Văn A")
                .senderRole(ChatMessage.SenderRole.CUSTOMER)
                .content("Đơn hàng của tôi đang ở đâu?")
                .type(ChatMessage.MessageType.CHAT)
                .build());
        assertThat(chatRoomService.getRoom(room.getRoomId()).getUnreadCount()).isEqualTo(1);

        chatRoomService.recordMessage(room.getRoomId(), ChatMessage.builder()
                .sender("CSKH Minh Anh")
                .senderRole(ChatMessage.SenderRole.SUPPORT)
                .content("Đơn hàng đang được giao trong hôm nay ạ.")
                .type(ChatMessage.MessageType.CHAT)
                .build());

        SupportRoom updated = chatRoomService.getRoom(room.getRoomId());
        assertThat(updated.getStatus()).isEqualTo(SupportRoom.RoomStatus.ACTIVE);
        assertThat(updated.getUnreadCount()).isZero();
        assertThat(chatRoomService.getMessages(room.getRoomId())).hasSize(2);

        chatRoomService.closeRoom(room.getRoomId(), "CSKH Minh Anh");
        assertThat(chatRoomService.getRoom(room.getRoomId()).getStatus()).isEqualTo(SupportRoom.RoomStatus.CLOSED);
    }

    @Test
    void stompWebSocketDeliversCustomerAndSupportMessagesInRealTime() throws Exception {
        WebSocketStompClient stompClient = new WebSocketStompClient(new StandardWebSocketClient());
        stompClient.setMessageConverter(new JacksonJsonMessageConverter());

        String url = "ws://localhost:" + port + "/ws-native";
        StompSession session = stompClient.connectAsync(url, new StompSessionHandlerAdapter() {})
                .get(5, TimeUnit.SECONDS);

        String roomId = "ROOM-WS-TEST";
        BlockingQueue<ChatMessage> received = new LinkedBlockingQueue<>();

        session.subscribe("/topic/rooms." + roomId, new StompFrameHandler() {
            @Override
            public Type getPayloadType(StompHeaders headers) {
                return ChatMessage.class;
            }

            @Override
            public void handleFrame(StompHeaders headers, Object payload) {
                received.offer((ChatMessage) payload);
            }
        });

        // Đợi ngắn để subscription đăng ký xong trên broker
        Thread.sleep(200);

        session.send("/app/chat.send/" + roomId, ChatMessage.builder()
                .sender("Khách Test")
                .senderRole(ChatMessage.SenderRole.CUSTOMER)
                .topic("Hỗ trợ kỹ thuật")
                .content("Xin chào CSKH!")
                .type(ChatMessage.MessageType.CHAT)
                .build());

        ChatMessage broadcast = received.poll(5, TimeUnit.SECONDS);
        assertThat(broadcast).isNotNull();
        assertThat(broadcast.getSender()).isEqualTo("Khách Test");
        assertThat(broadcast.getContent()).isEqualTo("Xin chào CSKH!");
        assertThat(broadcast.getRoomId()).isEqualTo(roomId);

        session.disconnect();
        stompClient.stop();
    }
}
