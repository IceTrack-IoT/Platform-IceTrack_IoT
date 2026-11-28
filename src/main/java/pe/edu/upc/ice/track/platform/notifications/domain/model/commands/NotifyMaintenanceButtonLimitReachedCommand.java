package pe.edu.upc.ice.track.platform.notifications.domain.model.commands;

import java.time.Instant;

/**
 * Command notifying the owner of a unit that its hardware button was pressed after the daily
 * allowance of button maintenance windows was used up.
 *
 * @param equipmentId the unit; required
 * @param occurredAt  when the gateway rejected the press; required
 */
public record NotifyMaintenanceButtonLimitReachedCommand(Long equipmentId, Instant occurredAt) {

  /**
   * Validates the command.
   *
   * @throws IllegalArgumentException when a required value is missing
   */
  public NotifyMaintenanceButtonLimitReachedCommand {
    if (equipmentId == null || occurredAt == null) {
      throw new IllegalArgumentException("equipmentId and occurredAt are required");
    }
  }
}
