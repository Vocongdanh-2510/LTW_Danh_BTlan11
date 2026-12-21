package vn.iotstar.service;

import vn.iotstar.dto.ChatMessageDTO;
import vn.iotstar.dto.SupportRoomDTO;

import java.util.List;

public interface SupportChatService {
    SupportRoomDTO createOrGetRoom(String roomCode, String customerUsername, String customerName, String topic);
    ChatMessageDTO recordMessage(String roomCode, ChatMessageDTO incoming);
    List<ChatMessageDTO> getMessages(String roomCode);
    List<SupportRoomDTO> getAllRooms();
    List<SupportRoomDTO> getRoomsForCustomer(String username);
    void markRoomRead(String roomCode);
    ChatMessageDTO closeRoom(String roomCode, String closedByUsername, String closedByName);
}
