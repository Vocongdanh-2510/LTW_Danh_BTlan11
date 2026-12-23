package vn.iotstar.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import vn.iotstar.entity.SupportRoom;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SupportStatusRequest {
    @NotNull(message = "Trạng thái không được để trống")
    private SupportRoom.RoomStatus status;
}
