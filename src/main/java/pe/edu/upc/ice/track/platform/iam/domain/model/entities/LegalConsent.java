package pe.edu.upc.ice.track.platform.iam.domain.model.entities;

import lombok.Getter;
import pe.edu.upc.ice.track.platform.iam.domain.model.valueobjects.LegalDocuments;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

/**
 * Legal consent domain entity: an account accepted one version of the legal documents at one instant.
 *
 * <p>Consents are only ever added, never changed or removed, so the history of what each account
 * accepted, and when, can be shown to the data protection authority. The account is referenced by
 * identity, since the {@code User} aggregate does not own its consents.</p>
 */
@Getter
public class LegalConsent {

  private final Long id;
  private final Long userId;
  private final String documentsVersion;
  private final Instant acceptedAt;

  /**
   * Reconstitutes a consent, typically from persistence. New consents are created through
   * {@link #accept}.
   *
   * @param id               the persistence identity, or {@code null} for a consent not yet persisted
   * @param userId           the identifier of the account that accepted; required
   * @param documentsVersion the version of the legal documents accepted; required
   * @param acceptedAt       when they were accepted; required
   */
  public LegalConsent(Long id, Long userId, String documentsVersion, Instant acceptedAt) {
    this.id = id;
    this.userId = Objects.requireNonNull(userId, "userId must not be null");
    this.documentsVersion = Objects.requireNonNull(documentsVersion, "documentsVersion must not be null");
    this.acceptedAt = Objects.requireNonNull(acceptedAt, "acceptedAt must not be null");
  }

  /**
   * Records that an account accepts the legal documents in force.
   *
   * @param userId          the identifier of the account; required
   * @param acceptedVersion the version the user was shown and accepted
   * @param now             the current instant; kept to the microsecond, the precision it is stored with
   * @return the new consent, not yet persisted
   * @throws IllegalStateException when the accepted version is not the one in force
   */
  public static LegalConsent accept(Long userId, String acceptedVersion, Instant now) {
    if (!LegalDocuments.isCurrent(acceptedVersion)) {
      throw new IllegalStateException(
          "The accepted legal documents version is not the current one, " + LegalDocuments.CURRENT_VERSION);
    }
    return new LegalConsent(null, userId, LegalDocuments.CURRENT_VERSION, now.truncatedTo(ChronoUnit.MICROS));
  }
}
