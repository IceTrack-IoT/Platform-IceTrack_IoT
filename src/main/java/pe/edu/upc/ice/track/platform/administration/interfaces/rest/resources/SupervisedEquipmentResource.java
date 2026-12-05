package pe.edu.upc.ice.track.platform.administration.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

/** Resource of a unit of the platform as the administrator sees it. */
@Schema(name = "SupervisedEquipmentResponse", description = "A unit of the platform, with its site, owner and alerts")
public record SupervisedEquipmentResource(
    @Schema(description = "Unit identifier", example = "21") Long id,
    @Schema(description = "Unit name", example = "Cold Room #01") String name,
    @Schema(description = "Equipment type", example = "COLD_ROOM") String type,
    @Schema(description = "Status", example = "ACTIVE") String status,
    @Schema(description = "Whether it is reporting", example = "true") boolean online,
    @Schema(description = "Site identifier", example = "7") Long siteId,
    @Schema(description = "Site name", example = "Main Store") String siteName,
    @Schema(description = "Owner profile identifier", example = "3") Long ownerId,
    @Schema(description = "Owner name; null when unknown", nullable = true, example = "Rosa Peña") String ownerName,
    @Schema(description = "When it last reported; null before its first reading", nullable = true)
    Instant lastReadingAt,
    @Schema(description = "Last temperature, in Celsius; null before its first reading", nullable = true,
        example = "4.2")
    Double lastKnownTemperature,
    @Schema(description = "Lowest temperature of its range", example = "2.0") Double minCelsius,
    @Schema(description = "Highest temperature of its range", example = "8.0") Double maxCelsius,
    @Schema(description = "OPEN or ACKNOWLEDGED alerts", example = "0") long activeAlerts) {
}
