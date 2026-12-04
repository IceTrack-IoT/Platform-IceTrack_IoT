package pe.edu.upc.ice.track.platform.assets.domain.model.events;

import pe.edu.upc.ice.track.platform.assets.domain.model.aggregates.ThresholdChangeRequest;

import java.time.Instant;

/**
 * Domain event published when a technician proposes a new threshold for a unit.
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
public record ThresholdChangeRequestedEvent(
    Long thresholdChangeRequestId,
    Long equipmentId,
    Long technicianId,
    Long serviceRequestId,
    Double minCelsius,
    Double maxCelsius,
    String reason,
    Instant requestedAt) {

  /**
   * Extracts the event fields from a request that has just been persisted.
   *
   * @param request the request
   * @return the populated event
   */
  public static ThresholdChangeRequestedEvent from(ThresholdChangeRequest request) {
    return new ThresholdChangeRequestedEvent(
        request.getId(),
        request.getEquipmentId(),
        request.getTechnicianId(),
        request.getServiceRequestId(),
        request.getProposedThreshold().minCelsius(),
        request.getProposedThreshold().maxCelsius(),
        request.getReason(),
        request.getRequestedAt());
  }
}
