package pe.edu.upc.ice.track.platform.assets.domain.model.queries;

import pe.edu.upc.ice.track.platform.assets.domain.model.aggregates.ThresholdChangeRequest;

import java.util.List;

/**
 * Query to resolve the names a set of threshold change requests is shown with.
 *
 * <p>It carries requests, not identifiers, on purpose: they were already scoped to the caller by the
 * operation that produced them, so this query cannot be used to name anything the caller does not
 * reach.</p>
 *
 * @param requests the requests; {@code null} means none
 */
public record GetThresholdChangeRequestDisplayDetailsQuery(List<ThresholdChangeRequest> requests) {

  /** Normalizes a missing list to an empty, immutable one. */
  public GetThresholdChangeRequestDisplayDetailsQuery {
    requests = requests == null ? List.of() : List.copyOf(requests);
  }
}
