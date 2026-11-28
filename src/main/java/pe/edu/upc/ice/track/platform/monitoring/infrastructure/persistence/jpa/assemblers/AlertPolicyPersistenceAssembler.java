package pe.edu.upc.ice.track.platform.monitoring.infrastructure.persistence.jpa.assemblers;

import pe.edu.upc.ice.track.platform.monitoring.domain.model.aggregates.AlertPolicy;
import pe.edu.upc.ice.track.platform.monitoring.domain.model.valueobjects.DoorPolicy;
import pe.edu.upc.ice.track.platform.shared.domain.model.valueobjects.EquipmentId;
import pe.edu.upc.ice.track.platform.monitoring.infrastructure.persistence.jpa.entities.AlertPolicyPersistenceEntity;

/** Bidirectional mapper between {@link AlertPolicy} and {@link AlertPolicyPersistenceEntity}. */
public final class AlertPolicyPersistenceAssembler {

  private AlertPolicyPersistenceAssembler() {
  }

  public static AlertPolicyPersistenceEntity toPersistenceEntityFromDomain(AlertPolicy policy) {
    var entity = new AlertPolicyPersistenceEntity();
    entity.setId(policy.getId());
    entity.setEquipmentId(policy.isPlatformDefault() ? null : policy.getEquipmentId().equipmentId());
    entity.setSustainedExcursionMinutes(policy.getSustainedExcursionMinutes());
    entity.setHysteresisMarginCelsius(policy.getHysteresisMargin().celsius());
    entity.setMissedSyncWindowsForOffline(policy.getMissedSyncWindowsForOffline());
    entity.setActive(policy.isActive());
    entity.setDoorOpenLightThresholdPercent(policy.getDoorPolicy().lightThresholdPercent());
    entity.setDoorOpenAlertMinutes(policy.getDoorPolicy().alertMinutes());
    entity.setLightDebounceSeconds(policy.getDoorPolicy().lightDebounceSeconds());
    return entity;
  }

  public static AlertPolicy toDomainFromPersistenceEntity(AlertPolicyPersistenceEntity entity) {
    var policy = new AlertPolicy(
        entity.getEquipmentId() == null ? null : new EquipmentId(entity.getEquipmentId()),
        entity.getSustainedExcursionMinutes(),
        entity.getHysteresisMarginCelsius(), entity.getMissedSyncWindowsForOffline());
    policy.assignId(entity.getId());
    policy.restoreDoorPolicy(DoorPolicy.platformDefault().merge(
        entity.getDoorOpenLightThresholdPercent(), entity.getDoorOpenAlertMinutes(),
        entity.getLightDebounceSeconds()));
    if (!entity.isActive()) {
      policy.deactivate();
    }
    return policy;
  }
}
