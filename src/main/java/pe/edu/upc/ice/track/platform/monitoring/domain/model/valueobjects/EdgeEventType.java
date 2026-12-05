package pe.edu.upc.ice.track.platform.monitoring.domain.model.valueobjects;

/**
 * Kind of event an edge gateway reports on {@code POST /api/v1/telemetry/events}.
 */
public enum EdgeEventType {

  /**
   * The temperature stayed outside the configured range for the policy's sustained duration. Opens
   * a CRITICAL thermal excursion alert unless one is already active, or a maintenance window covers
   * the instant it was detected at.
   */
  THERMAL_EXCURSION_DETECTED,

  /**
   * The temperature came back within range, by the hysteresis margin, for the sustained duration.
   * Resolves the active thermal excursion alert.
   */
  THERMAL_EXCURSION_NORMALIZED,

  /**
   * A maintenance window started on the gateway, from the mobile app or the hardware button. Opens
   * the unit's window, or takes over the active one when the app starts maintenance on a window the
   * button started.
   */
  MAINTENANCE_WINDOW_STARTED,

  /**
   * The gateway ended the unit's maintenance window, with a closure reason.
   */
  MAINTENANCE_WINDOW_ENDED,

  /**
   * The probe delivered invalid readings in a row ({@code INVALID_READINGS}) or a value frozen while
   * the rest of the reading changed ({@code FROZEN_VALUE}). Opens a WARNING sensor fault alert unless
   * one is already active.
   */
  SENSOR_FAULT_DETECTED,

  /**
   * The probe delivered valid readings again. Resolves the active sensor fault alert.
   */
  SENSOR_FAULT_CLEARED,

  /**
   * The light level showed the unit's door open. Recorded as context for later door events.
   */
  DOOR_OPENED,

  /**
   * The door stayed open longer than the configured limit. Opens a WARNING door alert unless one is
   * already active or the opening happened during maintenance.
   */
  DOOR_OPEN_LIMIT_EXCEEDED,

  /**
   * The door closed, with the opening duration. Resolves the active door alert.
   */
  DOOR_CLOSED,

  /**
   * A long press on the hardware button was rejected because the daily limit of button windows was
   * reached. Notifies the owner of the repeated use.
   */
  MAINTENANCE_BUTTON_LIMIT_REACHED,

  /**
   * The board stopped delivering readings to the gateway for the policy's offline window, while the
   * gateway itself still reaches the platform. Marks the unit offline and opens a WARNING
   * {@code DEVICE_OFFLINE} alert unless one is already active or a maintenance window covers the
   * instant. The board's next reading resolves the alert.
   */
  DEVICE_LINK_LOST
}
