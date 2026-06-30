package com.rikkei.ticketing.notification;

import com.rikkei.ticketing.model.Ticket;
import com.rikkei.ticketing.model.User;
import java.util.List;

/**
 * [SRP + OCP] Tách riêng cơ chế thông báo khỏi TicketingService.
 * Muốn đổi từ System.out → Firebase Push / Email / SMS
 * chỉ cần thêm implementation mới, không sửa gì ở lớp booking.
 */
public interface NotificationService {
    void notifyBookingConfirmed(User user, Ticket ticket);
}

// ─── Push Notification ────────────────────────────────────────────────────────

class PushNotificationService implements NotificationService {

    @Override
    public void notifyBookingConfirmed(User user, Ticket ticket) {
        // Tích hợp Firebase Cloud Messaging / APNs thực tế ở đây
        System.out.println("[PUSH] Ticket booked! → device: " + user.getDeviceToken());
    }
}

// ─── Email ────────────────────────────────────────────────────────────────────

class EmailNotificationService implements NotificationService {

    @Override
    public void notifyBookingConfirmed(User user, Ticket ticket) {
        // Tích hợp SendGrid / AWS SES thực tế ở đây
        System.out.println("[EMAIL] Booking confirmation → " + user.getEmail());
    }
}

// ─── Composite: gửi nhiều kênh cùng lúc ─────────────────────────────────────

class CompositeNotificationService implements NotificationService {

    private final List<NotificationService> delegates;

    public CompositeNotificationService(List<NotificationService> delegates) {
        this.delegates = delegates;
    }

    @Override
    public void notifyBookingConfirmed(User user, Ticket ticket) {
        delegates.forEach(svc -> svc.notifyBookingConfirmed(user, ticket));
    }
}