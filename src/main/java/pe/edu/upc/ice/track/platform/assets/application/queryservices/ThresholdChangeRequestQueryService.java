package pe.edu.upc.ice.track.platform.assets.application.queryservices;

import pe.edu.upc.ice.track.platform.assets.domain.model.aggregates.ThresholdChangeRequest;
import pe.edu.upc.ice.track.platform.assets.domain.model.queries.GetThresholdChangeRequestByIdQuery;
import pe.edu.upc.ice.track.platform.assets.domain.model.queries.GetThresholdChangeRequestDisplayDetailsQuery;
import pe.edu.upc.ice.track.platform.assets.domain.model.queries.ListThresholdChangeRequestsQuery;
import pe.edu.upc.ice.track.platform.assets.domain.model.valueobjects.ThresholdChangeRequestDisplayDetails;
import pe.edu.upc.ice.track.platform.assets.domain.model.valueobjects.ThresholdChangeRequestPage;

import java.util.Optional;

/**
 * Application service resolving the threshold change request read queries.
 */
public interface ThresholdChangeRequestQueryService {

  /**
   * Fetches one request the caller may read.
   *
   * @param query the query naming the request and the caller
   * @return the request, or empty when the caller cannot reach it
   */
  Optional<ThresholdChangeRequest> handle(GetThresholdChangeRequestByIdQuery query);

  /**
   * Lists one page of the requests the caller may read, newest first.
   *
   * @param query the query naming the caller, the filters and the page
   * @return the page, empty when the caller holds no profile
   */
  ThresholdChangeRequestPage handle(ListThresholdChangeRequestsQuery query);

  /**
   * Resolves the names a set of requests is shown with.
   *
   * @param query the requests, already scoped to the caller
   * @return the names
   */
  ThresholdChangeRequestDisplayDetails handle(GetThresholdChangeRequestDisplayDetailsQuery query);
}
