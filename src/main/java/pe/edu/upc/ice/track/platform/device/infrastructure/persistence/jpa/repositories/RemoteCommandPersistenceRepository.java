package pe.edu.upc.ice.track.platform.device.infrastructure.persistence.jpa.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import pe.edu.upc.ice.track.platform.device.domain.model.valueobjects.RemoteCommandStatus;
import pe.edu.upc.ice.track.platform.device.infrastructure.persistence.jpa.entities.RemoteCommandPersistenceEntity;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Spring Data repository for the remote command persistence entity. */
@Repository
public interface RemoteCommandPersistenceRepository extends JpaRepository<RemoteCommandPersistenceEntity, Long> {

  Optional<RemoteCommandPersistenceEntity> findByCommandUid(UUID commandUid);

  List<RemoteCommandPersistenceEntity> findByDeviceIdAndStatusInAndExpiresAtAfterOrderByRequestedAtAscIdAsc(
      Long deviceId, Collection<RemoteCommandStatus> statuses, Instant now);
}
