package pe.edu.upc.ice.track.platform.monitoring.infrastructure.persistence.jpa.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import pe.edu.upc.ice.track.platform.monitoring.domain.model.valueobjects.EdgeEventResult;
import pe.edu.upc.ice.track.platform.monitoring.domain.model.valueobjects.EdgeEventType;
import pe.edu.upc.ice.track.platform.shared.infrastructure.persistence.jpa.entities.AuditableAbstractPersistenceEntity;

import java.time.Instant;
import java.util.UUID;

/**
 * JPA persistence entity for a processed {@code EdgeEvent}, mapped to the {@code edge_events} table.
 *
 * <p>The unique index on {@code event_uid} is what settles two concurrent deliveries of the same
 * event: the second insert is rejected and its transaction, alert or maintenance window change
 * included, rolls back. {@code created_at} is when the cloud received the event.</p>
 */
@Getter
@Setter
@Entity
@Table(
    name = "edge_events",
    indexes = {
        @Index(name = "idx_edge_events_event_uid", columnList = "event_uid", unique = true),
        @Index(name = "idx_edge_events_equipment_id", columnList = "equipment_id")})
public class EdgeEventPersistenceEntity extends AuditableAbstractPersistenceEntity {

  @Column(name = "event_uid", nullable = false)
  private UUID eventUid;

  @Column(name = "device_id", nullable = false)
  private Long deviceId;

  @Column(name = "equipment_id", nullable = false)
  private Long equipmentId;

  @Enumerated(EnumType.STRING)
  @Column(name = "type", nullable = false, length = 40)
  private EdgeEventType type;

  @Column(name = "occurred_at", nullable = false)
  private Instant occurredAt;

  @Column(name = "temperature_celsius")
  private Double temperatureCelsius;

  @Column(name = "peak_temperature_celsius")
  private Double peakTemperatureCelsius;

  @Enumerated(EnumType.STRING)
  @Column(name = "result", nullable = false, length = 30)
  private EdgeEventResult result;

  @Column(name = "alert_id")
  private Long alertId;

  @Column(name = "maintenance_window_id")
  private Long maintenanceWindowId;

  /** Why a sensor fault was detected or cleared; null for other events. */
  @Column(name = "reason", length = 32)
  private String reason;

  /** How long the door was open; null for events without a duration. */
  @Column(name = "duration_seconds")
  private Integer durationSeconds;

  /** Whether presence was detected during the door opening; null when unavailable. */
  @Column(name = "presence_detected")
  private Boolean presenceDetected;

  /** Whether the door event happened during maintenance, as reported by the gateway. */
  @Column(name = "during_maintenance")
  private Boolean duringMaintenance;

  public EdgeEventPersistenceEntity() {
  }
}
