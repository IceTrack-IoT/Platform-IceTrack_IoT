package pe.edu.upc.ice.track.platform.profiles.domain.repositories;

import pe.edu.upc.ice.track.platform.profiles.domain.model.aggregates.OwnerProfile;
import pe.edu.upc.ice.track.platform.profiles.domain.model.readmodels.ProfileSlice;
import pe.edu.upc.ice.track.platform.profiles.domain.model.valueobjects.SearchTerm;
import pe.edu.upc.ice.track.platform.shared.domain.model.valueobjects.UserId;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Owner profile repository port.
 */
public interface OwnerProfileRepository {

  /**
   * Find an owner profile by its identifier.
   *
   * @param userProfileId the profile identifier
   * @return the owner profile, or empty when not found or when the profile belongs to another role
   */
  Optional<OwnerProfile> findById(Long userProfileId);

  /**
   * Find the owner profile bound to a platform account.
   *
   * @param userId the identifier of the account
   * @return the owner profile, or empty when not found
   */
  Optional<OwnerProfile> findByUserId(UserId userId);

  /**
   * Find all owner profiles.
   *
   * @return every owner profile
   */
  List<OwnerProfile> findAll();

  /**
   * Find the owner profiles carrying any of the given identifiers.
   *
   * @param userProfileIds the profile identifiers
   * @return the owners found, in no particular order; identifiers no owner carries are skipped
   */
  List<OwnerProfile> findByIds(Collection<Long> userProfileIds);

  /**
   * Find a run of the owner directory, by name.
   *
   * <p>The order - the name, then the identifier - is total, so consecutive runs never repeat nor skip
   * an owner.</p>
   *
   * @param search      term the owner's name must contain; {@code null} keeps every owner
   * @param excludedIds owners left out; may be empty
   * @param offset      how many matching owners to skip; not negative
   * @param limit       most owners to return; not negative
   * @return the owners of the run, with the number matching the search
   */
  ProfileSlice<OwnerProfile> findDirectoryPage(SearchTerm search, Collection<Long> excludedIds, long offset, int limit);

  /**
   * Save an owner profile.
   *
   * @param owner the owner profile to save
   * @return the saved owner profile
   */
  OwnerProfile save(OwnerProfile owner);
}
