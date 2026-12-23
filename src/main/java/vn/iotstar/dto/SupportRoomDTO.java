package vn.iotstar.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import vn.iotstar.entity.SupportRoom;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SupportRoomDTO {
    private Long id;
    private String roomCode;
    private String customerUsername;
    private String customerName;
    private String topic;
    private Long productId;
    private String productName;
    private String productImageUrl;
    private SupportRoom.RoomStatus status;
    private String assignedAgentName;
    private String lastMessage;
    private int unreadCount;
    private int customerUnreadCount;
    private String createdAt;
    private String updatedAt;
}
