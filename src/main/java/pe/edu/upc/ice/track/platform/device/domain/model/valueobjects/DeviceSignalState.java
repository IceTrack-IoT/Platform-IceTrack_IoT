package pe.edu.upc.ice.track.platform.device.domain.model.valueobjects;

import java.time.Instant;

/**
 * What the edge gateway will tell the board after applying a remote command: the indication the board
 * shows from its next reading on.
 *
 * @param alarmActive          an excursion is open on the gateway
 * @param buzzerMuted          the excursion buzzer is silenced
 * @param maintenanceActive    a maintenance window is open
 * @param maintenanceExpiresAt when the open window closes by itself; {@code null} without a window
 */
public record DeviceSignalState(
    boolean alarmActive,
    boolean buzzerMuted,
    boolean maintenanceActive,
    Instant maintenanceExpiresAt) {

  /** Drops the expiration of a state without a maintenance window. */
  public DeviceSignalState {
    if (!maintenanceActive) {
      maintenanceExpiresAt = null;
    }
  }
}
