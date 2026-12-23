package vn.iotstar.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Controller;
import vn.iotstar.dto.ChatMessageDTO;
import vn.iotstar.dto.SupportRoomDTO;
import vn.iotstar.entity.ChatMessage;
import vn.iotstar.security.CustomUserDetails;
import vn.iotstar.service.SupportChatService;

import java.security.Principal;
import java.time.LocalDateTime;

@Controller
@RequiredArgsConstructor
public class ChatWebSocketController {

    private final SimpMessagingTemplate messagingTemplate;
    private final SupportChatService supportChatService;

    @MessageMapping("/chat.join/{roomCode}")
    public void joinRoom(@DestinationVariable String roomCode,
                         @Payload ChatMessageDTO message,
                         Principal principal) {
        applyPrincipalIdentity(message, principal);
        message.setType(ChatMessage.MessageType.JOIN);
        if (message.getContent() == null || message.getContent().isBlank()) {
            String roleLabel = message.getSenderRole() == ChatMessage.SenderRole.SUPPORT
                    ? "Nhân viên CSKH"
                    : "Khách hàng";
            String name = message.getSenderName() != null ? message.getSenderName() : "Người dùng";
            message.setContent(roleLabel + " " + name + " đã tham gia phiên hỗ trợ.");
        }
        ChatMessageDTO saved = supportChatService.recordMessage(roomCode, message);
        messagingTemplate.convertAndSend("/topic/rooms." + roomCode, saved);
        messagingTemplate.convertAndSend("/topic/rooms", supportChatService.getAllRooms());
    }

    @MessageMapping("/chat.send/{roomCode}")
    public void sendMessage(@DestinationVariable String roomCode,
                            @Payload ChatMessageDTO message,
                            Principal principal) {
        applyPrincipalIdentity(message, principal);
        message.setType(ChatMessage.MessageType.CHAT);
        ChatMessageDTO saved = supportChatService.recordMessage(roomCode, message);
        messagingTemplate.convertAndSend("/topic/rooms." + roomCode, saved);
        messagingTemplate.convertAndSend("/topic/rooms", supportChatService.getAllRooms());
        pushUnreadNotification(roomCode, saved.getSenderRole() == ChatMessage.SenderRole.SUPPORT);
    }

    @MessageMapping("/chat.typing/{roomCode}")
    public void typing(@DestinationVariable String roomCode,
                       @Payload ChatMessageDTO message,
                       Principal principal) {
        applyPrincipalIdentity(message, principal);
        message.setType(ChatMessage.MessageType.TYPING);
        message.setRoomCode(roomCode);
        message.setTimestamp(LocalDateTime.now().toString());
        messagingTemplate.convertAndSend("/topic/rooms." + roomCode, message);
    }

    @MessageMapping("/chat.close/{roomCode}")
    public void closeRoom(@DestinationVariable String roomCode,
                          @Payload ChatMessageDTO message,
                          Principal principal) {
        applyPrincipalIdentity(message, principal);
        ChatMessageDTO closed = supportChatService.closeRoom(
                roomCode,
                message.getSenderUsername(),
                message.getSenderName()
        );
        messagingTemplate.convertAndSend("/topic/rooms." + roomCode, closed);
        messagingTemplate.convertAndSend("/topic/rooms", supportChatService.getAllRooms());
    }

    private void applyPrincipalIdentity(ChatMessageDTO message, Principal principal) {
        if (principal instanceof Authentication auth) {
            message.setSenderUsername(auth.getName());
            boolean isAdmin = auth.getAuthorities().stream()
                    .map(GrantedAuthority::getAuthority)
                    .anyMatch("ROLE_ADMIN"::equals);
            message.setSenderRole(isAdmin ? ChatMessage.SenderRole.SUPPORT : ChatMessage.SenderRole.CUSTOMER);
            if (auth.getPrincipal() instanceof CustomUserDetails details && details.getFullName() != null) {
                message.setSenderName(details.getFullName());
            } else if (message.getSenderName() == null || message.getSenderName().isBlank()) {
                message.setSenderName(auth.getName());
            }
        }
    }

    private void pushUnreadNotification(String roomCode, boolean sentBySupport) {
        try {
            SupportRoomDTO room = supportChatService.getRoom(roomCode);
            if (sentBySupport && room.getCustomerUsername() != null) {
                messagingTemplate.convertAndSend("/topic/notify." + room.getCustomerUsername(),
                        supportChatService.getUnreadSummary(room.getCustomerUsername(), false, null));
            } else if (!sentBySupport) {
                messagingTemplate.convertAndSend("/topic/notify.admins",
                        supportChatService.getUnreadSummary("admin", true, null));
            }
        } catch (Exception ignored) {
            // ignore notification errors
        }
    }
}
