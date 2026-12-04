package pe.edu.upc.ice.track.platform.iam.infrastructure.persistence.jpa.assemblers;

import pe.edu.upc.ice.track.platform.iam.domain.model.entities.LegalConsent;
import pe.edu.upc.ice.track.platform.iam.infrastructure.persistence.jpa.entities.LegalConsentPersistenceEntity;

/**
 * Static assembler between IAM legal consent domain and persistence representations.
 */
public final class LegalConsentPersistenceAssembler {

  private LegalConsentPersistenceAssembler() {
  }

  public static LegalConsent toDomainFromPersistence(LegalConsentPersistenceEntity entity) {
    if (entity == null) return null;
    return new LegalConsent(entity.getId(), entity.getUserId(), entity.getDocumentsVersion(), entity.getAcceptedAt());
  }

  public static LegalConsentPersistenceEntity toPersistenceFromDomain(LegalConsent legalConsent) {
    if (legalConsent == null) return null;
    var entity = new LegalConsentPersistenceEntity();
    entity.setUserId(legalConsent.getUserId());
    entity.setDocumentsVersion(legalConsent.getDocumentsVersion());
    entity.setAcceptedAt(legalConsent.getAcceptedAt());
    return entity;
  }
}
