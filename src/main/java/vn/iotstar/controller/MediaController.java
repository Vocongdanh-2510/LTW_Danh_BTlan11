package vn.iotstar.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import vn.iotstar.dto.ApiResponse;
import vn.iotstar.dto.ChatMessageDTO;
import vn.iotstar.dto.SupportRoomDTO;
import vn.iotstar.entity.ChatMessage;
import vn.iotstar.security.CustomUserDetails;
import vn.iotstar.service.MediaStorageService;
import vn.iotstar.service.SupportChatService;

import java.util.concurrent.TimeUnit;

@RestController
@RequiredArgsConstructor
public class MediaController {

    private final MediaStorageService mediaStorageService;
    private final SupportChatService supportChatService;
    private final SimpMessagingTemplate messagingTemplate;

    @PostMapping("/api/admin/media/products")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<MediaStorageService.StoredMedia>> uploadProductImage(
            @RequestParam("file") MultipartFile file) {
        MediaStorageService.StoredMedia stored = mediaStorageService.storeProductImage(file);
        return ResponseEntity.ok(ApiResponse.ok("Tải ảnh sản phẩm thành công.", stored));
    }

    @GetMapping("/api/media/products/{fileName:.+}")
    public ResponseEntity<Resource> serveProductImage(@PathVariable String fileName) {
        Resource resource = mediaStorageService.loadProductImage(fileName);
        String contentType = mediaStorageService.detectContentType(resource);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType))
                .cacheControl(CacheControl.maxAge(1, TimeUnit.DAYS))
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + resource.getFilename() + "\"")
                .body(resource);
    }

    @PostMapping("/api/support/rooms/{roomCode}/attachments")
    public ResponseEntity<ApiResponse<ChatMessageDTO>> uploadSupportImage(
            @PathVariable String roomCode,
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "caption", required = false, defaultValue = "") String caption,
            Authentication authentication) {
        boolean isAdmin = isAdmin(authentication);
        if (!supportChatService.canAccessRoom(roomCode, authentication.getName(), isAdmin)) {
            throw new AccessDeniedException("Bạn không có quyền gửi ảnh vào phòng hỗ trợ này.");
        }

        MediaStorageService.StoredMedia stored = mediaStorageService.storeSupportImage(roomCode, file);
        String senderName = (authentication.getPrincipal() instanceof CustomUserDetails details)
                ? details.getFullName()
                : authentication.getName();
        ChatMessage.SenderRole role = isAdmin ? ChatMessage.SenderRole.SUPPORT : ChatMessage.SenderRole.CUSTOMER;

        ChatMessageDTO saved = supportChatService.recordImageMessage(
                roomCode,
                authentication.getName(),
                senderName,
                role,
                caption,
                stored.publicUrl(),
                stored.originalName(),
                stored.mimeType()
        );

        messagingTemplate.convertAndSend("/topic/rooms." + roomCode, saved);
        messagingTemplate.convertAndSend("/topic/rooms", supportChatService.getAllRooms());
        notifyParties(roomCode, isAdmin);

        return ResponseEntity.ok(ApiResponse.ok("Đã gửi hình ảnh trong phiên hỗ trợ.", saved));
    }

    @GetMapping("/api/media/support/{roomCode}/{fileName:.+}")
    public ResponseEntity<Resource> serveSupportImage(
            @PathVariable String roomCode,
            @PathVariable String fileName,
            Authentication authentication) {
        if (authentication == null || !supportChatService.canAccessRoom(roomCode, authentication.getName(), isAdmin(authentication))) {
            throw new AccessDeniedException("Bạn không có quyền xem hình ảnh của phòng hỗ trợ này.");
        }
        Resource resource = mediaStorageService.loadSupportImage(roomCode, fileName);
        String contentType = mediaStorageService.detectContentType(resource);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType))
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + resource.getFilename() + "\"")
                .body(resource);
    }

    private void notifyParties(String roomCode, boolean senderIsAdmin) {
        try {
            SupportRoomDTO room = supportChatService.getRoom(roomCode);
            if (senderIsAdmin && room.getCustomerUsername() != null) {
                messagingTemplate.convertAndSend("/topic/notify." + room.getCustomerUsername(),
                        supportChatService.getUnreadSummary(room.getCustomerUsername(), false, null));
            } else if (!senderIsAdmin) {
                messagingTemplate.convertAndSend("/topic/notify.admins",
                        supportChatService.getUnreadSummary("admin", true, null));
            }
        } catch (Exception ignored) {
            // ignore notification errors
        }
    }

    private boolean isAdmin(Authentication auth) {
        return auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch("ROLE_ADMIN"::equals);
    }
}
