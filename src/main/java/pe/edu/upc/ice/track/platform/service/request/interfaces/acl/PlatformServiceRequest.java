package pe.edu.upc.ice.track.platform.service.request.interfaces.acl;

import java.time.Instant;

/**
 * A request of the platform as published to the administrator by
 * {@link ServiceRequestContextFacade#fetchPlatformServiceRequests}.
 *
 * @param serviceRequestId    the request
 * @param status              its status
 * @param type                its type
 * @param priority            its priority
 * @param ownerId             the owner profile that created it
 * @param technicianProfileId the technician assigned; {@code null} while unassigned
 * @param equipmentId         the unit it concerns
 * @param createdAt           when it was created
 */
public record PlatformServiceRequest(
    Long serviceRequestId,
    String status,
    String type,
    String priority,
    Long ownerId,
    Long technicianProfileId,
    Long equipmentId,
    Instant createdAt) {
}
