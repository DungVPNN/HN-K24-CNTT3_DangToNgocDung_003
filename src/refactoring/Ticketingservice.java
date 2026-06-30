package refactoring;

import com.rikkei.ticketing.discount.DiscountStrategy;
import com.rikkei.ticketing.loyalty.LoyaltyPointsCalculator;
import com.rikkei.ticketing.model.Seat;
import com.rikkei.ticketing.model.ShowTime;
import com.rikkei.ticketing.model.Ticket;
import com.rikkei.ticketing.model.User;
import com.rikkei.ticketing.notification.NotificationService;
import com.rikkei.ticketing.pricing.SeatPricingStrategy;

import java.util.List;

/**
 * TicketingService sau khi tái cấu trúc.
 *
 * ✅ OCP: Thêm ghế mới / khuyến mãi mới → KHÔNG sửa class này.
 * ✅ SRP: Class chỉ chịu trách nhiệm điều phối luồng đặt vé.
 * ✅ DIP: Phụ thuộc vào abstraction (interface), không phụ thuộc implementation.
 *
 * Mọi dependency được inject qua constructor (Spring @Autowired).
 */
public class TicketingService {

    private final List<SeatPricingStrategy> pricingStrategies;
    private final List<DiscountStrategy>    discountStrategies;
    private final LoyaltyPointsCalculator   loyaltyCalculator;
    private final NotificationService       notificationService;

    public TicketingService(
            List<SeatPricingStrategy> pricingStrategies,
            List<DiscountStrategy>    discountStrategies,
            LoyaltyPointsCalculator   loyaltyCalculator,
            NotificationService       notificationService) {

        this.pricingStrategies   = pricingStrategies;
        this.discountStrategies  = discountStrategies;
        this.loyaltyCalculator   = loyaltyCalculator;
        this.notificationService = notificationService;
    }

    /**
     * Đặt vé: tính tổng → áp dụng giảm giá → tích điểm → thông báo.
     *
     * Hàm này KHÔNG chứa bất kỳ if/else nào liên quan đến loại ghế hay mã giảm giá.
     * Mọi logic đó đã được đóng gói trong các Strategy tương ứng.
     */
    public Ticket bookTicket(User user, ShowTime show, List<Seat> seats, String discountCode) {

        // 1. Tính tổng giá vé — delegate hoàn toàn cho SeatPricingStrategy
        double total = seats.stream()
                .mapToDouble(seat -> resolvePricingStrategy(seat).calculatePrice(seat, show))
                .sum();

        // 2. Áp dụng mã giảm giá — delegate hoàn toàn cho DiscountStrategy
        if (discountCode != null) {
            total = resolveDiscountStrategy(discountCode).apply(total);
        }

        // 3. Tạo vé
        Ticket ticket = new Ticket(user, show, seats, total);

        // 4. Tích điểm — delegate cho LoyaltyPointsCalculator
        loyaltyCalculator.award(user, ticket, total);

        // 5. Gửi thông báo — delegate cho NotificationService
        notificationService.notifyBookingConfirmed(user, ticket);

        return ticket;
    }

    // ─── Private helpers ──────────────────────────────────────────────────────

    private SeatPricingStrategy resolvePricingStrategy(Seat seat) {
        return pricingStrategies.stream()
                .filter(s -> s.supports(seat.getType()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "Không tìm thấy strategy cho loại ghế: " + seat.getType()));
    }

    private DiscountStrategy resolveDiscountStrategy(String discountCode) {
        return discountStrategies.stream()
                .filter(s -> s.supports(discountCode))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "Mã giảm giá không hợp lệ: " + discountCode));
    }
}