package pe.edu.upc.ice.track.platform.assets.interfaces.events;

import java.time.Instant;

/**
 * Integration event published when a threshold change request is resolved.
 *
 * <p>The published language of the {@code assets} context for this fact, delivered at least once
 * through the transactional outbox. Notifications tells the technician who made the proposal.</p>
 *
 * @param thresholdChangeRequestId the request
 * @param equipmentId              the unit
 * @param technicianId             the technician profile that made the proposal
 * @param serviceRequestId         the service request the technician was working on
 * @param minCelsius               the proposed lowest acceptable temperature, in Celsius
 * @param maxCelsius               the proposed highest acceptable temperature, in Celsius
 * @param outcome                  {@code APPROVED}, {@code REJECTED}, {@code CANCELED} or
 *                                 {@code SUPERSEDED}
 * @param rejectionReason          why the owner rejected it; {@code null} for any other outcome
 * @param resolvedAt               when the request was resolved
 */
public record ThresholdChangeRequestResolvedIntegrationEvent(
    Long thresholdChangeRequestId,
    Long equipmentId,
    Long technicianId,
    Long serviceRequestId,
    Double minCelsius,
    Double maxCelsius,
    String outcome,
    String rejectionReason,
    Instant resolvedAt) {
}
