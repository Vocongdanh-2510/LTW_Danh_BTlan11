package vn.iotstar.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import vn.iotstar.entity.ChatMessage;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatMessageDTO {
    private Long id;
    private String roomCode;
    private String senderUsername;
    private String senderName;
    private ChatMessage.SenderRole senderRole;
    private String content;
    private String attachmentUrl;
    private String attachmentName;
    private String attachmentMimeType;
    private String topic;
    private ChatMessage.MessageType type;
    private String timestamp;
}
