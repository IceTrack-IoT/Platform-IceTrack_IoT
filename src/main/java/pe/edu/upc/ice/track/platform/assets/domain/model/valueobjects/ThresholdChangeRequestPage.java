package pe.edu.upc.ice.track.platform.assets.domain.model.valueobjects;

import pe.edu.upc.ice.track.platform.assets.domain.model.aggregates.ThresholdChangeRequest;

import java.util.List;

/**
 * One page of a threshold change request listing.
 *
 * @param content       the requests of this page, newest first
 * @param page          zero-based index of this page
 * @param size          maximum number of requests a page may hold
 * @param totalElements total number of matching requests across every page
 */
public record ThresholdChangeRequestPage(
    List<ThresholdChangeRequest> content, int page, int size, long totalElements) {

  /** Copies the content, so the page cannot change after it was built. */
  public ThresholdChangeRequestPage {
    content = List.copyOf(content);
  }

  /**
   * Computes the total number of pages.
   *
   * @return the page count, at least one so an empty listing still has a first page
   */
  public int totalPages() {
    return Math.max(1, (int) Math.ceil((double) totalElements / size));
  }
}
