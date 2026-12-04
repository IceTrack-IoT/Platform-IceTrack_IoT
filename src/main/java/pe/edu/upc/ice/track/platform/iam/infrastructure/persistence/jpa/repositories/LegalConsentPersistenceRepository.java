package pe.edu.upc.ice.track.platform.iam.infrastructure.persistence.jpa.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import pe.edu.upc.ice.track.platform.iam.infrastructure.persistence.jpa.entities.LegalConsentPersistenceEntity;

import java.util.Optional;

@Repository
public interface LegalConsentPersistenceRepository extends JpaRepository<LegalConsentPersistenceEntity, Long> {

  Optional<LegalConsentPersistenceEntity> findFirstByUserIdAndDocumentsVersion(Long userId, String documentsVersion);
}
