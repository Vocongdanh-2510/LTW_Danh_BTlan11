package vn.iotstar.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.*;
import vn.iotstar.dto.*;
import vn.iotstar.entity.ChatMessage;
import vn.iotstar.entity.SupportRoom;
import vn.iotstar.security.CustomUserDetails;
import vn.iotstar.service.SupportChatService;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/support")
@RequiredArgsConstructor
public class SupportRoomRestController {

    private final SupportChatService supportChatService;
    private final SimpMessagingTemplate messagingTemplate;

    @GetMapping("/rooms")
    public ResponseEntity<ApiResponse<List<SupportRoomDTO>>> listRooms(
            @RequestParam(required = false) SupportRoom.RoomStatus status,
            Authentication authentication) {
        boolean isAdmin = isAdmin(authentication);
        List<SupportRoomDTO> rooms = isAdmin
                ? (status != null ? supportChatService.getRoomsByStatus(status) : supportChatService.getAllRooms())
                : supportChatService.getRoomsForCustomer(authentication.getName());
        return ResponseEntity.ok(ApiResponse.ok("Lấy danh sách phiên hỗ trợ thành công", rooms));
    }

    @PostMapping("/rooms")
    public ResponseEntity<ApiResponse<SupportRoomDTO>> createRoom(
            @RequestBody Map<String, Object> payload,
            Authentication authentication) {
        String roomCode = payload.get("roomCode") != null ? String.valueOf(payload.get("roomCode")) : null;
        String customerName = payload.get("customerName") != null ? String.valueOf(payload.get("customerName")) : null;
        String topic = payload.get("topic") != null ? String.valueOf(payload.get("topic")) : null;
        String initialMessage = payload.get("initialMessage") != null ? String.valueOf(payload.get("initialMessage")) : null;
        Long productId = null;
        if (payload.get("productId") != null && !String.valueOf(payload.get("productId")).isBlank()) {
            productId = Long.valueOf(String.valueOf(payload.get("productId")));
        }

        if ((customerName == null || customerName.isBlank())
                && authentication.getPrincipal() instanceof CustomUserDetails details) {
            customerName = details.getFullName();
        }
        SupportRoomDTO room = supportChatService.createOrGetRoom(
                roomCode,
                authentication.getName(),
                customerName,
                topic,
                productId
        );

        if (initialMessage != null && !initialMessage.isBlank()) {
            ChatMessageDTO firstMsg = supportChatService.recordMessage(room.getRoomCode(), ChatMessageDTO.builder()
                    .roomCode(room.getRoomCode())
                    .senderUsername(authentication.getName())
                    .senderName(customerName)
                    .senderRole(isAdmin(authentication) ? ChatMessage.SenderRole.SUPPORT : ChatMessage.SenderRole.CUSTOMER)
                    .content(initialMessage.trim())
                    .type(ChatMessage.MessageType.CHAT)
                    .build());
            messagingTemplate.convertAndSend("/topic/rooms." + room.getRoomCode(), firstMsg);
            room = supportChatService.getRoom(room.getRoomCode());
        }

        messagingTemplate.convertAndSend("/topic/rooms", supportChatService.getAllRooms());
        messagingTemplate.convertAndSend("/topic/notify.admins",
                supportChatService.getUnreadSummary("admin", true, null));
        return ResponseEntity.ok(ApiResponse.ok("Tạo phiên hỗ trợ thành công", room));
    }

    @GetMapping("/rooms/{roomCode}")
    public ResponseEntity<ApiResponse<SupportRoomDTO>> getRoom(
            @PathVariable String roomCode,
            Authentication authentication) {
        ensureAccess(roomCode, authentication);
        return ResponseEntity.ok(ApiResponse.ok("Lấy thông tin phiên hỗ trợ thành công",
                supportChatService.getRoom(roomCode)));
    }

