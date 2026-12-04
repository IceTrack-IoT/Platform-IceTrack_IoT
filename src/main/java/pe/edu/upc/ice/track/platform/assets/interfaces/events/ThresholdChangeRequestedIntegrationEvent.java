package pe.edu.upc.ice.track.platform.assets.interfaces.events;

import java.time.Instant;

/**
 * Integration event published when a technician proposes a new threshold for a unit.
 *
 * <p>The published language of the {@code assets} context for this fact, delivered at least once
 * through the transactional outbox. Notifications tells the owner of the unit.</p>
 *
 * @param thresholdChangeRequestId the request
 * @param equipmentId              the unit
 * @param technicianId             the technician profile that made the proposal
 * @param serviceRequestId         the service request the technician was working on
 * @param minCelsius               the proposed lowest acceptable temperature, in Celsius
 * @param maxCelsius               the proposed highest acceptable temperature, in Celsius
 * @param reason                   why the technician proposes it
 * @param requestedAt              when the request was made
 */
public record ThresholdChangeRequestedIntegrationEvent(
    Long thresholdChangeRequestId,
    Long equipmentId,
    Long technicianId,
    Long serviceRequestId,
    Double minCelsius,
    Double maxCelsius,
    String reason,
    Instant requestedAt) {
}
