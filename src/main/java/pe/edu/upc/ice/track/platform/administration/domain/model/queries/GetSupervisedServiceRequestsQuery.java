package pe.edu.upc.ice.track.platform.administration.domain.model.queries;

import java.util.Set;

/**
 * Query for one page of every request of the platform, newest first, for the administrator.
 *
 * @param statuses restrict to these statuses; empty for every status
 * @param page     zero-based page index
 * @param size     requests per page, from 1 to 100
 */
public record GetSupervisedServiceRequestsQuery(Set<String> statuses, int page, int size) {

  /** Validates the page. */
  public GetSupervisedServiceRequestsQuery {
    statuses = statuses == null ? Set.of() : Set.copyOf(statuses);
    if (page < 0) {
      throw new IllegalArgumentException("Parameter 'page' must not be negative");
    }
    if (size < 1 || size > 100) {
      throw new IllegalArgumentException("Parameter 'size' must be between 1 and 100");
    }
  }
}
