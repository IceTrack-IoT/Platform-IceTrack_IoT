package pe.edu.upc.ice.track.platform.profiles.domain.model.queries;

import pe.edu.upc.ice.track.platform.profiles.domain.model.valueobjects.SearchTerm;

/**
 * Query for one page of the owner directory a technician searches.
 *
 * <p>The owners the technician worked with come first, the most recently engaged first; the other
 * owners follow by name, and only when a search is given, so the directory cannot be walked whole
 * without typing. Always paged: a page size above {@link #MAX_PAGE_SIZE} is capped to it rather than
 * refused.</p>
 *
 * @param technicianProfileId the technician searching; required
 * @param search              term matched against the owner's name and, for owners the technician
 *                            worked with, against the name and address of the sites it worked at; may
 *                            be {@code null}
 * @param workedWithOnly      keep only the owners the technician worked with
 * @param page                zero-based page index; not negative
 * @param size                page size; at least one
 */
public record GetOwnerDirectoryQuery(
    Long technicianProfileId,
    SearchTerm search,
    boolean workedWithOnly,
    int page,
    int size) {

  /** Largest page a client is served. */
  public static final int MAX_PAGE_SIZE = 100;

  /**
   * Validates the technician and the paging values.
   *
   * @throws IllegalArgumentException when the technician is missing, the page index is negative or the
   *                                  page size is below one
   */
  public GetOwnerDirectoryQuery {
    if (technicianProfileId == null || technicianProfileId <= 0) {
      throw new IllegalArgumentException("Technician profile identifier must be a positive number");
    }
    if (page < 0) {
      throw new IllegalArgumentException("Parameter 'page' must not be negative");
    }
    if (size < 1) {
      throw new IllegalArgumentException("Parameter 'size' must be at least 1");
    }
    if (size > MAX_PAGE_SIZE) {
      size = MAX_PAGE_SIZE;
    }
  }
}
