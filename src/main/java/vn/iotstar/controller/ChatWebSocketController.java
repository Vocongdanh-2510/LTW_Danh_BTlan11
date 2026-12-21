package vn.iotstar.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;
import vn.iotstar.dto.ChatMessageDTO;
import vn.iotstar.entity.ChatMessage;
import vn.iotstar.service.SupportChatService;

import java.time.LocalDateTime;

@Controller
@RequiredArgsConstructor
public class ChatWebSocketController {

    private final SimpMessagingTemplate messagingTemplate;
    private final SupportChatService supportChatService;

    @MessageMapping("/chat.join/{roomCode}")
    public void joinRoom(@DestinationVariable String roomCode, @Payload ChatMessageDTO message) {
        message.setType(ChatMessage.MessageType.JOIN);
        if (message.getContent() == null || message.getContent().isBlank()) {
            String roleLabel = message.getSenderRole() == ChatMessage.SenderRole.SUPPORT
                    ? "Nhân viên CSKH"
                    : "Khách hàng";
            String name = message.getSenderName() != null ? message.getSenderName() : "Người dùng";
            message.setContent(roleLabel + " " + name + " đã tham gia phiên chat.");
        }
        ChatMessageDTO saved = supportChatService.recordMessage(roomCode, message);
        messagingTemplate.convertAndSend("/topic/rooms." + roomCode, saved);
        messagingTemplate.convertAndSend("/topic/rooms", supportChatService.getAllRooms());
    }

    @MessageMapping("/chat.send/{roomCode}")
    public void sendMessage(@DestinationVariable String roomCode, @Payload ChatMessageDTO message) {
        message.setType(ChatMessage.MessageType.CHAT);
        ChatMessageDTO saved = supportChatService.recordMessage(roomCode, message);
        messagingTemplate.convertAndSend("/topic/rooms." + roomCode, saved);
        messagingTemplate.convertAndSend("/topic/rooms", supportChatService.getAllRooms());
    }

    @MessageMapping("/chat.typing/{roomCode}")
    public void typing(@DestinationVariable String roomCode, @Payload ChatMessageDTO message) {
        message.setType(ChatMessage.MessageType.TYPING);
        message.setRoomCode(roomCode);
        message.setTimestamp(LocalDateTime.now().toString());
        messagingTemplate.convertAndSend("/topic/rooms." + roomCode, message);
    }

    @MessageMapping("/chat.close/{roomCode}")
    public void closeRoom(@DestinationVariable String roomCode, @Payload ChatMessageDTO message) {
        ChatMessageDTO closed = supportChatService.closeRoom(
                roomCode,
                message.getSenderUsername(),
                message.getSenderName()
        );
        messagingTemplate.convertAndSend("/topic/rooms." + roomCode, closed);
        messagingTemplate.convertAndSend("/topic/rooms", supportChatService.getAllRooms());
    }
}
