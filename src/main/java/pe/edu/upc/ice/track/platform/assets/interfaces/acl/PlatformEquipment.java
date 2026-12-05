package pe.edu.upc.ice.track.platform.assets.interfaces.acl;

import java.time.Instant;

/**
 * A unit of the platform as published to the administrator by {@link AssetContextFacade#fetchAllEquipment()}.
 *
 * @param equipmentId          the unit
 * @param name                 its name
 * @param type                 its equipment type
 * @param status               its status, such as ACTIVE or MAINTENANCE
 * @param online               whether it is reporting
 * @param siteId               its site
 * @param siteName             the name of its site
 * @param ownerId              the owner profile of its site
 * @param lastReadingAt        when it last reported; {@code null} before its first reading
 * @param lastKnownTemperature its last temperature, in Celsius; {@code null} before its first reading
 * @param minCelsius           the lowest temperature of its range
 * @param maxCelsius           the highest temperature of its range
 */
public record PlatformEquipment(
    Long equipmentId,
    String name,
    String type,
    String status,
    boolean online,
    Long siteId,
    String siteName,
    Long ownerId,
    Instant lastReadingAt,
    Double lastKnownTemperature,
    Double minCelsius,
    Double maxCelsius) {
}
