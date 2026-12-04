package pe.edu.upc.ice.track.platform.iam.infrastructure.persistence.jpa.adapters;

import org.springframework.stereotype.Repository;
import pe.edu.upc.ice.track.platform.iam.domain.model.entities.LegalConsent;
import pe.edu.upc.ice.track.platform.iam.domain.repositories.LegalConsentRepository;
import pe.edu.upc.ice.track.platform.iam.infrastructure.persistence.jpa.assemblers.LegalConsentPersistenceAssembler;
import pe.edu.upc.ice.track.platform.iam.infrastructure.persistence.jpa.repositories.LegalConsentPersistenceRepository;

import java.util.Optional;

/**
 * Repository adapter that bridges the IAM legal consent domain repository port with Spring Data JPA.
 */
@Repository
public class LegalConsentRepositoryImpl implements LegalConsentRepository {

  private final LegalConsentPersistenceRepository legalConsentPersistenceRepository;

  public LegalConsentRepositoryImpl(LegalConsentPersistenceRepository legalConsentPersistenceRepository) {
    this.legalConsentPersistenceRepository = legalConsentPersistenceRepository;
  }

  @Override
  public LegalConsent save(LegalConsent legalConsent) {
    var saved = legalConsentPersistenceRepository.save(
        LegalConsentPersistenceAssembler.toPersistenceFromDomain(legalConsent));
    return LegalConsentPersistenceAssembler.toDomainFromPersistence(saved);
  }

  @Override
  public Optional<LegalConsent> findByUserIdAndDocumentsVersion(Long userId, String documentsVersion) {
    if (userId == null || documentsVersion == null) return Optional.empty();
    return legalConsentPersistenceRepository.findFirstByUserIdAndDocumentsVersion(userId, documentsVersion)
        .map(LegalConsentPersistenceAssembler::toDomainFromPersistence);
  }
}
