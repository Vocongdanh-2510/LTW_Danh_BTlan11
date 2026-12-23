package vn.iotstar.service;

import vn.iotstar.dto.ChatMessageDTO;
import vn.iotstar.dto.SupportRoomDTO;
import vn.iotstar.dto.UnreadNotificationDTO;
import vn.iotstar.entity.ChatMessage;
import vn.iotstar.entity.SupportRoom;

import java.util.List;

public interface SupportChatService {
    SupportRoomDTO createOrGetRoom(String roomCode, String customerUsername, String customerName, String topic);
    SupportRoomDTO createOrGetRoom(String roomCode, String customerUsername, String customerName, String topic, Long productId);
    SupportRoomDTO getRoom(String roomCode);
    boolean canAccessRoom(String roomCode, String username, boolean isAdmin);
    ChatMessageDTO recordMessage(String roomCode, ChatMessageDTO incoming);
    ChatMessageDTO recordImageMessage(String roomCode, String senderUsername, String senderName,
                                      ChatMessage.SenderRole senderRole, String caption,
                                      String attachmentUrl, String attachmentName, String attachmentMimeType);
    List<ChatMessageDTO> getMessages(String roomCode);
    List<SupportRoomDTO> getAllRooms();
    List<SupportRoomDTO> getRoomsByStatus(SupportRoom.RoomStatus status);
    List<SupportRoomDTO> getRoomsForCustomer(String username);
    void markRoomRead(String roomCode);
    void markRoomRead(String roomCode, boolean isAdmin);
    ChatMessageDTO updateRoomStatus(String roomCode, SupportRoom.RoomStatus newStatus, String actorUsername, String actorName);
    ChatMessageDTO closeRoom(String roomCode, String closedByUsername, String closedByName);
    UnreadNotificationDTO getUnreadSummary(String username, boolean isAdmin, Long userId);
}
