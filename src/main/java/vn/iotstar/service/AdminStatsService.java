package vn.iotstar.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.iotstar.dto.AdminDashboardStatsDTO;
import vn.iotstar.entity.SupportRoom;
import vn.iotstar.repository.CategoryRepository;
import vn.iotstar.repository.ProductRepository;
import vn.iotstar.repository.SupportRoomRepository;
import vn.iotstar.repository.UserRepository;

@Service
@RequiredArgsConstructor
public class AdminStatsService {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final SupportRoomRepository supportRoomRepository;

    @Transactional(readOnly = true)
    public AdminDashboardStatsDTO getStats() {
        return AdminDashboardStatsDTO.builder()
                .totalCategories(categoryRepository.count())
                .totalProducts(productRepository.count())
                .totalUsers(userRepository.count())
                .totalRooms(supportRoomRepository.count())
                .waitingRooms(supportRoomRepository.countByStatus(SupportRoom.RoomStatus.WAITING))
                .activeRooms(supportRoomRepository.countByStatus(SupportRoom.RoomStatus.ACTIVE)
                        + supportRoomRepository.countByStatus(SupportRoom.RoomStatus.WAITING_CUSTOMER))
                .resolvedRooms(supportRoomRepository.countByStatus(SupportRoom.RoomStatus.RESOLVED)
                        + supportRoomRepository.countByStatus(SupportRoom.RoomStatus.CLOSED))
                .totalUnreadForAgents(supportRoomRepository.sumAgentUnreadCount())
                .build();
    }
}
