package vn.iotstar.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.iotstar.dto.ChatMessageDTO;
import vn.iotstar.dto.SupportRoomDTO;
import vn.iotstar.dto.UnreadNotificationDTO;
import vn.iotstar.entity.ChatMessage;
import vn.iotstar.entity.Product;
import vn.iotstar.entity.SupportRoom;
import vn.iotstar.entity.User;
import vn.iotstar.repository.CartItemRepository;
import vn.iotstar.repository.ChatMessageRepository;
import vn.iotstar.repository.ProductRepository;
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
    private final ProductRepository productRepository;
    private final CartItemRepository cartItemRepository;

    @Override
    @Transactional
    public SupportRoomDTO createOrGetRoom(String roomCode, String customerUsername, String customerName, String topic) {
        return createOrGetRoom(roomCode, customerUsername, customerName, topic, null);
    }

    @Override
    @Transactional
    public SupportRoomDTO createOrGetRoom(String roomCode, String customerUsername, String customerName, String topic, Long productId) {
        String normalizedCode = (roomCode == null || roomCode.isBlank())
                ? "ROOM-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase()
                : roomCode.trim();

        SupportRoom room = roomRepository.findByRoomCode(normalizedCode).orElseGet(() -> {
            User customer = (customerUsername != null && !customerUsername.isBlank())
                    ? userRepository.findByUsername(customerUsername.trim()).orElse(null)
                    : null;
            Product product = productId != null
                    ? productRepository.findById(productId).orElse(null)
                    : null;
            String displayName = (customerName != null && !customerName.isBlank())
                    ? customerName.trim()
                    : (customer != null ? customer.getFullName() : "Khách hàng");
            String displayTopic = (topic != null && !topic.isBlank())
                    ? topic.trim()
                    : (product != null ? "Tư vấn sản phẩm: " + product.getName() : "Hỗ trợ chung");

            SupportRoom created = SupportRoom.builder()
                    .roomCode(normalizedCode)
                    .customer(customer)
                    .customerName(displayName)
                    .topic(displayTopic)
                    .product(product)
                    .status(SupportRoom.RoomStatus.WAITING)
                    .lastMessage("Phiên hỗ trợ mới được tạo")
                    .unreadCount(1)
                    .customerUnreadCount(0)
                    .build();
            return roomRepository.save(created);
        });

        return toRoomDTO(room);
    }

    @Override
    @Transactional(readOnly = true)
    public SupportRoomDTO getRoom(String roomCode) {
        SupportRoom room = roomRepository.findByRoomCode(roomCode)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy phòng hỗ trợ: " + roomCode));
        return toRoomDTO(room);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean canAccessRoom(String roomCode, String username, boolean isAdmin) {
        if (isAdmin) return true;
        if (username == null || username.isBlank()) return false;
        return roomRepository.findByRoomCode(roomCode)
                .map(r -> r.getCustomer() == null || username.equalsIgnoreCase(r.getCustomer().getUsername()))
                .orElse(false);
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
                .attachmentUrl(incoming.getAttachmentUrl())
                .attachmentName(incoming.getAttachmentName())
                .attachmentMimeType(incoming.getAttachmentMimeType())
                .type(type)
                .build();

        ChatMessage saved = messageRepository.save(entity);

        if (type == ChatMessage.MessageType.CHAT || type == ChatMessage.MessageType.IMAGE) {
            String preview = type == ChatMessage.MessageType.IMAGE
                    ? (saved.getContent().isBlank() ? "[Hình ảnh đính kèm]" : "[Ảnh] " + saved.getContent())
                    : saved.getContent();
            room.setLastMessage(preview.length() > 480 ? preview.substring(0, 480) : preview);
            if (role == ChatMessage.SenderRole.SUPPORT) {
                if (room.getStatus() == SupportRoom.RoomStatus.WAITING || room.getStatus() == SupportRoom.RoomStatus.CLOSED) {
                    room.setStatus(SupportRoom.RoomStatus.ACTIVE);
                }
                room.setAssignedAgentName(senderName);
                if (incoming.getSenderUsername() != null) {
                    userRepository.findByUsername(incoming.getSenderUsername())
                            .ifPresent(room::setAssignedAgent);
                }
                room.setUnreadCount(0);
                room.setCustomerUnreadCount(room.safeCustomerUnread() + 1);
            } else if (role == ChatMessage.SenderRole.CUSTOMER) {
                if (room.getStatus() == SupportRoom.RoomStatus.CLOSED
                        || room.getStatus() == SupportRoom.RoomStatus.RESOLVED
                        || room.getStatus() == SupportRoom.RoomStatus.WAITING_CUSTOMER) {
                    room.setStatus(SupportRoom.RoomStatus.ACTIVE);
                }
                room.setUnreadCount(room.getUnreadCount() + 1);
                room.setCustomerUnreadCount(0);
            }
        } else if (type == ChatMessage.MessageType.JOIN && role == ChatMessage.SenderRole.SUPPORT) {
            if (room.getStatus() == SupportRoom.RoomStatus.WAITING) {
                room.setStatus(SupportRoom.RoomStatus.ACTIVE);
            }
            room.setAssignedAgentName(senderName);
            if (incoming.getSenderUsername() != null) {
                userRepository.findByUsername(incoming.getSenderUsername())
                        .ifPresent(room::setAssignedAgent);
            }
            room.setUnreadCount(0);
        } else if (type == ChatMessage.MessageType.CLOSE) {
            room.setStatus(SupportRoom.RoomStatus.CLOSED);
            room.setLastMessage(saved.getContent());
        } else if (type == ChatMessage.MessageType.STATUS) {
            room.setLastMessage(saved.getContent());
        }

        room.setUpdatedAt(LocalDateTime.now());
        roomRepository.save(room);

        return toMessageDTO(saved);
    }

    @Override
    @Transactional
    public ChatMessageDTO recordImageMessage(String roomCode, String senderUsername, String senderName,
                                             ChatMessage.SenderRole senderRole, String caption,
                                             String attachmentUrl, String attachmentName, String attachmentMimeType) {
        ChatMessageDTO dto = ChatMessageDTO.builder()
                .roomCode(roomCode)
                .senderUsername(senderUsername)
                .senderName(senderName)
                .senderRole(senderRole)
                .content(caption != null ? caption.trim() : "")
                .attachmentUrl(attachmentUrl)
                .attachmentName(attachmentName)
                .attachmentMimeType(attachmentMimeType)
                .type(ChatMessage.MessageType.IMAGE)
                .build();
        return recordMessage(roomCode, dto);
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
    public List<SupportRoomDTO> getRoomsByStatus(SupportRoom.RoomStatus status) {
        if (status == null) {
            return getAllRooms();
        }
        return roomRepository.findByStatusOrderByUpdatedAtDesc(status)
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
        markRoomRead(roomCode, true);
    }

    @Override
    @Transactional
    public void markRoomRead(String roomCode, boolean isAdmin) {
        roomRepository.findByRoomCode(roomCode).ifPresent(room -> {
            if (isAdmin) {
                room.setUnreadCount(0);
            } else {
                room.setCustomerUnreadCount(0);
            }
            roomRepository.save(room);
        });
    }

    @Override
    @Transactional
    public ChatMessageDTO updateRoomStatus(String roomCode, SupportRoom.RoomStatus newStatus, String actorUsername, String actorName) {
        SupportRoom room = roomRepository.findByRoomCode(roomCode)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy phòng hỗ trợ: " + roomCode));
        room.setStatus(newStatus);
        if (actorUsername != null) {
            userRepository.findByUsername(actorUsername).ifPresent(room::setAssignedAgent);
        }
        String actor = (actorName != null && !actorName.isBlank()) ? actorName.trim() : actorUsername;
        if (actor != null && !actor.isBlank()) {
            room.setAssignedAgentName(actor);
        }
        roomRepository.save(room);

        ChatMessageDTO statusMsg = ChatMessageDTO.builder()
                .roomCode(roomCode)
                .senderUsername(actorUsername)
                .senderName(actor != null ? actor : "Hệ thống")
                .senderRole(ChatMessage.SenderRole.SYSTEM)
                .content("Trạng thái yêu cầu đã chuyển sang [" + translateStatus(newStatus) + "] bởi " + (actor != null ? actor : "Hệ thống") + ".")
                .type(newStatus == SupportRoom.RoomStatus.CLOSED ? ChatMessage.MessageType.CLOSE : ChatMessage.MessageType.STATUS)
                .build();
        return recordMessage(roomCode, statusMsg);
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

    @Override
    @Transactional(readOnly = true)
    public UnreadNotificationDTO getUnreadSummary(String username, boolean isAdmin, Long userId) {
        long unread = isAdmin
                ? roomRepository.sumAgentUnreadCount()
                : roomRepository.sumCustomerUnreadCount(username);
        long waiting = isAdmin ? roomRepository.countByStatus(SupportRoom.RoomStatus.WAITING) : 0;
        int cartQty = userId != null ? cartItemRepository.sumQuantityByUserId(userId) : 0;
        return UnreadNotificationDTO.builder()
                .unreadSupportMessages(unread)
                .waitingRooms(waiting)
                .cartQuantity(cartQty)
                .build();
    }

    private String translateStatus(SupportRoom.RoomStatus status) {
        return switch (status) {
            case WAITING -> "Chờ tiếp nhận";
            case ACTIVE -> "Đang xử lý";
            case WAITING_CUSTOMER -> "Chờ phản hồi khách";
            case RESOLVED -> "Đã giải quyết";
            case CLOSED -> "Đã đóng";
        };
    }

    private SupportRoomDTO toRoomDTO(SupportRoom room) {
        Product p = room.getProduct();
        return SupportRoomDTO.builder()
                .id(room.getId())
                .roomCode(room.getRoomCode())
                .customerUsername(room.getCustomer() != null ? room.getCustomer().getUsername() : null)
                .customerName(room.getCustomerName())
                .topic(room.getTopic())
                .productId(p != null ? p.getId() : null)
                .productName(p != null ? p.getName() : null)
                .productImageUrl(p != null ? p.getImageUrl() : null)
                .status(room.getStatus())
                .assignedAgentName(room.getAssignedAgentName())
                .lastMessage(room.getLastMessage())
                .unreadCount(room.getUnreadCount())
                .customerUnreadCount(room.safeCustomerUnread())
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
                .attachmentUrl(msg.getAttachmentUrl())
                .attachmentName(msg.getAttachmentName())
                .attachmentMimeType(msg.getAttachmentMimeType())
                .topic(msg.getRoom().getTopic())
                .type(msg.getType())
                .timestamp(msg.getCreatedAt() != null ? msg.getCreatedAt().toString() : LocalDateTime.now().toString())
                .build();
    }
}
