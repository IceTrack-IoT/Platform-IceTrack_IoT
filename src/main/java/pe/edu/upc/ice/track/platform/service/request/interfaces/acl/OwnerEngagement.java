package pe.edu.upc.ice.track.platform.service.request.interfaces.acl;

import java.time.Instant;
import java.util.List;

/**
 * Published summary of the work a technician did or is doing for one owner, returned by
 * {@link ServiceRequestContextFacade#fetchOwnerEngagementsOfTechnician}.
 *
 * <p>Part of the published language of the {@code service.request} context: plain values only. Only
 * the requests that make a technician and an owner work together count: those still assigned
 * ({@code PENDING} with a technician, {@code ACCEPTED}, {@code IN_PROGRESS}) and those
 * {@code COMPLETED}. A rejected or canceled request does not.</p>
 *
 * @param ownerProfileId       identifier of the owner profile
 * @param serviceRequestCount  how many of the owner's requests count
 * @param lastServiceRequestAt when the most recent of them was raised
 * @param active               whether one of them is still assigned to the technician
 * @param siteIds              the distinct sites those requests were raised for, in no particular order
 */
public record OwnerEngagement(
    Long ownerProfileId,
    long serviceRequestCount,
    Instant lastServiceRequestAt,
    boolean active,
    List<Long> siteIds) {

  /**
   * Copies the site list so the summary cannot change afterwards.
   */
  public OwnerEngagement {
    siteIds = siteIds == null ? List.of() : List.copyOf(siteIds);
  }
}
