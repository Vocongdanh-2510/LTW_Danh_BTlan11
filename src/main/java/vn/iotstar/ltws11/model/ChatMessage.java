package vn.iotstar.ltws11.model;

public class ChatMessage {

    public enum MessageType {
        CHAT,
        JOIN,
        LEAVE,
        TYPING,
        CLOSE
    }

    public enum SenderRole {
        CUSTOMER,
        SUPPORT,
        SYSTEM
    }

    private String id;
    private String roomId;
    private String sender;
    private SenderRole senderRole;
    private String content;
    private String topic;
    private MessageType type;
    private String timestamp;

    public ChatMessage() {
    }

    public ChatMessage(String id, String roomId, String sender, SenderRole senderRole,
                       String content, String topic, MessageType type, String timestamp) {
        this.id = id;
        this.roomId = roomId;
        this.sender = sender;
        this.senderRole = senderRole;
        this.content = content;
        this.topic = topic;
        this.type = type;
        this.timestamp = timestamp;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private String id;
        private String roomId;
        private String sender;
        private SenderRole senderRole;
        private String content;
        private String topic;
        private MessageType type;
        private String timestamp;

        public Builder id(String id) { this.id = id; return this; }
        public Builder roomId(String roomId) { this.roomId = roomId; return this; }
        public Builder sender(String sender) { this.sender = sender; return this; }
        public Builder senderRole(SenderRole senderRole) { this.senderRole = senderRole; return this; }
        public Builder content(String content) { this.content = content; return this; }
        public Builder topic(String topic) { this.topic = topic; return this; }
        public Builder type(MessageType type) { this.type = type; return this; }
        public Builder timestamp(String timestamp) { this.timestamp = timestamp; return this; }

        public ChatMessage build() {
            return new ChatMessage(id, roomId, sender, senderRole, content, topic, type, timestamp);
        }
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getRoomId() { return roomId; }
    public void setRoomId(String roomId) { this.roomId = roomId; }

    public String getSender() { return sender; }
    public void setSender(String sender) { this.sender = sender; }

    public SenderRole getSenderRole() { return senderRole; }
    public void setSenderRole(SenderRole senderRole) { this.senderRole = senderRole; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public String getTopic() { return topic; }
    public void setTopic(String topic) { this.topic = topic; }

    public MessageType getType() { return type; }
    public void setType(MessageType type) { this.type = type; }

    public String getTimestamp() { return timestamp; }
    public void setTimestamp(String timestamp) { this.timestamp = timestamp; }
}
