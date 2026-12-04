package pe.edu.upc.ice.track.platform.profiles.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * Outbound REST resource wrapping one page of the owner directory a technician searches.
 *
 * <p>Same shape as the paged technician directory, so a client walks them the same way.</p>
 *
 * @param content       the owners of this page
 * @param page          zero-based index of this page
 * @param size          maximum number of owners a page may hold
 * @param totalElements total number of owners matching the search, across every page
 * @param totalPages    number of pages the matching owners span
 */
@Schema(
    name = "PagedOwnerDirectoryResponse",
    description = "One page of the owner directory",
    example = "{\"content\": [], \"page\": 0, \"size\": 20, \"total_elements\": 0, \"total_pages\": 1}")
public record PagedOwnerDirectoryResource(
    @Schema(description = "Owners of this page")
    List<OwnerDirectoryEntryResource> content,

    @Schema(description = "Zero-based index of this page", example = "0")
    int page,

    @Schema(description = "Maximum number of owners a page may hold", example = "20")
    int size,

    @Schema(description = "Total number of owners matching the search", example = "0")
    long totalElements,

    @Schema(description = "Number of pages the matching owners span; at least 1", example = "1")
    int totalPages
) {
}
