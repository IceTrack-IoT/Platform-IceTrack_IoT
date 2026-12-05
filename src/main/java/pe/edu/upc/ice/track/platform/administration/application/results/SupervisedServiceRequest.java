package pe.edu.upc.ice.track.platform.administration.application.results;

import java.time.Instant;

/**
 * A request of the platform as the administrator sees it.
 *
 * @param serviceRequestId the request
 * @param status           its status
 * @param type             its type
 * @param priority         its priority
 * @param equipmentId      the unit it concerns
 * @param equipmentName    the unit's name; {@code null} when unknown
 * @param ownerName        the owner's full name; {@code null} when unknown
 * @param technicianName   the assigned technician's full name; {@code null} while unassigned
 * @param createdAt        when it was created
 */
public record SupervisedServiceRequest(
    Long serviceRequestId,
    String status,
    String type,
    String priority,
    Long equipmentId,
    String equipmentName,
    String ownerName,
    String technicianName,
    Instant createdAt) {
}
