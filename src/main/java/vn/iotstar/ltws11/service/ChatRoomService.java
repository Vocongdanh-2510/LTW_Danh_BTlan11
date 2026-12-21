package vn.iotstar.ltws11.service;

import org.springframework.stereotype.Service;
import vn.iotstar.ltws11.model.ChatMessage;
import vn.iotstar.ltws11.model.SupportRoom;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

@Service
public class ChatRoomService {

    private final Map<String, SupportRoom> rooms = new ConcurrentHashMap<>();
    private final Map<String, List<ChatMessage>> roomMessages = new ConcurrentHashMap<>();

    public SupportRoom createOrGetRoom(String roomId, String customerName, String topic) {
        String normalizedId = (roomId == null || roomId.isBlank())
                ? "ROOM-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase()
                : roomId.trim();

        return rooms.computeIfAbsent(normalizedId, id -> {
            String now = Instant.now().toString();
            roomMessages.putIfAbsent(id, new CopyOnWriteArrayList<>());
            return SupportRoom.builder()
                    .roomId(id)
                    .customerName(customerName != null && !customerName.isBlank() ? customerName.trim() : "Khách hàng")
                    .topic(topic != null && !topic.isBlank() ? topic.trim() : "Hỗ trợ chung")
                    .status(SupportRoom.RoomStatus.WAITING)
                    .lastMessage("Phiên hỗ trợ mới được tạo")
                    .createdAt(now)
                    .updatedAt(now)
                    .unreadCount(0)
                    .build();
        });
    }

    public ChatMessage recordMessage(String roomId, ChatMessage incoming) {
        SupportRoom room = createOrGetRoom(roomId, incoming.getSender(), incoming.getTopic());
        String now = Instant.now().toString();

        ChatMessage message = ChatMessage.builder()
                .id(incoming.getId() != null ? incoming.getId() : UUID.randomUUID().toString())
                .roomId(room.getRoomId())
                .sender(incoming.getSender())
                .senderRole(incoming.getSenderRole() != null ? incoming.getSenderRole() : ChatMessage.SenderRole.CUSTOMER)
                .content(incoming.getContent())
                .topic(room.getTopic())
                .type(incoming.getType() != null ? incoming.getType() : ChatMessage.MessageType.CHAT)
                .timestamp(now)
                .build();

        roomMessages.computeIfAbsent(room.getRoomId(), k -> new CopyOnWriteArrayList<>()).add(message);

        synchronized (room) {
            room.setUpdatedAt(now);
            if (message.getType() == ChatMessage.MessageType.CHAT) {
                room.setLastMessage(message.getContent());
                if (message.getSenderRole() == ChatMessage.SenderRole.SUPPORT) {
                    room.setStatus(SupportRoom.RoomStatus.ACTIVE);
                    room.setAssignedAgent(message.getSender());
                    room.setUnreadCount(0);
                } else if (message.getSenderRole() == ChatMessage.SenderRole.CUSTOMER) {
                    if (room.getStatus() == SupportRoom.RoomStatus.CLOSED) {
                        room.setStatus(SupportRoom.RoomStatus.WAITING);
                    }
                    room.setUnreadCount(room.getUnreadCount() + 1);
                }
            } else if (message.getType() == ChatMessage.MessageType.JOIN && message.getSenderRole() == ChatMessage.SenderRole.SUPPORT) {
                room.setStatus(SupportRoom.RoomStatus.ACTIVE);
                room.setAssignedAgent(message.getSender());
                room.setUnreadCount(0);
            } else if (message.getType() == ChatMessage.MessageType.CLOSE) {
                room.setStatus(SupportRoom.RoomStatus.CLOSED);
                room.setLastMessage(message.getContent());
            }
        }

        return message;
    }

    public List<ChatMessage> getMessages(String roomId) {
        List<ChatMessage> list = roomMessages.get(roomId);
        if (list == null) {
            return Collections.emptyList();
        }
        return new ArrayList<>(list);
    }

    public List<SupportRoom> getAllRooms() {
        List<SupportRoom> result = new ArrayList<>(rooms.values());
        result.sort(Comparator.comparing(SupportRoom::getUpdatedAt).reversed());
        return result;
    }

    public SupportRoom getRoom(String roomId) {
        return rooms.get(roomId);
    }

    public void markRoomRead(String roomId) {
        SupportRoom room = rooms.get(roomId);
        if (room != null) {
            synchronized (room) {
                room.setUnreadCount(0);
            }
        }
    }

    public ChatMessage closeRoom(String roomId, String closedBy) {
        String actor = (closedBy != null && !closedBy.isBlank()) ? closedBy.trim() : "Nhân viên hỗ trợ";
        ChatMessage closeMsg = ChatMessage.builder()
                .roomId(roomId)
                .sender(actor)
                .senderRole(ChatMessage.SenderRole.SYSTEM)
                .content("Phiên hỗ trợ đã được đóng bởi " + actor + ".")
                .type(ChatMessage.MessageType.CLOSE)
                .build();
        return recordMessage(roomId, closeMsg);
    }
}
