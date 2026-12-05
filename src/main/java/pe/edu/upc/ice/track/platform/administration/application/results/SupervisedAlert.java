package pe.edu.upc.ice.track.platform.administration.application.results;

import java.time.Instant;

/**
 * An active alert of the platform as the administrator sees it.
 *
 * @param alertId       the alert
 * @param equipmentId   the unit it was raised on
 * @param equipmentName the unit's name
 * @param siteName      the unit's site
 * @param ownerName     the owner's full name; {@code null} when unknown
 * @param type          its type
 * @param severity      CRITICAL or WARNING
 * @param status        OPEN or ACKNOWLEDGED
 * @param openedAt      when it opened
 * @param temperature   the temperature that raised it; {@code null} when none applies
 */
public record SupervisedAlert(
    Long alertId,
    Long equipmentId,
    String equipmentName,
    String siteName,
    String ownerName,
    String type,
    String severity,
    String status,
    Instant openedAt,
    Double temperature) {
}
