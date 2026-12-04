package pe.edu.upc.ice.track.platform.assets.infrastructure.persistence.jpa.assemblers;

import pe.edu.upc.ice.track.platform.assets.domain.model.aggregates.ThresholdChangeRequest;
import pe.edu.upc.ice.track.platform.assets.domain.model.valueobjects.TemperatureThreshold;
import pe.edu.upc.ice.track.platform.assets.infrastructure.persistence.jpa.entities.ThresholdChangeRequestPersistenceEntity;

/**
 * Static assembler between the {@link ThresholdChangeRequest} aggregate and its
 * {@link ThresholdChangeRequestPersistenceEntity}.
 */
public final class ThresholdChangeRequestPersistenceAssembler {

  private ThresholdChangeRequestPersistenceAssembler() {
  }

  /**
   * Rebuilds the aggregate from a persisted row.
   *
   * @param entity the persisted row; required
   * @return the aggregate
   */
  public static ThresholdChangeRequest toDomainFromPersistence(ThresholdChangeRequestPersistenceEntity entity) {
    return new ThresholdChangeRequest(
        entity.getId(),
        entity.getEquipmentId(),
        entity.getTechnicianId(),
        entity.getServiceRequestId(),
        new TemperatureThreshold(entity.getPreviousMinCelsius(), entity.getPreviousMaxCelsius()),
        new TemperatureThreshold(entity.getProposedMinCelsius(), entity.getProposedMaxCelsius()),
        entity.getReason(),
        entity.getStatus(),
        entity.getRequestedAt(),
        entity.getResolvedAt(),
        entity.getRejectionReason(),
        entity.getVersion());
  }

  /**
   * Builds the persisted row of an aggregate.
   *
   * @param request the aggregate; required
   * @return the row to hand to Spring Data
   */
  public static ThresholdChangeRequestPersistenceEntity toPersistenceFromDomain(ThresholdChangeRequest request) {
    var entity = new ThresholdChangeRequestPersistenceEntity();
    entity.setId(request.getId());
    entity.setVersion(request.getVersion());
    entity.setEquipmentId(request.getEquipmentId());
    entity.setPendingEquipmentId(request.isPending() ? request.getEquipmentId() : null);
    entity.setTechnicianId(request.getTechnicianId());
    entity.setServiceRequestId(request.getServiceRequestId());
    entity.setPreviousMinCelsius(request.getPreviousThreshold().minCelsius());
    entity.setPreviousMaxCelsius(request.getPreviousThreshold().maxCelsius());
    entity.setProposedMinCelsius(request.getProposedThreshold().minCelsius());
    entity.setProposedMaxCelsius(request.getProposedThreshold().maxCelsius());
    entity.setReason(request.getReason());
    entity.setStatus(request.getStatus());
    entity.setRequestedAt(request.getRequestedAt());
    entity.setResolvedAt(request.getResolvedAt());
    entity.setRejectionReason(request.getRejectionReason());
    return entity;
  }
}
