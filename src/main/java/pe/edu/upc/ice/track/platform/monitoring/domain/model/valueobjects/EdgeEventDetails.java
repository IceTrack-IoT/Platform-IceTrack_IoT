package pe.edu.upc.ice.track.platform.monitoring.domain.model.valueobjects;

import java.util.Set;

/**
 * Context an edge gateway attaches to sensor fault and door events.
 *
 * @param reason            why a sensor fault was detected or cleared: {@code INVALID_READINGS} or
 *                          {@code FROZEN_VALUE}; {@code null} for other events
 * @param durationSeconds   how long the door was open, for a closing or an over-limit opening;
 *                          {@code null} otherwise
 * @param presenceDetected  whether the PIR detected presence during the door opening; {@code null}
 *                          when presence was unavailable, which is never read as nobody present
 * @param duringMaintenance whether the door event happened inside a maintenance window, by the
 *                          gateway's own state; {@code null} when not reported
 */
public record EdgeEventDetails(
    String reason,
    Integer durationSeconds,
    Boolean presenceDetected,
    Boolean duringMaintenance) {

  /** Reasons a gateway may give for a sensor fault. */
  public static final Set<String> SENSOR_FAULT_REASONS = Set.of("INVALID_READINGS", "FROZEN_VALUE");

  public EdgeEventDetails {
    if (reason != null && !SENSOR_FAULT_REASONS.contains(reason)) {
      throw new IllegalArgumentException("reason must be one of " + SENSOR_FAULT_REASONS);
    }
    if (durationSeconds != null && durationSeconds < 0) {
      throw new IllegalArgumentException("duration_seconds must not be negative");
    }
  }

  /**
   * Details of an event that carries none.
   *
   * @return details with every field {@code null}
   */
  public static EdgeEventDetails none() {
    return new EdgeEventDetails(null, null, null, null);
  }
}
