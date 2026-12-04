package pe.edu.upc.ice.track.platform.iam.domain.repositories;

import pe.edu.upc.ice.track.platform.iam.domain.model.entities.LegalConsent;

import java.util.Optional;

/**
 * Repository of the legal consents of the accounts. Consents are only added, never changed.
 */
public interface LegalConsentRepository {

  /**
   * Stores a new consent.
   *
   * @param legalConsent the consent, not yet persisted
   * @return the persisted consent, with its identity
   */
  LegalConsent save(LegalConsent legalConsent);

  /**
   * Finds the consent an account gave to a version of the legal documents.
   *
   * @param userId           the identifier of the account
   * @param documentsVersion the version
   * @return the consent, or empty when the account did not accept that version
   */
  Optional<LegalConsent> findByUserIdAndDocumentsVersion(Long userId, String documentsVersion);
}
