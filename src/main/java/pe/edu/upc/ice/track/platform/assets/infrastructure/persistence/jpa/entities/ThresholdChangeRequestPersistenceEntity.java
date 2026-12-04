package pe.edu.upc.ice.track.platform.assets.infrastructure.persistence.jpa.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.Setter;
import pe.edu.upc.ice.track.platform.assets.domain.model.valueobjects.ThresholdChangeRequestStatus;
import pe.edu.upc.ice.track.platform.shared.infrastructure.persistence.jpa.entities.AuditableAbstractPersistenceEntity;

import java.time.Instant;

/**
 * JPA persistence entity for a {@code ThresholdChangeRequest}, mapped to the
 * {@code threshold_change_requests} table.
 *
 * <p>The unique constraint on {@code pending_equipment_id} is what guarantees one pending request per
 * unit under concurrency: the column repeats the unit while the request is pending and is {@code NULL}
 * once it is resolved, and a unique constraint ignores {@code NULL}s.</p>
 */
@Getter
@Setter
@Entity
@Table(
    name = "threshold_change_requests",
    uniqueConstraints = @UniqueConstraint(
        name = "uk_threshold_change_requests_pending_equipment_id",
        columnNames = "pending_equipment_id"),
    indexes = {
        @Index(name = "idx_threshold_change_requests_equipment_id", columnList = "equipment_id"),
        @Index(name = "idx_threshold_change_requests_technician_id", columnList = "technician_id")})
public class ThresholdChangeRequestPersistenceEntity extends AuditableAbstractPersistenceEntity {

  @Column(name = "equipment_id", nullable = false, updatable = false)
  private Long equipmentId;

  /** The unit while the request is pending, {@code NULL} afterward; see the class documentation. */
  @Column(name = "pending_equipment_id")
  private Long pendingEquipmentId;

  @Column(name = "technician_id", nullable = false, updatable = false)
  private Long technicianId;

  @Column(name = "service_request_id", nullable = false, updatable = false)
  private Long serviceRequestId;

  @Column(name = "previous_min_celsius", nullable = false, updatable = false)
  private Double previousMinCelsius;

  @Column(name = "previous_max_celsius", nullable = false, updatable = false)
  private Double previousMaxCelsius;

  @Column(name = "proposed_min_celsius", nullable = false, updatable = false)
  private Double proposedMinCelsius;

  @Column(name = "proposed_max_celsius", nullable = false, updatable = false)
  private Double proposedMaxCelsius;

  @Column(name = "reason", nullable = false, updatable = false, length = 500)
  private String reason;

  @Enumerated(EnumType.STRING)
  @Column(name = "status", nullable = false, length = 20)
  private ThresholdChangeRequestStatus status;

  @Column(name = "requested_at", nullable = false, updatable = false)
  private Instant requestedAt;

  @Column(name = "resolved_at")
  private Instant resolvedAt;

  @Column(name = "rejection_reason", length = 500)
  private String rejectionReason;

  /** Optimistic lock: of two concurrent decisions, only the first is stored. */
  @Version
  @Column(name = "version", nullable = false)
  private Long version;

  public ThresholdChangeRequestPersistenceEntity() {
  }
}
