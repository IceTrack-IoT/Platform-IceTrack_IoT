package pe.edu.upc.ice.track.platform.profiles.domain.model.readmodels;

import java.time.Instant;
import java.util.List;

/**
 * The work a technician did or is doing for an owner: requests still assigned to it, or completed by
 * it. A rejected or canceled request does not count.
 *
 * @param serviceRequestCount  how many of the owner's requests count
 * @param lastServiceRequestAt when the most recent of them was raised
 * @param active               whether one of them is still assigned to the technician
 * @param sites                the sites those requests were raised for, by name
 */
public record OwnerRelationship(
    long serviceRequestCount,
    Instant lastServiceRequestAt,
    boolean active,
    List<WorkedSite> sites) {

  /**
   * Copies the sites so the relationship cannot change afterwards.
   */
  public OwnerRelationship {
    sites = sites == null ? List.of() : List.copyOf(sites);
  }
}
