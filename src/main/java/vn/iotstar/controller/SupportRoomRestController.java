package vn.iotstar.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.*;
import vn.iotstar.dto.ApiResponse;
import vn.iotstar.dto.ChatMessageDTO;
import vn.iotstar.dto.SupportRoomDTO;
import vn.iotstar.security.CustomUserDetails;
import vn.iotstar.service.SupportChatService;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/support/rooms")
@RequiredArgsConstructor
public class SupportRoomRestController {

    private final SupportChatService supportChatService;
    private final SimpMessagingTemplate messagingTemplate;

    @GetMapping
    public ResponseEntity<ApiResponse<List<SupportRoomDTO>>> listRooms(Authentication authentication) {
        boolean isAdmin = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch("ROLE_ADMIN"::equals);

        List<SupportRoomDTO> rooms = isAdmin
                ? supportChatService.getAllRooms()
                : supportChatService.getRoomsForCustomer(authentication.getName());
        return ResponseEntity.ok(ApiResponse.ok("Lấy danh sách phiên hỗ trợ thành công", rooms));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<SupportRoomDTO>> createRoom(
            @RequestBody Map<String, String> payload,
            Authentication authentication) {
        String customerName = payload.get("customerName");
        if ((customerName == null || customerName.isBlank())
                && authentication.getPrincipal() instanceof CustomUserDetails details) {
            customerName = details.getFullName();
        }
        SupportRoomDTO room = supportChatService.createOrGetRoom(
                payload.get("roomCode"),
                authentication.getName(),
                customerName,
                payload.get("topic")
        );
        messagingTemplate.convertAndSend("/topic/rooms", supportChatService.getAllRooms());
        return ResponseEntity.ok(ApiResponse.ok("Tạo phiên hỗ trợ thành công", room));
    }

    @GetMapping("/{roomCode}/messages")
    public ResponseEntity<ApiResponse<List<ChatMessageDTO>>> getMessages(@PathVariable String roomCode) {
        return ResponseEntity.ok(ApiResponse.ok("Lấy lịch sử tin nhắn thành công",
                supportChatService.getMessages(roomCode)));
    }

    @PostMapping("/{roomCode}/read")
    public ResponseEntity<ApiResponse<Void>> markRead(@PathVariable String roomCode) {
        supportChatService.markRoomRead(roomCode);
        messagingTemplate.convertAndSend("/topic/rooms", supportChatService.getAllRooms());
        return ResponseEntity.ok(ApiResponse.ok("Đã đánh dấu đã đọc", null));
    }

    @PostMapping("/{roomCode}/close")
    public ResponseEntity<ApiResponse<ChatMessageDTO>> closeRoom(
            @PathVariable String roomCode,
            Authentication authentication) {
        String actorName = (authentication.getPrincipal() instanceof CustomUserDetails details)
                ? details.getFullName()
                : authentication.getName();
        ChatMessageDTO closed = supportChatService.closeRoom(roomCode, authentication.getName(), actorName);
        messagingTemplate.convertAndSend("/topic/rooms." + roomCode, closed);
        messagingTemplate.convertAndSend("/topic/rooms", supportChatService.getAllRooms());
        return ResponseEntity.ok(ApiResponse.ok("Đã đóng phiên hỗ trợ", closed));
    }
}
