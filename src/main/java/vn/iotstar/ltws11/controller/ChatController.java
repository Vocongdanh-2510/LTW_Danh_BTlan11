package vn.iotstar.ltws11.controller;

import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;
import vn.iotstar.ltws11.model.ChatMessage;
import vn.iotstar.ltws11.service.ChatRoomService;

import java.time.Instant;

@Controller
public class ChatController {

    private final SimpMessagingTemplate messagingTemplate;
    private final ChatRoomService chatRoomService;

    public ChatController(SimpMessagingTemplate messagingTemplate, ChatRoomService chatRoomService) {
        this.messagingTemplate = messagingTemplate;
        this.chatRoomService = chatRoomService;
    }

    @MessageMapping("/chat.join/{roomId}")
    public void joinRoom(@DestinationVariable String roomId, @Payload ChatMessage message) {
        message.setType(ChatMessage.MessageType.JOIN);
        if (message.getContent() == null || message.getContent().isBlank()) {
            String roleLabel = message.getSenderRole() == ChatMessage.SenderRole.SUPPORT
                    ? "Nhân viên hỗ trợ"
                    : "Khách hàng";
            message.setContent(roleLabel + " " + message.getSender() + " đã tham gia phiên chat.");
        }
        ChatMessage saved = chatRoomService.recordMessage(roomId, message);
        messagingTemplate.convertAndSend("/topic/rooms." + roomId, saved);
        messagingTemplate.convertAndSend("/topic/rooms", chatRoomService.getAllRooms());
    }

    @MessageMapping("/chat.send/{roomId}")
    public void sendMessage(@DestinationVariable String roomId, @Payload ChatMessage message) {
        message.setType(ChatMessage.MessageType.CHAT);
        ChatMessage saved = chatRoomService.recordMessage(roomId, message);
        messagingTemplate.convertAndSend("/topic/rooms." + roomId, saved);
        messagingTemplate.convertAndSend("/topic/rooms", chatRoomService.getAllRooms());
    }

    @MessageMapping("/chat.typing/{roomId}")
    public void typing(@DestinationVariable String roomId, @Payload ChatMessage message) {
        message.setType(ChatMessage.MessageType.TYPING);
        message.setRoomId(roomId);
        message.setTimestamp(Instant.now().toString());
        messagingTemplate.convertAndSend("/topic/rooms." + roomId, message);
    }

    @MessageMapping("/chat.close/{roomId}")
    public void closeRoom(@DestinationVariable String roomId, @Payload ChatMessage message) {
        ChatMessage closed = chatRoomService.closeRoom(roomId, message.getSender());
        messagingTemplate.convertAndSend("/topic/rooms." + roomId, closed);
        messagingTemplate.convertAndSend("/topic/rooms", chatRoomService.getAllRooms());
    }
}
