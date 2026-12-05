package pe.edu.upc.ice.track.platform.administration.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

/** Resource of an active alert of the platform as the administrator sees it. */
@Schema(name = "SupervisedAlertResponse", description = "An OPEN or ACKNOWLEDGED alert, with its unit, site and owner")
public record SupervisedAlertResource(
    @Schema(description = "Alert identifier", example = "88") Long id,
    @Schema(description = "Unit identifier", example = "21") Long equipmentId,
    @Schema(description = "Unit name", nullable = true, example = "Cold Room #01") String equipmentName,
    @Schema(description = "Site name", nullable = true, example = "Main Store") String siteName,
    @Schema(description = "Owner name", nullable = true, example = "Rosa Peña") String ownerName,
    @Schema(description = "Alert type", example = "TEMPERATURE_EXCURSION") String type,
    @Schema(description = "CRITICAL or WARNING", example = "CRITICAL") String severity,
    @Schema(description = "OPEN or ACKNOWLEDGED", example = "OPEN") String status,
    @Schema(description = "When it opened") Instant openedAt,
    @Schema(description = "Temperature that raised it; null when none applies", nullable = true, example = "9.4")
    Double temperature) {
}
