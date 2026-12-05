package pe.edu.upc.ice.track.platform.monitoring.interfaces.acl;

import java.time.Instant;

/**
 * An OPEN or ACKNOWLEDGED alert, as published to the administrator by
 * {@link MonitoringContextFacade#fetchActiveAlerts}.
 *
 * @param alertId     the alert
 * @param equipmentId the unit it was raised on
 * @param type        its type, such as TEMPERATURE_EXCURSION or DEVICE_OFFLINE
 * @param severity    CRITICAL or WARNING
 * @param status      OPEN or ACKNOWLEDGED
 * @param openedAt    when it opened
 * @param temperature the temperature that raised it, in Celsius; {@code null} when none applies
 */
public record ActiveAlertSummary(
    Long alertId,
    Long equipmentId,
    String type,
    String severity,
    String status,
    Instant openedAt,
    Double temperature) {
}
