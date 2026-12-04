package pe.edu.upc.ice.track.platform.profiles.application.internal.outboundservices.acl;

import org.springframework.stereotype.Service;
import pe.edu.upc.ice.track.platform.assets.interfaces.acl.AssetContextFacade;
import pe.edu.upc.ice.track.platform.assets.interfaces.acl.SiteSummary;
import pe.edu.upc.ice.track.platform.profiles.domain.model.readmodels.WorkedSite;

import java.util.Map;
import java.util.stream.Collectors;

/**
 * Outbound service through which the {@code profiles} bounded context reads how many sites and units
 * an owner has, for the session bootstrap, and describes the sites a technician worked at.
 *
 * <p>The only class in {@code profiles} that knows an {@code assets} context exists. It talks to it
 * exclusively through {@link AssetContextFacade}.</p>
 */
@Service
public class ExternalAssetsService {

  private final AssetContextFacade assetContextFacade;

  /**
   * Creates the outbound service.
   *
   * @param assetContextFacade the inbound ACL facade of the Assets bounded context
   */
  public ExternalAssetsService(AssetContextFacade assetContextFacade) {
    this.assetContextFacade = assetContextFacade;
  }

  /**
   * @param ownerProfileId identifier of the owner profile
   * @return how many sites the owner has, {@code 0} when none
   */
  public int countSites(Long ownerProfileId) {
    return assetContextFacade.countSitesByOwner(ownerProfileId);
  }

  /**
   * @param ownerProfileId identifier of the owner profile
   * @return how many units the owner has across its sites, {@code 0} when none
   */
  public long countEquipment(Long ownerProfileId) {
    return assetContextFacade.countEquipmentByOwner(ownerProfileId);
  }

  /**
   * Describes sites, keeping only those of the owners they are expected to belong to.
   *
   * @param ownerBySite the owner profile each site is expected to belong to, by site identifier
   * @return the sites found, by site identifier; a site of another owner is left out
   */
  public Map<Long, WorkedSite> fetchWorkedSites(Map<Long, Long> ownerBySite) {
    if (ownerBySite == null || ownerBySite.isEmpty()) {
      return Map.of();
    }
    return assetContextFacade.fetchSiteSummaries(ownerBySite.keySet()).stream()
        .filter(site -> site.ownerId() != null && site.ownerId().equals(ownerBySite.get(site.siteId())))
        .collect(Collectors.toMap(
            SiteSummary::siteId,
            site -> new WorkedSite(site.siteId(), site.name(), site.address(), site.latitude(), site.longitude())));
  }
}