    @GetMapping("/rooms/{roomCode}/messages")
    public ResponseEntity<ApiResponse<List<ChatMessageDTO>>> getMessages(
            @PathVariable String roomCode,
            Authentication authentication) {
        ensureAccess(roomCode, authentication);
        return ResponseEntity.ok(ApiResponse.ok("Lấy lịch sử tin nhắn thành công",
                supportChatService.getMessages(roomCode)));
    }

    @PostMapping("/rooms/{roomCode}/read")
    public ResponseEntity<ApiResponse<Void>> markRead(
            @PathVariable String roomCode,
            Authentication authentication) {
        ensureAccess(roomCode, authentication);
        boolean isAdmin = isAdmin(authentication);
        supportChatService.markRoomRead(roomCode, isAdmin);
        messagingTemplate.convertAndSend("/topic/rooms", supportChatService.getAllRooms());
        if (isAdmin) {
            messagingTemplate.convertAndSend("/topic/notify.admins",
                    supportChatService.getUnreadSummary("admin", true, null));
        } else {
            messagingTemplate.convertAndSend("/topic/notify." + authentication.getName(),
                    supportChatService.getUnreadSummary(authentication.getName(), false, getUserId(authentication)));
        }
        return ResponseEntity.ok(ApiResponse.ok("Đã đánh dấu đã đọc", null));
    }

    @PatchMapping("/rooms/{roomCode}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<ChatMessageDTO>> updateStatus(
            @PathVariable String roomCode,
            @Valid @RequestBody SupportStatusRequest request,
            Authentication authentication) {
        String actorName = (authentication.getPrincipal() instanceof CustomUserDetails details)
                ? details.getFullName()
                : authentication.getName();
        ChatMessageDTO statusMsg = supportChatService.updateRoomStatus(
                roomCode, request.getStatus(), authentication.getName(), actorName);
        messagingTemplate.convertAndSend("/topic/rooms." + roomCode, statusMsg);
        messagingTemplate.convertAndSend("/topic/rooms", supportChatService.getAllRooms());
        return ResponseEntity.ok(ApiResponse.ok("Cập nhật trạng thái thành công", statusMsg));
    }

    @PostMapping("/rooms/{roomCode}/close")
    public ResponseEntity<ApiResponse<ChatMessageDTO>> closeRoom(
            @PathVariable String roomCode,
            Authentication authentication) {
        ensureAccess(roomCode, authentication);
        String actorName = (authentication.getPrincipal() instanceof CustomUserDetails details)
                ? details.getFullName()
                : authentication.getName();
        ChatMessageDTO closed = supportChatService.closeRoom(roomCode, authentication.getName(), actorName);
        messagingTemplate.convertAndSend("/topic/rooms." + roomCode, closed);
        messagingTemplate.convertAndSend("/topic/rooms", supportChatService.getAllRooms());
        return ResponseEntity.ok(ApiResponse.ok("Đã đóng phiên hỗ trợ", closed));
    }

    @GetMapping("/notifications")
    public ResponseEntity<ApiResponse<UnreadNotificationDTO>> notifications(Authentication authentication) {
        boolean isAdmin = isAdmin(authentication);
        UnreadNotificationDTO summary = supportChatService.getUnreadSummary(
                authentication.getName(), isAdmin, getUserId(authentication));
        return ResponseEntity.ok(ApiResponse.ok("Lấy thông báo chưa đọc thành công", summary));
    }

    private void ensureAccess(String roomCode, Authentication auth) {
        if (!supportChatService.canAccessRoom(roomCode, auth.getName(), isAdmin(auth))) {
            throw new AccessDeniedException("Bạn không có quyền truy cập phiên hỗ trợ " + roomCode);
        }
    }

    private boolean isAdmin(Authentication auth) {
        return auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch("ROLE_ADMIN"::equals);
    }

    private Long getUserId(Authentication auth) {
        return (auth.getPrincipal() instanceof CustomUserDetails details) ? details.getId() : null;
    }
}
