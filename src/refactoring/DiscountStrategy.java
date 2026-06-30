package refactoring;

/**
 * [OCP] Strategy interface cho mã giảm giá / chương trình khuyến mãi.
 * Dịp Tết / lễ → thêm class mới, không sửa TicketingService.
 */
public interface DiscountStrategy {

    /** Trả về true nếu strategy này xử lý được mã giảm giá truyền vào. */
    boolean supports(String discountCode);

    /** Áp dụng giảm giá và trả về giá sau khi giảm. */
    double apply(double originalTotal);
}

// ─── STUDENT ──────────────────────────────────────────────────────────────────

/**
 * Mã sinh viên: giảm 10% tổng giá vé.
 */
class StudentDiscount implements DiscountStrategy {

    @Override
    public boolean supports(String discountCode) {
        return "STUDENT".equalsIgnoreCase(discountCode);
    }

    @Override
    public double apply(double originalTotal) {
        return originalTotal * 0.90;
    }
}

// ─── FESTIVAL ─────────────────────────────────────────────────────────────────

/**
 * Mã lễ hội: giảm thẳng 40.000 VNĐ, không âm.
 */
class FestivalDiscount implements DiscountStrategy {

    private static final double DISCOUNT_AMOUNT = 40_000;

    @Override
    public boolean supports(String discountCode) {
        return "FESTIVAL".equalsIgnoreCase(discountCode);
    }

    @Override
    public double apply(double originalTotal) {
        return Math.max(0, originalTotal - DISCOUNT_AMOUNT);
    }
}

// ─── TẾT 2025 (ví dụ mở rộng KHÔNG cần sửa TicketingService) ────────────────

/**
 * Chương trình Tết Ất Tỵ 2025: giảm 15%.
 * Chỉ cần thêm class này + đăng ký Bean là hệ thống tự nhận diện.
 */
class Tet2025Discount implements DiscountStrategy {

    @Override
    public boolean supports(String discountCode) {
        return "TET2025".equalsIgnoreCase(discountCode);
    }

    @Override
    public double apply(double originalTotal) {
        return originalTotal * 0.85;
    }
}