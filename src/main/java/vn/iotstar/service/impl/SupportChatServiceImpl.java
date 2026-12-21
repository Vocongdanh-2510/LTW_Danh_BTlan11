package vn.iotstar.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.iotstar.dto.ChatMessageDTO;
import vn.iotstar.dto.SupportRoomDTO;
import vn.iotstar.entity.ChatMessage;
import vn.iotstar.entity.SupportRoom;
import vn.iotstar.entity.User;
import vn.iotstar.repository.ChatMessageRepository;
import vn.iotstar.repository.SupportRoomRepository;
import vn.iotstar.repository.UserRepository;
import vn.iotstar.service.SupportChatService;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SupportChatServiceImpl implements SupportChatService {

    private final SupportRoomRepository roomRepository;
    private final ChatMessageRepository messageRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional
    public SupportRoomDTO createOrGetRoom(String roomCode, String customerUsername, String customerName, String topic) {
        String normalizedCode = (roomCode == null || roomCode.isBlank())
                ? "ROOM-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase()
                : roomCode.trim();

        SupportRoom room = roomRepository.findByRoomCode(normalizedCode).orElseGet(() -> {
            User customer = (customerUsername != null && !customerUsername.isBlank())
                    ? userRepository.findByUsername(customerUsername.trim()).orElse(null)
                    : null;
            String displayName = (customerName != null && !customerName.isBlank())
                    ? customerName.trim()
                    : (customer != null ? customer.getFullName() : "Khách hàng");
            String displayTopic = (topic != null && !topic.isBlank()) ? topic.trim() : "Hỗ trợ chung";

            SupportRoom created = SupportRoom.builder()
                    .roomCode(normalizedCode)
                    .customer(customer)
                    .customerName(displayName)
                    .topic(displayTopic)
                    .status(SupportRoom.RoomStatus.WAITING)
                    .lastMessage("Phiên hỗ trợ mới được tạo")
                    .unreadCount(0)
                    .build();
            return roomRepository.save(created);
        });

        return toRoomDTO(room);
    }

    @Override
    @Transactional
    public ChatMessageDTO recordMessage(String roomCode, ChatMessageDTO incoming) {
        SupportRoom room = roomRepository.findByRoomCode(roomCode).orElseGet(() -> {
            createOrGetRoom(roomCode, incoming.getSenderUsername(), incoming.getSenderName(), incoming.getTopic());
            return roomRepository.findByRoomCode(roomCode).orElseThrow();
        });

        ChatMessage.SenderRole role = incoming.getSenderRole() != null
                ? incoming.getSenderRole()
                : ChatMessage.SenderRole.CUSTOMER;
        ChatMessage.MessageType type = incoming.getType() != null
                ? incoming.getType()
                : ChatMessage.MessageType.CHAT;
        String senderName = (incoming.getSenderName() != null && !incoming.getSenderName().isBlank())
                ? incoming.getSenderName().trim()
                : (incoming.getSenderUsername() != null ? incoming.getSenderUsername() : "Người dùng");

        ChatMessage entity = ChatMessage.builder()
                .room(room)
                .senderUsername(incoming.getSenderUsername())
                .senderName(senderName)
                .senderRole(role)
                .content(incoming.getContent() != null ? incoming.getContent() : "")
                .type(type)
                .build();

        ChatMessage saved = messageRepository.save(entity);

        if (type == ChatMessage.MessageType.CHAT) {
            room.setLastMessage(saved.getContent());
            if (role == ChatMessage.SenderRole.SUPPORT) {
                room.setStatus(SupportRoom.RoomStatus.ACTIVE);
                room.setAssignedAgentName(senderName);
                if (incoming.getSenderUsername() != null) {
                    userRepository.findByUsername(incoming.getSenderUsername())
                            .ifPresent(room::setAssignedAgent);
                }
                room.setUnreadCount(0);
            } else if (role == ChatMessage.SenderRole.CUSTOMER) {
                if (room.getStatus() == SupportRoom.RoomStatus.CLOSED) {
                    room.setStatus(SupportRoom.RoomStatus.WAITING);
                }
                room.setUnreadCount(room.getUnreadCount() + 1);
            }
        } else if (type == ChatMessage.MessageType.JOIN && role == ChatMessage.SenderRole.SUPPORT) {
            room.setStatus(SupportRoom.RoomStatus.ACTIVE);
            room.setAssignedAgentName(senderName);
            if (incoming.getSenderUsername() != null) {
                userRepository.findByUsername(incoming.getSenderUsername())
                        .ifPresent(room::setAssignedAgent);
            }
            room.setUnreadCount(0);
        } else if (type == ChatMessage.MessageType.CLOSE) {
            room.setStatus(SupportRoom.RoomStatus.CLOSED);
            room.setLastMessage(saved.getContent());
        }

        room.setUpdatedAt(LocalDateTime.now());
        roomRepository.save(room);

        return toMessageDTO(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ChatMessageDTO> getMessages(String roomCode) {
        return messageRepository.findByRoomRoomCodeOrderByCreatedAtAscIdAsc(roomCode)
                .stream()
                .map(this::toMessageDTO)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<SupportRoomDTO> getAllRooms() {
        return roomRepository.findAllByOrderByUpdatedAtDesc()
                .stream()
                .map(this::toRoomDTO)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<SupportRoomDTO> getRoomsForCustomer(String username) {
        return roomRepository.findByCustomerUsernameOrderByUpdatedAtDesc(username)
                .stream()
                .map(this::toRoomDTO)
                .toList();
    }

    @Override
    @Transactional
    public void markRoomRead(String roomCode) {
        roomRepository.findByRoomCode(roomCode).ifPresent(room -> {
            room.setUnreadCount(0);
            roomRepository.save(room);
        });
    }

    @Override
    @Transactional
    public ChatMessageDTO closeRoom(String roomCode, String closedByUsername, String closedByName) {
        String actor = (closedByName != null && !closedByName.isBlank())
                ? closedByName.trim()
                : (closedByUsername != null && !closedByUsername.isBlank() ? closedByUsername : "Nhân viên CSKH");

        ChatMessageDTO closeMsg = ChatMessageDTO.builder()
                .roomCode(roomCode)
                .senderUsername(closedByUsername)
                .senderName(actor)
                .senderRole(ChatMessage.SenderRole.SYSTEM)
                .content("Phiên hỗ trợ đã được đóng bởi " + actor + ".")
                .type(ChatMessage.MessageType.CLOSE)
                .build();
        return recordMessage(roomCode, closeMsg);
    }

    private SupportRoomDTO toRoomDTO(SupportRoom room) {
        return SupportRoomDTO.builder()
                .id(room.getId())
                .roomCode(room.getRoomCode())
                .customerUsername(room.getCustomer() != null ? room.getCustomer().getUsername() : null)
                .customerName(room.getCustomerName())
                .topic(room.getTopic())
                .status(room.getStatus())
                .assignedAgentName(room.getAssignedAgentName())
                .lastMessage(room.getLastMessage())
                .unreadCount(room.getUnreadCount())
                .createdAt(room.getCreatedAt() != null ? room.getCreatedAt().toString() : null)
                .updatedAt(room.getUpdatedAt() != null ? room.getUpdatedAt().toString() : null)
                .build();
    }

    private ChatMessageDTO toMessageDTO(ChatMessage msg) {
        return ChatMessageDTO.builder()
                .id(msg.getId())
                .roomCode(msg.getRoom().getRoomCode())
                .senderUsername(msg.getSenderUsername())
                .senderName(msg.getSenderName())
                .senderRole(msg.getSenderRole())
                .content(msg.getContent())
                .topic(msg.getRoom().getTopic())
                .type(msg.getType())
                .timestamp(msg.getCreatedAt() != null ? msg.getCreatedAt().toString() : LocalDateTime.now().toString())
                .build();
    }
}
