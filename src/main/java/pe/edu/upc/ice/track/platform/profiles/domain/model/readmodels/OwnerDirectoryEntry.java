package pe.edu.upc.ice.track.platform.profiles.domain.model.readmodels;

import pe.edu.upc.ice.track.platform.profiles.domain.model.aggregates.OwnerProfile;

import java.util.Objects;
import java.util.Optional;

/**
 * One owner of the directory a technician searches, with the work the technician did for it.
 *
 * @param profile      the owner profile; required
 * @param relationship the work the technician did or is doing for the owner, or {@code null} when it
 *                     never worked for it
 */
public record OwnerDirectoryEntry(OwnerProfile profile, OwnerRelationship relationship) {

  /**
   * Validates that the profile is present.
   */
  public OwnerDirectoryEntry {
    Objects.requireNonNull(profile, "profile must not be null");
  }

  /**
   * @return {@code true} when the technician worked or is working for the owner
   */
  public boolean workedWith() {
    return relationship != null;
  }

  /**
   * @return the work the technician did for the owner, empty when it never worked for it
   */
  public Optional<OwnerRelationship> findRelationship() {
    return Optional.ofNullable(relationship);
  }
}
