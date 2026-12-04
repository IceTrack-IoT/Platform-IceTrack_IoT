package pe.edu.upc.ice.track.platform.assets.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;
import pe.edu.upc.ice.track.platform.assets.domain.model.valueobjects.ThresholdChangeRequestStatus;

/**
 * REST representation of the status of a threshold change request.
 */
@Schema(
    name = "ThresholdChangeRequestStatus",
    description = "Status of a threshold change request. Every status but PENDING is final",
    example = "PENDING")
public enum ThresholdChangeRequestStatusResource {

  PENDING,
  APPROVED,
  REJECTED,
  CANCELED,
  SUPERSEDED;

  /**
   * Translates this REST constant into its domain counterpart.
   *
   * @return the domain status
   */
  public ThresholdChangeRequestStatus toDomain() {
    return ThresholdChangeRequestStatus.valueOf(name());
  }

  /**
   * Translates a domain status into this REST constant.
   *
   * @param status the domain status; required
   * @return the matching REST constant
   */
  public static ThresholdChangeRequestStatusResource fromDomain(ThresholdChangeRequestStatus status) {
    return valueOf(status.name());
  }
}
