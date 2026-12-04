package pe.edu.upc.ice.track.platform.profiles.interfaces.rest.transform;

import pe.edu.upc.ice.track.platform.profiles.domain.model.readmodels.OwnerDirectoryEntry;
import pe.edu.upc.ice.track.platform.profiles.domain.model.readmodels.OwnerDirectoryPage;
import pe.edu.upc.ice.track.platform.profiles.domain.model.readmodels.WorkedSite;
import pe.edu.upc.ice.track.platform.profiles.interfaces.rest.resources.OwnerDirectoryEntryResource;
import pe.edu.upc.ice.track.platform.profiles.interfaces.rest.resources.PagedOwnerDirectoryResource;
import pe.edu.upc.ice.track.platform.profiles.interfaces.rest.resources.WorkedSiteResource;

import java.util.List;

/**
 * Assembler building the owner directory resources a technician reads.
 *
 * <p>The contact channels are only copied for an owner the technician worked with, and the address
 * and the RUC are never read here, so they cannot leak into the directory.</p>
 */
public final class OwnerDirectoryResourceFromPageAssembler {

  private OwnerDirectoryResourceFromPageAssembler() {
  }

  /**
   * @param page the page to convert
   * @return the {@link PagedOwnerDirectoryResource} resource
   */
  public static PagedOwnerDirectoryResource toPagedResourceFromPage(OwnerDirectoryPage page) {
    return new PagedOwnerDirectoryResource(
        page.content().stream().map(OwnerDirectoryResourceFromPageAssembler::toResourceFromEntry).toList(),
        page.page(),
        page.size(),
        page.totalElements(),
        page.totalPages());
  }

  /**
   * @param entry one owner of the directory
   * @return its resource: with contact channels, sites and requests when the technician worked for the
   *         owner, with the name only otherwise
   */
  public static OwnerDirectoryEntryResource toResourceFromEntry(OwnerDirectoryEntry entry) {
    var owner = entry.profile();
    return entry.findRelationship()
        .map(relationship -> new OwnerDirectoryEntryResource(
            owner.getUserProfileId(),
            owner.getFullName().getFullName(),
            true,
            owner.getEmail().getAddress(),
            owner.getPhone().getFullNumber(),
            relationship.sites().stream().map(OwnerDirectoryResourceFromPageAssembler::toResourceFromSite).toList(),
            relationship.serviceRequestCount(),
            relationship.lastServiceRequestAt(),
            relationship.active()))
        .orElseGet(() -> new OwnerDirectoryEntryResource(
            owner.getUserProfileId(),
            owner.getFullName().getFullName(),
            false,
            null,
            null,
            List.of(),
            0,
            null,
            false));
  }

  private static WorkedSiteResource toResourceFromSite(WorkedSite site) {
    return new WorkedSiteResource(site.siteId(), site.name(), site.address(), site.latitude(), site.longitude());
  }
}
