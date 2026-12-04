package pe.edu.upc.ice.track.platform.profiles.domain.model.readmodels;

/**
 * A site of an owner where a technician worked, with what the technician needs to get there again.
 *
 * @param siteId    identifier of the site
 * @param name      name of the site
 * @param address   street address of the site
 * @param latitude  latitude of the site; {@code null} while it is not located
 * @param longitude longitude of the site; {@code null} while it is not located
 */
public record WorkedSite(Long siteId, String name, String address, Double latitude, Double longitude) {
}
