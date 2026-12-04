package pe.edu.upc.ice.track.platform.assets.domain.model.queries;

import pe.edu.upc.ice.track.platform.assets.domain.model.valueobjects.ThresholdChangeRequestStatus;
import pe.edu.upc.ice.track.platform.shared.domain.model.valueobjects.CallerRole;

import java.util.Set;

/**
 * Query to list one page of the threshold change requests the caller may read, newest first.
 *
 * <p>The scope is never a parameter: an owner lists the requests on its units and a technician the ones
 * it made, both resolved from the caller, so no filter can widen what the caller reaches.</p>
 *
 * @param username    username of the authenticated caller; required
 * @param callerRole  the role the caller acts in; {@code null} is treated as {@link CallerRole#OWNER}
 * @param statuses    restrict to these statuses; {@code null} or empty restricts nothing
 * @param equipmentId restrict to one unit; {@code null} restricts nothing
 * @param page        zero-based page index; {@code null} means the first page
 * @param size        page size, from 1 to {@link #MAX_PAGE_SIZE}; {@code null} means
 *                    {@link #DEFAULT_PAGE_SIZE}
 */
public record ListThresholdChangeRequestsQuery(
    String username,
    CallerRole callerRole,
    Set<ThresholdChangeRequestStatus> statuses,
    Long equipmentId,
    Integer page,
    Integer size) {

  /** Page size used when the client asks for none. */
  public static final int DEFAULT_PAGE_SIZE = 20;

  /** Largest page a client may ask for. */
  public static final int MAX_PAGE_SIZE = 100;

  /**
   * Applies the defaults and validates the paging values.
   *
   * @throws IllegalArgumentException when the page index is negative or the page size is outside
   *                                  {@code 1..MAX_PAGE_SIZE}
   */
  public ListThresholdChangeRequestsQuery {
    callerRole = callerRole == null ? CallerRole.OWNER : callerRole;
    statuses = statuses == null ? Set.of() : Set.copyOf(statuses);
    page = page == null ? 0 : page;
    size = size == null ? DEFAULT_PAGE_SIZE : size;
    if (page < 0) {
      throw new IllegalArgumentException("Page index must not be negative");
    }
    if (size < 1 || size > MAX_PAGE_SIZE) {
      throw new IllegalArgumentException("Page size must be between 1 and %d".formatted(MAX_PAGE_SIZE));
    }
  }
}
