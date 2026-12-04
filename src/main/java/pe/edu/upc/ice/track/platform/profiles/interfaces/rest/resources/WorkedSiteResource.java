package pe.edu.upc.ice.track.platform.profiles.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * A site of an owner where the calling technician worked, with what it needs to get there again.
 */
@Schema(
    name = "WorkedSiteResponse",
    description = "A site of the owner where the technician worked",
    example = "{\"site_id\": 3, \"name\": \"Main Store\", \"address\": \"Av. Primavera 123, Lima\", "
        + "\"latitude\": -12.1056, \"longitude\": -76.9718}")
public record WorkedSiteResource(
    @Schema(description = "Site unique identifier", example = "3")
    Long siteId,

    @Schema(description = "Site name", example = "Main Store")
    String name,

    @Schema(description = "Street address of the site", example = "Av. Primavera 123, Lima")
    String address,

    @Schema(description = "Latitude of the site; null while it is not located", example = "-12.1056", nullable = true)
    Double latitude,

    @Schema(description = "Longitude of the site; null while it is not located", example = "-76.9718", nullable = true)
    Double longitude
) {
}
