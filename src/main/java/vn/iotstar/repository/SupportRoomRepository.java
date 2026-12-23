package vn.iotstar.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.iotstar.entity.SupportRoom;

import java.util.List;
import java.util.Optional;

public interface SupportRoomRepository extends JpaRepository<SupportRoom, Long> {
    Optional<SupportRoom> findByRoomCode(String roomCode);
    List<SupportRoom> findAllByOrderByUpdatedAtDesc();
    List<SupportRoom> findByStatusOrderByUpdatedAtDesc(SupportRoom.RoomStatus status);
    List<SupportRoom> findByCustomerUsernameOrderByUpdatedAtDesc(String username);
    long countByStatus(SupportRoom.RoomStatus status);

    @Query("select coalesce(sum(r.unreadCount), 0) from SupportRoom r")
    long sumAgentUnreadCount();

    @Query("select coalesce(sum(coalesce(r.customerUnreadCount, 0)), 0) from SupportRoom r where r.customer.username = :username")
    long sumCustomerUnreadCount(@Param("username") String username);
}
