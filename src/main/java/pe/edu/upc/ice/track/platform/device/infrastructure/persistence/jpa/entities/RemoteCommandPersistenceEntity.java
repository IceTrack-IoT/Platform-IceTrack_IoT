package pe.edu.upc.ice.track.platform.device.infrastructure.persistence.jpa.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import pe.edu.upc.ice.track.platform.device.domain.model.valueobjects.RemoteCommandIssuer;
import pe.edu.upc.ice.track.platform.device.domain.model.valueobjects.RemoteCommandStatus;
import pe.edu.upc.ice.track.platform.device.domain.model.valueobjects.RemoteCommandType;
import pe.edu.upc.ice.track.platform.shared.infrastructure.persistence.jpa.entities.AuditableAbstractPersistenceEntity;

import java.time.Instant;
import java.util.UUID;

/**
 * JPA representation of the RemoteCommand aggregate.
 *
 * <p>The gateway polls by board and status every few seconds, hence the index on both. The resulting
 * state columns stay {@code NULL} until the gateway answers.</p>
 */
@Getter
@Setter
@Entity
@Table(
    name = "remote_device_commands",
    indexes = {
        @Index(name = "idx_remote_device_commands_uid", columnList = "command_uid", unique = true),
        @Index(name = "idx_remote_device_commands_device_status", columnList = "device_id, status")})
public class RemoteCommandPersistenceEntity extends AuditableAbstractPersistenceEntity {

  @Column(name = "command_uid", nullable = false, updatable = false)
  private UUID commandUid;

  @Column(name = "device_id", nullable = false, updatable = false)
  private Long deviceId;

  @Column(name = "equipment_id", nullable = false, updatable = false)
  private Long equipmentId;

  @Enumerated(EnumType.STRING)
  @Column(name = "command_type", nullable = false, updatable = false, length = 32)
  private RemoteCommandType type;

  @Column(name = "active", updatable = false)
  private Boolean active;

  @Enumerated(EnumType.STRING)
  @Column(name = "issuer", nullable = false, updatable = false, length = 16)
  private RemoteCommandIssuer issuer;

  @Column(name = "issuer_profile_id", nullable = false, updatable = false)
  private Long issuerProfileId;

  @Column(name = "service_request_id", updatable = false)
  private Long serviceRequestId;

  @Column(name = "requested_at", nullable = false, updatable = false)
  private Instant requestedAt;

  @Column(name = "expires_at", nullable = false, updatable = false)
  private Instant expiresAt;

  @Enumerated(EnumType.STRING)
  @Column(name = "status", nullable = false, length = 16)
  private RemoteCommandStatus status;

  @Column(name = "delivered_at")
  private Instant deliveredAt;

  @Column(name = "completed_at")
  private Instant completedAt;

  @Column(name = "detail", length = 160)
  private String detail;

  @Column(name = "result_alarm_active")
  private Boolean resultAlarmActive;

  @Column(name = "result_buzzer_muted")
  private Boolean resultBuzzerMuted;

  @Column(name = "result_maintenance_active")
  private Boolean resultMaintenanceActive;

  @Column(name = "result_maintenance_expires_at")
  private Instant resultMaintenanceExpiresAt;
}
