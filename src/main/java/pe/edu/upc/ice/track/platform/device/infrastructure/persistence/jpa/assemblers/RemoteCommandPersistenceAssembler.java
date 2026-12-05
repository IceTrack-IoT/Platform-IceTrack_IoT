package pe.edu.upc.ice.track.platform.device.infrastructure.persistence.jpa.assemblers;

import pe.edu.upc.ice.track.platform.device.domain.model.aggregates.RemoteCommand;
import pe.edu.upc.ice.track.platform.device.domain.model.valueobjects.DeviceSignalState;
import pe.edu.upc.ice.track.platform.device.infrastructure.persistence.jpa.entities.RemoteCommandPersistenceEntity;

/** Maps the RemoteCommand aggregate to and from its JPA-only representation. */
public final class RemoteCommandPersistenceAssembler {

  private RemoteCommandPersistenceAssembler() {
  }

  public static RemoteCommand toDomainFromPersistence(RemoteCommandPersistenceEntity entity) {
    if (entity == null) {
      return null;
    }
    var resultingState = entity.getResultMaintenanceActive() == null ? null : new DeviceSignalState(
        Boolean.TRUE.equals(entity.getResultAlarmActive()),
        Boolean.TRUE.equals(entity.getResultBuzzerMuted()),
        entity.getResultMaintenanceActive(),
        entity.getResultMaintenanceExpiresAt());
    return new RemoteCommand(
        entity.getId(),
        entity.getCommandUid(),
        entity.getDeviceId(),
        entity.getEquipmentId(),
        entity.getType(),
        entity.getActive(),
        entity.getIssuer(),
        entity.getIssuerProfileId(),
        entity.getServiceRequestId(),
        entity.getRequestedAt(),
        entity.getExpiresAt(),
        entity.getStatus(),
        entity.getDeliveredAt(),
        entity.getCompletedAt(),
        entity.getDetail(),
        resultingState);
  }

  public static RemoteCommandPersistenceEntity toPersistenceFromDomain(RemoteCommand command) {
    if (command == null) {
      return null;
    }
    var entity = new RemoteCommandPersistenceEntity();
    entity.setId(command.getCommandId());
    entity.setCommandUid(command.getCommandUid());
    entity.setDeviceId(command.getDeviceId());
    entity.setEquipmentId(command.getEquipmentId());
    entity.setType(command.getType());
    entity.setActive(command.getActive());
    entity.setIssuer(command.getIssuer());
    entity.setIssuerProfileId(command.getIssuerProfileId());
    entity.setServiceRequestId(command.getServiceRequestId());
    entity.setRequestedAt(command.getRequestedAt());
    entity.setExpiresAt(command.getExpiresAt());
    entity.setStatus(command.getStatus());
    entity.setDeliveredAt(command.getDeliveredAt());
    entity.setCompletedAt(command.getCompletedAt());
    entity.setDetail(command.getDetail());
    var state = command.getResultingState();
    if (state != null) {
      entity.setResultAlarmActive(state.alarmActive());
      entity.setResultBuzzerMuted(state.buzzerMuted());
      entity.setResultMaintenanceActive(state.maintenanceActive());
      entity.setResultMaintenanceExpiresAt(state.maintenanceExpiresAt());
    }
    return entity;
  }
}
