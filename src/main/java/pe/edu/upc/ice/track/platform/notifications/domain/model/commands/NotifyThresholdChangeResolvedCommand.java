package pe.edu.upc.ice.track.platform.notifications.domain.model.commands;

/**
 * Command notifying a technician that its threshold change proposal was resolved by the owner.
 *
 * @param thresholdChangeRequestId the proposal; required
 * @param equipmentId              the unit; required
 * @param technicianProfileId      the technician who proposed it; required
 * @param minCelsius               the proposed lowest acceptable temperature, in Celsius; required
 * @param maxCelsius               the proposed highest acceptable temperature, in Celsius; required
 * @param outcome                  how it was resolved; required
 * @param rejectionReason          why the owner rejected it; required when {@code REJECTED}
 */
public record NotifyThresholdChangeResolvedCommand(
    Long thresholdChangeRequestId,
    Long equipmentId,
    Long technicianProfileId,
    Double minCelsius,
    Double maxCelsius,
    Outcome outcome,
    String rejectionReason) {

  /** The resolutions a technician is told about. */
  public enum Outcome {
    /** The owner approved the proposal and the threshold changed. */
    APPROVED,
    /** The owner rejected the proposal. */
    REJECTED,
    /** The owner changed the threshold directly. */
    SUPERSEDED
  }

  /**
   * Validates the command.
   *
   * @throws IllegalArgumentException when a required value is missing
   */
  public NotifyThresholdChangeResolvedCommand {
    if (thresholdChangeRequestId == null || equipmentId == null || technicianProfileId == null
        || minCelsius == null || maxCelsius == null || outcome == null) {
      throw new IllegalArgumentException("Every field of a threshold change resolution is required");
    }
    if (outcome == Outcome.REJECTED && (rejectionReason == null || rejectionReason.isBlank())) {
      throw new IllegalArgumentException("A rejected threshold change requires its reason");
    }
  }
}
