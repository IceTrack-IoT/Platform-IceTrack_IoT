package pe.edu.upc.ice.track.platform.assets.infrastructure.persistence.jpa.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;
import pe.edu.upc.ice.track.platform.assets.infrastructure.persistence.jpa.entities.ThresholdChangeRequestPersistenceEntity;

import java.util.Optional;

/**
 * Spring Data repository for {@link ThresholdChangeRequestPersistenceEntity}.
 */
@Repository
public interface ThresholdChangeRequestPersistenceRepository
    extends JpaRepository<ThresholdChangeRequestPersistenceEntity, Long>,
    JpaSpecificationExecutor<ThresholdChangeRequestPersistenceEntity> {

  /**
   * Finds the pending request of a unit.
   *
   * @param pendingEquipmentId the unit identifier
   * @return the row, or empty when the unit has no pending request
   */
  Optional<ThresholdChangeRequestPersistenceEntity> findByPendingEquipmentId(Long pendingEquipmentId);
}
