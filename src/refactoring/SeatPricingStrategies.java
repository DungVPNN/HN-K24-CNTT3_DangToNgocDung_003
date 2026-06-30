package refactoring;

import com.rikkei.ticketing.model.Seat;
import com.rikkei.ticketing.model.ShowTime;

// ─── STANDARD ────────────────────────────────────────────────────────────────

/**
 * Ghế thường: chỉ tính giá gốc của suất chiếu.
 */
public class StandardSeatPricing implements SeatPricingStrategy {

    @Override
    public boolean supports(String seatType) {
        return "STANDARD".equalsIgnoreCase(seatType);
    }

    @Override
    public double calculatePrice(Seat seat, ShowTime show) {
        return show.getBasePrice();
    }
}

// ─── VIP ─────────────────────────────────────────────────────────────────────

/**
 * Ghế VIP: giá gốc + 20.000 VNĐ phụ phí.
 */
class VipSeatPricing implements SeatPricingStrategy {

    private static final double VIP_SURCHARGE = 20_000;

    @Override
    public boolean supports(String seatType) {
        return "VIP".equalsIgnoreCase(seatType);
    }

    @Override
    public double calculatePrice(Seat seat, ShowTime show) {
        return show.getBasePrice() + VIP_SURCHARGE;
    }
}

// ─── SWEETBOX ─────────────────────────────────────────────────────────────────

/**
 * Ghế Sweetbox: giá gốc + 50.000 VNĐ phụ phí.
 */
class SweetboxSeatPricing implements SeatPricingStrategy {

    private static final double SWEETBOX_SURCHARGE = 50_000;

    @Override
    public boolean supports(String seatType) {
        return "SWEETBOX".equalsIgnoreCase(seatType);
    }

    @Override
    public double calculatePrice(Seat seat, ShowTime show) {
        return show.getBasePrice() + SWEETBOX_SURCHARGE;
    }
}

// ─── PREMIUM (ví dụ mở rộng KHÔNG cần sửa TicketingService) ─────────────────

/**
 * Ghế Premium (thêm mới dịp ra mắt rạp mới):
 * Thêm class này là đủ — TicketingService không cần chỉnh sửa gì.
 */
class PremiumSeatPricing implements SeatPricingStrategy {

    private static final double PREMIUM_SURCHARGE = 80_000;

    @Override
    public boolean supports(String seatType) {
        return "PREMIUM".equalsIgnoreCase(seatType);
    }

    @Override
    public double calculatePrice(Seat seat, ShowTime show) {
        return show.getBasePrice() + PREMIUM_SURCHARGE;
    }
}