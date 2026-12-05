package pe.edu.upc.ice.track.platform.administration.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * One page of the platform's requests. Same shape as the other paged listings.
 *
 * @param content       the requests of this page
 * @param page          zero-based index of this page
 * @param size          maximum number of requests a page may hold
 * @param totalElements total number of requests matching, across every page
 * @param totalPages    number of pages the matching requests span
 */
@Schema(
    name = "PagedSupervisedServiceRequestResponse",
    description = "One page of the requests of the platform",
    example = "{\"content\": [], \"page\": 0, \"size\": 20, \"total_elements\": 0, \"total_pages\": 1}")
public record PagedSupervisedServiceRequestResource(
    @Schema(description = "Requests of this page, newest first") List<SupervisedServiceRequestResource> content,
    @Schema(description = "Zero-based index of this page", example = "0") int page,
    @Schema(description = "Maximum number of requests a page may hold", example = "20") int size,
    @Schema(description = "Total number of requests matching", example = "0") long totalElements,
    @Schema(description = "Number of pages the matching requests span; at least 1", example = "1") int totalPages) {
}
