package vn.iotstar.ltws11.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.iotstar.ltws11.model.ChatMessage;
import vn.iotstar.ltws11.model.SupportRoom;
import vn.iotstar.ltws11.service.ChatRoomService;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/rooms")
public class SupportRoomController {

    private final ChatRoomService chatRoomService;
    private final SimpMessagingTemplate messagingTemplate;

    public SupportRoomController(ChatRoomService chatRoomService, SimpMessagingTemplate messagingTemplate) {
        this.chatRoomService = chatRoomService;
        this.messagingTemplate = messagingTemplate;
    }

    @GetMapping
    public List<SupportRoom> listRooms() {
        return chatRoomService.getAllRooms();
    }

    @PostMapping
    public SupportRoom createRoom(@RequestBody Map<String, String> payload) {
        SupportRoom room = chatRoomService.createOrGetRoom(
                payload.get("roomId"),
                payload.get("customerName"),
                payload.get("topic")
        );
        messagingTemplate.convertAndSend("/topic/rooms", chatRoomService.getAllRooms());
        return room;
    }

    @GetMapping("/{roomId}/messages")
    public List<ChatMessage> getMessages(@PathVariable String roomId) {
        return chatRoomService.getMessages(roomId);
    }

    @PostMapping("/{roomId}/read")
    public ResponseEntity<Void> markRead(@PathVariable String roomId) {
        chatRoomService.markRoomRead(roomId);
        messagingTemplate.convertAndSend("/topic/rooms", chatRoomService.getAllRooms());
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{roomId}/close")
    public ChatMessage closeRoom(
            @PathVariable String roomId,
            @RequestParam(defaultValue = "Nhân viên hỗ trợ") String closedBy) {
        ChatMessage closed = chatRoomService.closeRoom(roomId, closedBy);
        messagingTemplate.convertAndSend("/topic/rooms." + roomId, closed);
        messagingTemplate.convertAndSend("/topic/rooms", chatRoomService.getAllRooms());
        return closed;
    }
}
