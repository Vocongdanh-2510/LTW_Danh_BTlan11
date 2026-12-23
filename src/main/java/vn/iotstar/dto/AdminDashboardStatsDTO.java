package vn.iotstar.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminDashboardStatsDTO {
    private long totalCategories;
    private long totalProducts;
    private long totalUsers;
    private long totalRooms;
    private long waitingRooms;
    private long activeRooms;
    private long resolvedRooms;
    private long totalUnreadForAgents;
}
