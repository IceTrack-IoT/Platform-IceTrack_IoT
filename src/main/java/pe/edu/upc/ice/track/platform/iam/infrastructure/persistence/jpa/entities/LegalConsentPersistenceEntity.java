package pe.edu.upc.ice.track.platform.iam.infrastructure.persistence.jpa.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import pe.edu.upc.ice.track.platform.shared.infrastructure.persistence.jpa.entities.AuditableAbstractPersistenceEntity;

import java.time.Instant;

/**
 * JPA persistence entity for the legal consents of the IAM accounts. Rows are only inserted.
 */
@Entity
@Table(
    name = "legal_consents",
    indexes = @Index(name = "idx_legal_consents_user_id_version", columnList = "user_id, documents_version"))
@Getter
@Setter
@NoArgsConstructor
public class LegalConsentPersistenceEntity extends AuditableAbstractPersistenceEntity {

  /**
   * Identifier of the account that accepted. Mapped as a plain column: the user aggregate is
   * referenced by identity.
   */
  @Column(name = "user_id", nullable = false, updatable = false)
  private Long userId;

  /** Version of the legal documents accepted: the date they were published. */
  @Column(name = "documents_version", nullable = false, updatable = false, length = 20)
  private String documentsVersion;

  /** When they were accepted. */
  @Column(name = "accepted_at", nullable = false, updatable = false)
  private Instant acceptedAt;
}
