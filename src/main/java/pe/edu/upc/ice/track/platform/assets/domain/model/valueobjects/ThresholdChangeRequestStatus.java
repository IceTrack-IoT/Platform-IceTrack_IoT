package pe.edu.upc.ice.track.platform.assets.domain.model.valueobjects;

/**
 * Status of a threshold change request.
 *
 * <p>A request starts {@link #PENDING} and is resolved once; every other status is final.</p>
 */
public enum ThresholdChangeRequestStatus {

  /** Waiting for the owner's decision; the threshold in force has not changed. */
  PENDING,

  /** The owner approved it, and the proposed band became the threshold of the unit. */
  APPROVED,

  /** The owner rejected it, stating why. */
  REJECTED,

  /** The technician who proposed it withdrew it. */
  CANCELED,

  /** The owner changed the threshold directly while it was pending. */
  SUPERSEDED
}
