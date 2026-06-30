package refactoring;

import com.rikkei.ticketing.model.Ticket;
import com.rikkei.ticketing.model.User;

/**
 * [SRP] Tách riêng logic tích điểm khỏi TicketingService.
 * Muốn đổi công thức tích điểm → chỉ sửa class này, không đụng booking flow.
 */
public interface LoyaltyPointsCalculator {
    void award(User user, Ticket ticket, double totalAmount);
}

// ─── Mặc định: 1 điểm / 10.000 VNĐ ──────────────────────────────────────────

class StandardLoyaltyCalculator implements LoyaltyPointsCalculator {

    private static final double VND_PER_POINT = 10_000;

    @Override
    public void award(User user, Ticket ticket, double totalAmount) {
        int points = (int) (totalAmount / VND_PER_POINT);
        user.addPoints(points);
    }
}

// ─── Double-points event (mở rộng không cần sửa TicketingService) ────────────

class DoublePointsCalculator implements LoyaltyPointsCalculator {

    private static final double VND_PER_POINT = 10_000;

    @Override
    public void award(User user, Ticket ticket, double totalAmount) {
        int points = (int) (totalAmount / VND_PER_POINT) * 2;
        user.addPoints(points);
    }
}