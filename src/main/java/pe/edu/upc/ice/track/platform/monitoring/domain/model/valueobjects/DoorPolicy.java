package pe.edu.upc.ice.track.platform.monitoring.domain.model.valueobjects;

/**
 * How the edge gateway turns the light level of a unit into door openings and when an opening
 * becomes a DOOR_OPEN alert.
 *
 * @param lightThresholdPercent light level, 1 to 100 %, above which the door counts as open
 * @param alertMinutes          minutes, 1 to 60, an opening may last before the alert opens
 * @param lightDebounceSeconds  seconds, 1 to 60, the light must stay above the threshold before an
 *                              opening is recorded
 */
public record DoorPolicy(int lightThresholdPercent, int alertMinutes, int lightDebounceSeconds) {

  /** Default light threshold, in percent. */
  public static final int DEFAULT_LIGHT_THRESHOLD_PERCENT = 30;

  /** Default open-door alert delay, in minutes. */
  public static final int DEFAULT_ALERT_MINUTES = 3;

  /** Default light debounce, in seconds. */
  public static final int DEFAULT_LIGHT_DEBOUNCE_SECONDS = 5;

  public DoorPolicy {
    if (lightThresholdPercent < 1 || lightThresholdPercent > 100) {
      throw new IllegalArgumentException("door_open_light_threshold_percent must be between 1 and 100");
    }
    if (alertMinutes < 1 || alertMinutes > 60) {
      throw new IllegalArgumentException("door_open_alert_minutes must be between 1 and 60");
    }
    if (lightDebounceSeconds < 1 || lightDebounceSeconds > 60) {
      throw new IllegalArgumentException("light_debounce_seconds must be between 1 and 60");
    }
  }

  /**
   * The door policy every unit uses until its owner changes it.
   *
   * @return the default policy
   */
  public static DoorPolicy platformDefault() {
    return new DoorPolicy(DEFAULT_LIGHT_THRESHOLD_PERCENT, DEFAULT_ALERT_MINUTES, DEFAULT_LIGHT_DEBOUNCE_SECONDS);
  }

  /**
   * Returns this policy with the given values replaced; a {@code null} keeps the current value.
   *
   * @param threshold the new light threshold, or {@code null}
   * @param minutes   the new alert delay, or {@code null}
   * @param debounce  the new light debounce, or {@code null}
   * @return the merged policy
   */
  public DoorPolicy merge(Integer threshold, Integer minutes, Integer debounce) {
    return new DoorPolicy(
        threshold == null ? lightThresholdPercent : threshold,
        minutes == null ? alertMinutes : minutes,
        debounce == null ? lightDebounceSeconds : debounce);
  }
}
