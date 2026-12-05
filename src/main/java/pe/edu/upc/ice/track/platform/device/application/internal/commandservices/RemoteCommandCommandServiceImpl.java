package pe.edu.upc.ice.track.platform.device.application.internal.commandservices;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.upc.ice.track.platform.device.application.commandservices.RemoteCommandCommandService;
import pe.edu.upc.ice.track.platform.device.application.internal.outboundservices.acl.DeviceExternalOwnerService;
import pe.edu.upc.ice.track.platform.device.application.internal.outboundservices.acl.ExternalAssetManagementServiceForDevice;
import pe.edu.upc.ice.track.platform.device.application.internal.outboundservices.acl.ExternalServiceRequestServiceForDevice;
import pe.edu.upc.ice.track.platform.device.domain.model.aggregates.Device;
import pe.edu.upc.ice.track.platform.device.domain.model.aggregates.RemoteCommand;
import pe.edu.upc.ice.track.platform.device.domain.model.commands.CollectRemoteCommandsCommand;
import pe.edu.upc.ice.track.platform.device.domain.model.commands.IssueRemoteCommandCommand;
import pe.edu.upc.ice.track.platform.device.domain.model.commands.RecordRemoteCommandResultCommand;
import pe.edu.upc.ice.track.platform.device.domain.model.valueobjects.RemoteCommandIssuer;
import pe.edu.upc.ice.track.platform.device.domain.repositories.DeviceRepository;
import pe.edu.upc.ice.track.platform.device.domain.repositories.RemoteCommandRepository;
import pe.edu.upc.ice.track.platform.shared.application.result.ApplicationError;
import pe.edu.upc.ice.track.platform.shared.application.result.Result;

import java.time.Instant;
import java.util.List;

/**
 * Default implementation of {@link RemoteCommandCommandService}.
 *
 * <p>Who may give a command: a technician working on the unit under an accepted or in-progress request,
 * any command; the owner of the unit, only {@code BUZZER_MUTE}. An owner naming a unit of someone else is
 * answered 404, like every other owner route, so the unit's existence is not disclosed. The checks run
 * in this order: the caller, the type, the board, then {@code active}.</p>
 */
@Service
@Slf4j
public class RemoteCommandCommandServiceImpl implements RemoteCommandCommandService {

  static final String RESOURCE = "RemoteCommand";
  private static final String EQUIPMENT_RESOURCE = "Equipment";
  static final String NOT_WORKING_ON_UNIT =
      "Only the owner of the unit or a technician working on it under an accepted or in-progress request "
          + "may command its device";
  static final String OWNER_MAY_ONLY_MUTE = "The owner may only silence or restore the buzzer";
  static final String NO_PAIRED_DEVICE = "The unit has no paired device";

  private final RemoteCommandRepository remoteCommandRepository;
  private final DeviceRepository deviceRepository;
  private final DeviceExternalOwnerService deviceExternalOwnerService;
  private final ExternalAssetManagementServiceForDevice externalAssetManagementService;
  private final ExternalServiceRequestServiceForDevice externalServiceRequestService;

  public RemoteCommandCommandServiceImpl(
      RemoteCommandRepository remoteCommandRepository,
      DeviceRepository deviceRepository,
      DeviceExternalOwnerService deviceExternalOwnerService,
      ExternalAssetManagementServiceForDevice externalAssetManagementService,
      ExternalServiceRequestServiceForDevice externalServiceRequestService) {
    this.remoteCommandRepository = remoteCommandRepository;
    this.deviceRepository = deviceRepository;
    this.deviceExternalOwnerService = deviceExternalOwnerService;
    this.externalAssetManagementService = externalAssetManagementService;
    this.externalServiceRequestService = externalServiceRequestService;
  }

