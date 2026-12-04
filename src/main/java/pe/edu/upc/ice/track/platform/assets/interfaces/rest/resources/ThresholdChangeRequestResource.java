package pe.edu.upc.ice.track.platform.assets.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

/**
 * Outbound REST resource of a threshold change request.
 */
@Schema(name = "ThresholdChangeRequestResponse", description = "A technician's proposal to change the threshold of a unit")
public record ThresholdChangeRequestResource(
    @Schema(description = "Identifier of the request", example = "15")
    Long id,

    @Schema(description = "Identifier of the unit", example = "10")
    Long equipmentId,

    @Schema(description = "Name of the unit; null when it no longer exists", example = "Cold Room #01", nullable = true)
    String equipmentName,

    @Schema(description = "Identifier of the technician profile that made the proposal", example = "7")
    Long technicianId,

    @Schema(description = "Full name of the technician; null when unknown", example = "Ana Torres", nullable = true)
    String technicianName,

    @Schema(description = "Identifier of the service request the technician was working on", example = "42")
    Long serviceRequestId,

    @Schema(description = "Lowest acceptable temperature in force when the proposal was made, in Celsius", example = "2.0")
    Double previousMinCelsius,

    @Schema(description = "Highest acceptable temperature in force when the proposal was made, in Celsius", example = "8.0")
    Double previousMaxCelsius,

    @Schema(description = "Proposed lowest acceptable temperature, in Celsius", example = "2.0")
    Double minCelsius,

    @Schema(description = "Proposed highest acceptable temperature, in Celsius", example = "6.0")
    Double maxCelsius,

    @Schema(description = "Why the technician proposes the change", example = "The manufacturer recommends a maximum of 6 °C")
    String reason,

    @Schema(description = "Status of the request")
    ThresholdChangeRequestStatusResource status,

    @Schema(description = "When the proposal was made", example = "2026-12-04T15:00:00Z")
    Instant requestedAt,

    @Schema(description = "When the request left PENDING; null while pending", example = "2026-12-04T16:30:00Z",
        nullable = true)
    Instant resolvedAt,

    @Schema(description = "Why the owner rejected it; null in any other status",
        example = "The stock needs the current range", nullable = true)
    String rejectionReason
) {
}
