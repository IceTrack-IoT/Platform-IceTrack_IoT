package pe.edu.upc.ice.track.platform.profiles.domain.model.readmodels;

import java.util.List;

/**
 * One page of the owner directory a technician searches, with the metadata a client needs to walk the
 * rest of it.
 *
 * @param content       the owners of this page
 * @param page          zero-based index of this page
 * @param size          maximum number of owners a page may hold
 * @param totalElements total number of owners matching the search, across every page
 */
public record OwnerDirectoryPage(List<OwnerDirectoryEntry> content, int page, int size, long totalElements) {

  /**
   * Validates the page metadata.
   *
   * @throws IllegalArgumentException when the page index is negative, the size is not positive or
   *                                  the content is missing
   */
  public OwnerDirectoryPage {
    if (content == null) {
      throw new IllegalArgumentException("Page content must not be null");
    }
    if (page < 0) {
      throw new IllegalArgumentException("Page index must not be negative");
    }
    if (size <= 0) {
      throw new IllegalArgumentException("Page size must be a positive number of rows");
    }
    content = List.copyOf(content);
  }

  /**
   * Computes the total number of pages.
   *
   * @return the page count, at least one so an empty directory still has a first page
   */
  public int totalPages() {
    return Math.max(1, (int) Math.ceil((double) totalElements / size));
  }
}
