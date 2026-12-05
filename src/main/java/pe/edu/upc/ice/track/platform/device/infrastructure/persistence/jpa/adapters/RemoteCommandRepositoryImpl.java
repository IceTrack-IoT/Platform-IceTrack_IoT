package pe.edu.upc.ice.track.platform.device.infrastructure.persistence.jpa.adapters;

import org.springframework.stereotype.Repository;
import pe.edu.upc.ice.track.platform.device.domain.model.aggregates.RemoteCommand;
import pe.edu.upc.ice.track.platform.device.domain.model.valueobjects.RemoteCommandStatus;
import pe.edu.upc.ice.track.platform.device.domain.repositories.RemoteCommandRepository;
import pe.edu.upc.ice.track.platform.device.infrastructure.persistence.jpa.assemblers.RemoteCommandPersistenceAssembler;
import pe.edu.upc.ice.track.platform.device.infrastructure.persistence.jpa.repositories.RemoteCommandPersistenceRepository;

import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Adapter that implements the remote command repository port through Spring Data JPA. */
@Repository
public class RemoteCommandRepositoryImpl implements RemoteCommandRepository {

  private static final EnumSet<RemoteCommandStatus> OPEN_STATUSES =
      EnumSet.of(RemoteCommandStatus.PENDING, RemoteCommandStatus.DELIVERED);

  private final RemoteCommandPersistenceRepository remoteCommandPersistenceRepository;

  public RemoteCommandRepositoryImpl(RemoteCommandPersistenceRepository remoteCommandPersistenceRepository) {
    this.remoteCommandPersistenceRepository = remoteCommandPersistenceRepository;
  }

  @Override
  public RemoteCommand save(RemoteCommand command) {
    return RemoteCommandPersistenceAssembler.toDomainFromPersistence(
        remoteCommandPersistenceRepository.save(RemoteCommandPersistenceAssembler.toPersistenceFromDomain(command)));
  }

  @Override
  public Optional<RemoteCommand> findById(Long commandId) {
    if (commandId == null) {
      return Optional.empty();
    }
    return remoteCommandPersistenceRepository.findById(commandId)
        .map(RemoteCommandPersistenceAssembler::toDomainFromPersistence);
  }

  @Override
  public Optional<RemoteCommand> findByCommandUid(UUID commandUid) {
    if (commandUid == null) {
      return Optional.empty();
    }
    return remoteCommandPersistenceRepository.findByCommandUid(commandUid)
        .map(RemoteCommandPersistenceAssembler::toDomainFromPersistence);
  }

  @Override
  public List<RemoteCommand> findOpenByDeviceId(Long deviceId, Instant now) {
    return remoteCommandPersistenceRepository
        .findByDeviceIdAndStatusInAndExpiresAtAfterOrderByRequestedAtAscIdAsc(deviceId, OPEN_STATUSES, now)
        .stream()
        .map(RemoteCommandPersistenceAssembler::toDomainFromPersistence)
        .toList();
  }
}
