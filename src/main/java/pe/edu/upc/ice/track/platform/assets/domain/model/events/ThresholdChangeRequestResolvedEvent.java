package pe.edu.upc.ice.track.platform.assets.domain.model.events;

import pe.edu.upc.ice.track.platform.assets.domain.model.aggregates.ThresholdChangeRequest;
import pe.edu.upc.ice.track.platform.assets.domain.model.valueobjects.ThresholdChangeRequestStatus;

import java.time.Instant;

/**
 * Domain event published when a threshold change request leaves {@code PENDING}.
 *
 * @param thresholdChangeRequestId the request
 * @param equipmentId              the unit
 * @param technicianId             the technician profile that made the proposal
 * @param serviceRequestId         the service request the technician was working on
 * @param minCelsius               the proposed lowest acceptable temperature, in Celsius
 * @param maxCelsius               the proposed highest acceptable temperature, in Celsius
 * @param outcome                  the final status
 * @param rejectionReason          why the owner rejected it; {@code null} for any other outcome
 * @param resolvedAt               when the request was resolved
 */
public record ThresholdChangeRequestResolvedEvent(
    Long thresholdChangeRequestId,
    Long equipmentId,
    Long technicianId,
    Long serviceRequestId,
    Double minCelsius,
    Double maxCelsius,
    ThresholdChangeRequestStatus outcome,
    String rejectionReason,
    Instant resolvedAt) {

  /**
   * Extracts the event fields from a request that has just been resolved.
   *
   * @param request the request
   * @return the populated event
   */
  public static ThresholdChangeRequestResolvedEvent from(ThresholdChangeRequest request) {
    return new ThresholdChangeRequestResolvedEvent(
        request.getId(),
        request.getEquipmentId(),
        request.getTechnicianId(),
        request.getServiceRequestId(),
        request.getProposedThreshold().minCelsius(),
        request.getProposedThreshold().maxCelsius(),
        request.getStatus(),
        request.getRejectionReason(),
        request.getResolvedAt());
  }
}
