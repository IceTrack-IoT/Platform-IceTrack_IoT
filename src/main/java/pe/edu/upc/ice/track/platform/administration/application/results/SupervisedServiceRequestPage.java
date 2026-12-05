package pe.edu.upc.ice.track.platform.administration.application.results;

import java.util.List;

/**
 * One page of the platform's requests.
 *
 * @param content       the requests of the page, newest first
 * @param page          the zero-based page index
 * @param size          the page size asked for
 * @param totalElements the requests matching across every page
 */
public record SupervisedServiceRequestPage(
    List<SupervisedServiceRequest> content, int page, int size, long totalElements) {
}
