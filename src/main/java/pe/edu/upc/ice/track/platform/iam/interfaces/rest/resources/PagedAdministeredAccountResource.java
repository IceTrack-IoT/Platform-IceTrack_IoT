package pe.edu.upc.ice.track.platform.iam.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * Outbound REST resource wrapping one page of the administrator's account listing. Same shape as the
 * other paged listings.
 *
 * @param content       the accounts of this page
 * @param page          zero-based index of this page
 * @param size          maximum number of accounts a page may hold
 * @param totalElements total number of accounts matching the filters, across every page
 * @param totalPages    number of pages the matching accounts span
 */
@Schema(
    name = "PagedAdministeredAccountResponse",
    description = "One page of the accounts of the platform",
    example = "{\"content\": [], \"page\": 0, \"size\": 20, \"total_elements\": 0, \"total_pages\": 1}")
public record PagedAdministeredAccountResource(
    @Schema(description = "Accounts of this page, ordered by username")
    List<AdministeredAccountResource> content,
    @Schema(description = "Zero-based index of this page", example = "0")
    int page,
    @Schema(description = "Maximum number of accounts a page may hold", example = "20")
    int size,
    @Schema(description = "Total number of accounts matching the filters", example = "0")
    long totalElements,
    @Schema(description = "Number of pages the matching accounts span; at least 1", example = "1")
    int totalPages
) {
}
