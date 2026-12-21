package vn.iotstar.ltws11.model;

public class SupportRoom {

    public enum RoomStatus {
        WAITING,
        ACTIVE,
        CLOSED
    }

    private String roomId;
    private String customerName;
    private String topic;
    private RoomStatus status;
    private String assignedAgent;
    private String lastMessage;
    private String createdAt;
    private String updatedAt;
    private int unreadCount;

    public SupportRoom() {
    }

    public SupportRoom(String roomId, String customerName, String topic, RoomStatus status,
                       String assignedAgent, String lastMessage, String createdAt,
                       String updatedAt, int unreadCount) {
        this.roomId = roomId;
        this.customerName = customerName;
        this.topic = topic;
        this.status = status;
        this.assignedAgent = assignedAgent;
        this.lastMessage = lastMessage;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.unreadCount = unreadCount;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private String roomId;
        private String customerName;
        private String topic;
        private RoomStatus status;
        private String assignedAgent;
        private String lastMessage;
        private String createdAt;
        private String updatedAt;
        private int unreadCount;

        public Builder roomId(String roomId) { this.roomId = roomId; return this; }
        public Builder customerName(String customerName) { this.customerName = customerName; return this; }
        public Builder topic(String topic) { this.topic = topic; return this; }
        public Builder status(RoomStatus status) { this.status = status; return this; }
        public Builder assignedAgent(String assignedAgent) { this.assignedAgent = assignedAgent; return this; }
        public Builder lastMessage(String lastMessage) { this.lastMessage = lastMessage; return this; }
        public Builder createdAt(String createdAt) { this.createdAt = createdAt; return this; }
        public Builder updatedAt(String updatedAt) { this.updatedAt = updatedAt; return this; }
        public Builder unreadCount(int unreadCount) { this.unreadCount = unreadCount; return this; }

        public SupportRoom build() {
            return new SupportRoom(roomId, customerName, topic, status, assignedAgent, lastMessage, createdAt, updatedAt, unreadCount);
        }
    }

    public String getRoomId() { return roomId; }
    public void setRoomId(String roomId) { this.roomId = roomId; }

    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }

    public String getTopic() { return topic; }
    public void setTopic(String topic) { this.topic = topic; }

    public RoomStatus getStatus() { return status; }
    public void setStatus(RoomStatus status) { this.status = status; }

    public String getAssignedAgent() { return assignedAgent; }
    public void setAssignedAgent(String assignedAgent) { this.assignedAgent = assignedAgent; }

    public String getLastMessage() { return lastMessage; }
    public void setLastMessage(String lastMessage) { this.lastMessage = lastMessage; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }

    public String getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(String updatedAt) { this.updatedAt = updatedAt; }

    public int getUnreadCount() { return unreadCount; }
    public void setUnreadCount(int unreadCount) { this.unreadCount = unreadCount; }
}
