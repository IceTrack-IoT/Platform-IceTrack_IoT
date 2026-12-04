package pe.edu.upc.ice.track.platform.notifications.domain.model.commands;

/**
 * Command notifying the owner of a unit that a technician proposed changing its threshold.
 *
 * @param thresholdChangeRequestId the proposal; required
 * @param equipmentId              the unit; required
 * @param technicianProfileId      the technician who proposes it; required
 * @param minCelsius               the proposed lowest acceptable temperature, in Celsius; required
 * @param maxCelsius               the proposed highest acceptable temperature, in Celsius; required
 * @param reason                   why the technician proposes it; required
 */
public record NotifyThresholdChangeRequestedCommand(
    Long thresholdChangeRequestId,
    Long equipmentId,
    Long technicianProfileId,
    Double minCelsius,
    Double maxCelsius,
    String reason) {

  /**
   * Validates the command.
   *
   * @throws IllegalArgumentException when a required value is missing
   */
  public NotifyThresholdChangeRequestedCommand {
    if (thresholdChangeRequestId == null || equipmentId == null || technicianProfileId == null
        || minCelsius == null || maxCelsius == null || reason == null || reason.isBlank()) {
      throw new IllegalArgumentException("Every field of a threshold change notification is required");
    }
  }
}
