package vn.iotstar;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import vn.iotstar.dto.ChatMessageDTO;
import vn.iotstar.dto.ProductDTO;
import vn.iotstar.dto.SupportRoomDTO;
import vn.iotstar.entity.ChatMessage;
import vn.iotstar.entity.SupportRoom;
import vn.iotstar.service.ProductService;
import vn.iotstar.service.SupportChatService;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = "app.open-browser=false")
@ActiveProfiles("test")
@Transactional
class SupportWorkflowServiceTests {

    @Autowired
    private SupportChatService supportChatService;

    @Autowired
    private ProductService productService;

    @Test
    void tracksProductLinkStatusTransitionsUnreadCountsAndAccessControl() {
        ProductDTO product = productService.findAll().get(0);
        String code = "ROOM-FLOW-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();

        SupportRoomDTO room = supportChatService.createOrGetRoom(
                code, "user01", "Võ Công Danh", "Hỏi về bảo hành sản phẩm", product.getId());
        assertThat(room.getProductId()).isEqualTo(product.getId());
        assertThat(room.getStatus()).isEqualTo(SupportRoom.RoomStatus.WAITING);

        assertThat(supportChatService.canAccessRoom(code, "user01", false)).isTrue();
        assertThat(supportChatService.canAccessRoom(code, "admin", true)).isTrue();
        assertThat(supportChatService.canAccessRoom(code, "stranger", false)).isFalse();

        supportChatService.recordMessage(code, ChatMessageDTO.builder()
                .roomCode(code)
                .senderUsername("admin")
                .senderName("Quản trị viên DanhTech")
                .senderRole(ChatMessage.SenderRole.SUPPORT)
                .content("Chào bạn, sản phẩm bảo hành 24 tháng chính hãng.")
                .type(ChatMessage.MessageType.CHAT)
                .build());

        SupportRoomDTO afterReply = supportChatService.getRoom(code);
        assertThat(afterReply.getStatus()).isEqualTo(SupportRoom.RoomStatus.ACTIVE);
        assertThat(afterReply.getUnreadCount()).isEqualTo(0);
        assertThat(afterReply.getCustomerUnreadCount()).isEqualTo(1);

        supportChatService.markRoomRead(code, false);
        assertThat(supportChatService.getRoom(code).getCustomerUnreadCount()).isEqualTo(0);

        supportChatService.recordImageMessage(code, "user01", "Võ Công Danh",
                ChatMessage.SenderRole.CUSTOMER, "Ảnh hóa đơn",
                "/api/media/support/" + code + "/img.png", "hoadon.png", "image/png");
        assertThat(supportChatService.getMessages(code))
                .anyMatch(m -> m.getType() == ChatMessage.MessageType.IMAGE && m.getAttachmentUrl() != null);

        supportChatService.updateRoomStatus(code, SupportRoom.RoomStatus.RESOLVED, "admin", "Quản trị viên DanhTech");
        assertThat(supportChatService.getRoom(code).getStatus()).isEqualTo(SupportRoom.RoomStatus.RESOLVED);

        supportChatService.closeRoom(code, "admin", "Quản trị viên DanhTech");
        assertThat(supportChatService.getRoom(code).getStatus()).isEqualTo(SupportRoom.RoomStatus.CLOSED);
    }
}
