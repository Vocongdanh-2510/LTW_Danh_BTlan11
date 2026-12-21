package vn.iotstar.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.iotstar.entity.SupportRoom;

import java.util.List;
import java.util.Optional;

public interface SupportRoomRepository extends JpaRepository<SupportRoom, Long> {
    Optional<SupportRoom> findByRoomCode(String roomCode);
    List<SupportRoom> findAllByOrderByUpdatedAtDesc();
    List<SupportRoom> findByCustomerUsernameOrderByUpdatedAtDesc(String username);
}
