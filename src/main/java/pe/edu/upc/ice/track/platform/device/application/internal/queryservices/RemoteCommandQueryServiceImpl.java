package pe.edu.upc.ice.track.platform.device.application.internal.queryservices;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.upc.ice.track.platform.device.application.internal.outboundservices.acl.DeviceExternalOwnerService;
import pe.edu.upc.ice.track.platform.device.application.internal.outboundservices.acl.ExternalAssetManagementServiceForDevice;
import pe.edu.upc.ice.track.platform.device.application.queryservices.RemoteCommandQueryService;
import pe.edu.upc.ice.track.platform.device.domain.model.aggregates.RemoteCommand;
import pe.edu.upc.ice.track.platform.device.domain.model.queries.GetRemoteCommandByIdQuery;
import pe.edu.upc.ice.track.platform.device.domain.model.valueobjects.RemoteCommandIssuer;
import pe.edu.upc.ice.track.platform.device.domain.repositories.RemoteCommandRepository;

import java.util.Optional;

/**
 * Default implementation of {@link RemoteCommandQueryService}.
 *
 * <p>A command is visible to the technician who gave it and to the owner of its unit. Anyone else is
 * answered as if it did not exist.</p>
 */
@Service
public class RemoteCommandQueryServiceImpl implements RemoteCommandQueryService {

  private final RemoteCommandRepository remoteCommandRepository;
  private final DeviceExternalOwnerService deviceExternalOwnerService;
  private final ExternalAssetManagementServiceForDevice externalAssetManagementService;

  public RemoteCommandQueryServiceImpl(
      RemoteCommandRepository remoteCommandRepository,
      DeviceExternalOwnerService deviceExternalOwnerService,
      ExternalAssetManagementServiceForDevice externalAssetManagementService) {
    this.remoteCommandRepository = remoteCommandRepository;
    this.deviceExternalOwnerService = deviceExternalOwnerService;
    this.externalAssetManagementService = externalAssetManagementService;
  }

  // inherited javadoc
  @Override
  @Transactional(readOnly = true)
  public Optional<RemoteCommand> handle(GetRemoteCommandByIdQuery query) {
    return remoteCommandRepository.findById(query.commandId())
        .filter(command -> isVisibleTo(command, query.username()));
  }

  private boolean isVisibleTo(RemoteCommand command, String username) {
    var technicianId = deviceExternalOwnerService.fetchTechnicianIdByUsername(username);
    if (technicianId.isPresent()) {
      return command.getIssuer() == RemoteCommandIssuer.TECHNICIAN
          && command.getIssuerProfileId().equals(technicianId.get());
    }
    return deviceExternalOwnerService.fetchOwnerIdByUsername(username)
        .map(ownerId -> externalAssetManagementService.existsEquipmentForOwner(command.getEquipmentId(), ownerId))
        .orElse(false);
  }
}
