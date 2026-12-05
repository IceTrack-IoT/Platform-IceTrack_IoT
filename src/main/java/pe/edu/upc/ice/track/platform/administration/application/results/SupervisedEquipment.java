package pe.edu.upc.ice.track.platform.administration.application.results;

import java.time.Instant;

/**
 * A unit of the platform as the administrator sees it.
 *
 * @param equipmentId          the unit
 * @param name                 its name
 * @param type                 its equipment type
 * @param status               its status
 * @param online               whether it is reporting
 * @param siteId               its site
 * @param siteName             the name of its site
 * @param ownerId              the owner profile of its site
 * @param ownerName            the owner's full name; {@code null} when unknown
 * @param lastReadingAt        when it last reported
 * @param lastKnownTemperature its last temperature, in Celsius
 * @param minCelsius           the lowest temperature of its range
 * @param maxCelsius           the highest temperature of its range
 * @param activeAlerts         its OPEN or ACKNOWLEDGED alerts
 */
public record SupervisedEquipment(
    Long equipmentId,
    String name,
    String type,
    String status,
    boolean online,
    Long siteId,
    String siteName,
    Long ownerId,
    String ownerName,
    Instant lastReadingAt,
    Double lastKnownTemperature,
    Double minCelsius,
    Double maxCelsius,
    long activeAlerts) {
}
