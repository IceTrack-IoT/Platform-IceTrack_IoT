package pe.edu.upc.ice.track.platform.assets.interfaces.acl;

/**
 * Published summary of a site, returned by {@link AssetContextFacade#fetchSiteSummaries}.
 *
 * <p>Part of the published language of the {@code assets} context: plain values only.</p>
 *
 * @param siteId    identifier of the site
 * @param ownerId   identifier of the owner profile the site belongs to
 * @param name      name of the site
 * @param address   street address of the site, as the owner wrote it
 * @param latitude  latitude of the site; {@code null} while the site is not located
 * @param longitude longitude of the site; {@code null} while the site is not located
 */
public record SiteSummary(Long siteId, Long ownerId, String name, String address, Double latitude, Double longitude) {
}
