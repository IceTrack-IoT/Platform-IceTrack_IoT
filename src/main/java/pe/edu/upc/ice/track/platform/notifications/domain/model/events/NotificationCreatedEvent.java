package pe.edu.upc.ice.track.platform.notifications.domain.model.events;

import pe.edu.upc.ice.track.platform.notifications.domain.model.valueobjects.NotificationSeverity;
import pe.edu.upc.ice.track.platform.notifications.domain.model.valueobjects.NotificationType;

/**
 * Internal event: a notification was created and persisted, so it can now be pushed to the
 * recipient's devices. Carries only what a push needs; it never leaves the notifications context.
 *
 * <p>{@code thresholdChangeRequestId} is set only for a {@code THRESHOLD_CHANGE_REQUEST}
 * notification, so the app can open the proposal straight from the push.</p>
 */
public record NotificationCreatedEvent(
    Long notificationId,
    Long recipientUserId,
    String message,
    NotificationType type,
    NotificationSeverity severity,
    Long equipmentId,
    Long sourceAlertId,
    Long thresholdChangeRequestId) {
}
