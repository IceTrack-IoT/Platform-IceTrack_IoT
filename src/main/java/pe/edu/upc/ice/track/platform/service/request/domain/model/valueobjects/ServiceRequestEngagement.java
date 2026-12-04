package pe.edu.upc.ice.track.platform.service.request.domain.model.valueobjects;

import java.time.Instant;
import java.util.Objects;

/**
 * One request a technician worked on: whose it is, where and when it was raised and how it stands.
 *
 * <p>Read in bulk to tell which owners a technician has worked with, without loading the requests'
 * history nor their intervention.</p>
 *
 * @param ownerId     the owner who created the request; required
 * @param siteId      the site the request was raised for; required
 * @param status      the status the request holds; required
 * @param requestedAt when the request was raised; required
 */
public record ServiceRequestEngagement(OwnerId ownerId, Long siteId, ServiceStatus status, Instant requestedAt) {

  /**
   * Validates that every part is present.
   *
   * @throws NullPointerException when a part is missing
   */
  public ServiceRequestEngagement {
    Objects.requireNonNull(ownerId, "ownerId must not be null");
    Objects.requireNonNull(siteId, "siteId must not be null");
    Objects.requireNonNull(status, "status must not be null");
    Objects.requireNonNull(requestedAt, "requestedAt must not be null");
  }
}