  // inherited javadoc
  @Override
  @Transactional
  public Result<RemoteCommand, ApplicationError> handle(IssueRemoteCommandCommand command) {
    if (command.type() == null) {
      return Result.failure(ApplicationError.validationError("type", "Field 'type' is required"));
    }
    return resolveIssuer(command.username(), command.equipmentId()).flatMap(issuer -> {
      if (!issuer.type().mayIssue(command.type())) {
        return Result.failure(ApplicationError.accessDenied(OWNER_MAY_ONLY_MUTE));
      }
      var device = deviceRepository.findByEquipmentId(command.equipmentId()).stream()
          .filter(Device::isPaired)
          .findFirst();
      if (device.isEmpty()) {
        return Result.failure(ApplicationError.conflict(RESOURCE, NO_PAIRED_DEVICE));
      }
      final RemoteCommand remoteCommand;
      try {
        remoteCommand = RemoteCommand.issue(device.get().getDeviceId(), command.equipmentId(), command.type(),
            command.active(), issuer.type(), issuer.profileId(), issuer.serviceRequestId(), Instant.now());
      } catch (IllegalArgumentException e) {
        return Result.failure(ApplicationError.validationError("active", e.getMessage()));
      }
      var saved = remoteCommandRepository.save(remoteCommand);
      log.info("Remote command {} ({}, active {}) given by {} {} for device {} of equipment {}",
          saved.getCommandUid(), saved.getType(), saved.getActive(), saved.getIssuer(), saved.getIssuerProfileId(),
          saved.getDeviceId(), saved.getEquipmentId());
      return Result.success(saved);
    });
  }

  // inherited javadoc
  @Override
  @Transactional
  public List<RemoteCommand> handle(CollectRemoteCommandsCommand command) {
    var now = Instant.now();
    return remoteCommandRepository.findOpenByDeviceId(command.deviceId(), now).stream()
        .map(open -> {
          open.deliver(now);
          return remoteCommandRepository.save(open);
        })
        .toList();
  }

  // inherited javadoc
  @Override
  @Transactional
  public Result<RemoteCommand, ApplicationError> handle(RecordRemoteCommandResultCommand command) {
    var stored = remoteCommandRepository.findByCommandUid(command.commandUid())
        .filter(remoteCommand -> remoteCommand.getDeviceId().equals(command.deviceId()));
    if (stored.isEmpty()) {
      return Result.failure(ApplicationError.notFound(RESOURCE, String.valueOf(command.commandUid())));
    }
    var remoteCommand = stored.get();
    var now = Instant.now();
    try {
      remoteCommand.complete(command.applied(), command.detail(), command.resultingState(), now);
    } catch (IllegalStateException e) {
      remoteCommand.expire(now);
      remoteCommandRepository.save(remoteCommand);
      return Result.failure(ApplicationError.conflict(RESOURCE, e.getMessage()));
    }
    var saved = remoteCommandRepository.save(remoteCommand);
    log.info("Remote command {} answered by device {}: {}", saved.getCommandUid(), saved.getDeviceId(),
        saved.getStatus());
    return Result.success(saved);
  }

  /**
   * Resolves who gives a command on a unit.
   *
   * @param username    the authenticated caller
   * @param equipmentId the unit
   * @return the issuer; 403 for a caller who neither owns the unit nor works on it, 404 for an owner of
   *         another unit
   */
  private Result<Issuer, ApplicationError> resolveIssuer(String username, Long equipmentId) {
    var technicianId = deviceExternalOwnerService.fetchTechnicianIdByUsername(username);
    if (technicianId.isPresent()) {
      return externalServiceRequestService.findOngoingServiceRequestId(technicianId.get(), equipmentId)
          .<Result<Issuer, ApplicationError>>map(serviceRequestId -> Result.success(
              new Issuer(RemoteCommandIssuer.TECHNICIAN, technicianId.get(), serviceRequestId)))
          .orElseGet(() -> Result.failure(ApplicationError.accessDenied(NOT_WORKING_ON_UNIT)));
    }
    var ownerId = deviceExternalOwnerService.fetchOwnerIdByUsername(username);
    if (ownerId.isEmpty()) {
      return Result.failure(ApplicationError.accessDenied(NOT_WORKING_ON_UNIT));
    }
    if (!externalAssetManagementService.existsEquipmentForOwner(equipmentId, ownerId.get())) {
      return Result.failure(ApplicationError.notFound(EQUIPMENT_RESOURCE, String.valueOf(equipmentId)));
    }
    return Result.success(new Issuer(RemoteCommandIssuer.OWNER, ownerId.get(), null));
  }

  /**
   * Who gives a command.
   *
   * @param type             technician or owner
   * @param profileId        the technician or owner profile
   * @param serviceRequestId the request a technician works under; {@code null} for the owner
   */
  private record Issuer(RemoteCommandIssuer type, Long profileId, Long serviceRequestId) {
  }
}
