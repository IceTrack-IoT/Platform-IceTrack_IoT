package pe.edu.upc.ice.track.platform.profiles.application.queryservices;

import pe.edu.upc.ice.track.platform.profiles.domain.model.aggregates.OwnerProfile;
import pe.edu.upc.ice.track.platform.profiles.domain.model.queries.GetAllOwnersQuery;
import pe.edu.upc.ice.track.platform.profiles.domain.model.queries.GetOwnerByIdQuery;
import pe.edu.upc.ice.track.platform.profiles.domain.model.queries.GetOwnerByUserIdQuery;
import pe.edu.upc.ice.track.platform.profiles.domain.model.queries.GetOwnerDirectoryQuery;
import pe.edu.upc.ice.track.platform.profiles.domain.model.readmodels.OwnerDirectoryPage;

import java.util.List;
import java.util.Optional;

/**
 * Owner Query Service
 */
public interface OwnerQueryService {

  /**
   * Handle Get Owner By Id Query.
   *
   * @param query the query
   * @return the owner profile, or empty when not found
   */
  Optional<OwnerProfile> handle(GetOwnerByIdQuery query);

  /**
   * Handle Get Owner By User Id Query.
   *
   * @param query the query
   * @return the owner profile, or empty when not found
   */
  Optional<OwnerProfile> handle(GetOwnerByUserIdQuery query);

  /**
   * Handle Get All Owners Query.
   *
   * @param query the query
   * @return every owner profile
   */
  List<OwnerProfile> handle(GetAllOwnersQuery query);

  /**
   * Handle Get Owner Directory Query.
   *
   * @param query the query naming the technician, the search and the requested page
   * @return one page of the owners the technician may find, those it worked with first, each with the
   *         work it did for them
   */
  OwnerDirectoryPage handle(GetOwnerDirectoryQuery query);
}
