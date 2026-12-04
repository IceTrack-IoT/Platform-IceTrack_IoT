package pe.edu.upc.ice.track.platform.profiles.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;

/**
 * One owner of the directory a technician searches.
 *
 * <p>Of an owner the technician worked with - a request of the owner is still assigned to it, or it
 * completed one - it carries the contact channels, the sites it worked at and its requests for the
 * owner. Of any other owner it carries the name only: {@code email} and {@code phone} are
 * {@code null}, {@code sites} is empty and the counters are zero. The owner's address and RUC are
 * never part of it.</p>
 */
@Schema(
    name = "OwnerDirectoryEntryResponse",
    description = "An owner of the directory a technician searches",
    example = "{\"owner_id\": 1, \"full_name\": \"John Doe\", \"worked_with\": true, "
        + "\"email\": \"john.doe@example.com\", \"phone\": \"+51 987654321\", \"sites\": [{\"site_id\": 3, "
        + "\"name\": \"Main Store\", \"address\": \"Av. Primavera 123, Lima\", \"latitude\": -12.1056, "
        + "\"longitude\": -76.9718}], \"service_requests_count\": 2, "
        + "\"last_service_request_at\": \"2026-11-20T15:00:00Z\", \"has_active_service_request\": false}")
public record OwnerDirectoryEntryResource(
    @Schema(description = "Owner profile unique identifier", example = "1")
    Long ownerId,

    @Schema(description = "Owner full name", example = "John Doe")
    String fullName,

    @Schema(description = "Whether the technician worked or is working for the owner", example = "true")
    boolean workedWith,

    @Schema(description = "Owner email address; null unless the technician worked for the owner",
        example = "john.doe@example.com", nullable = true)
    String email,

    @Schema(description = "Owner phone number; null unless the technician worked for the owner",
        example = "+51 987654321", nullable = true)
    String phone,

    @ArraySchema(arraySchema = @Schema(description = "Sites of the owner where the technician worked; empty "
        + "unless it worked for the owner"))
    List<WorkedSiteResource> sites,

    @Schema(description = "Requests of the owner still assigned to the technician or completed by it", example = "2")
    long serviceRequestsCount,

    @Schema(description = "When the most recent of those requests was raised; null when there is none",
        example = "2026-11-20T15:00:00Z", nullable = true)
    Instant lastServiceRequestAt,

    @Schema(description = "Whether one of those requests is still assigned to the technician", example = "false")
    boolean hasActiveServiceRequest
) {
}
