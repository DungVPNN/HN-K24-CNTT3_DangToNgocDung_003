package refactoring;

import com.rikkei.ticketing.model.Seat;
import com.rikkei.ticketing.model.ShowTime;

/**
 * [OCP] Strategy interface cho việc tính giá ghế.
 * Muốn thêm loại ghế mới → chỉ cần tạo class implement interface này.
 * Không cần chỉnh sửa bất kỳ code nào ở TicketingService.
 */
public interface SeatPricingStrategy {

    /** Trả về true nếu strategy này xử lý được loại ghế truyền vào. */
    boolean supports(String seatType);

    /** Tính giá cho một ghế dựa trên suất chiếu. */
    double calculatePrice(Seat seat, ShowTime show);
}