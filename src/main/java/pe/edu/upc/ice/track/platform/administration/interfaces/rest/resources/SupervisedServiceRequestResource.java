package pe.edu.upc.ice.track.platform.administration.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

/** Resource of a request of the platform as the administrator sees it. */
@Schema(name = "SupervisedServiceRequestResponse", description = "A request, with its unit, owner and technician")
public record SupervisedServiceRequestResource(
    @Schema(description = "Request identifier", example = "301") Long id,
    @Schema(description = "Status", example = "IN_PROGRESS") String status,
    @Schema(description = "Type", example = "CORRECTIVE") String type,
    @Schema(description = "Priority", example = "HIGH") String priority,
    @Schema(description = "Unit identifier", example = "21") Long equipmentId,
    @Schema(description = "Unit name", nullable = true, example = "Cold Room #01") String equipmentName,
    @Schema(description = "Owner name", nullable = true, example = "Rosa Peña") String ownerName,
    @Schema(description = "Technician name; null while unassigned", nullable = true, example = "Luis Diaz")
    String technicianName,
    @Schema(description = "When it was created") Instant createdAt) {
}
