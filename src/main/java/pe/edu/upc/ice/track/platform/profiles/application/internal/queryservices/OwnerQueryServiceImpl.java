package pe.edu.upc.ice.track.platform.profiles.application.internal.queryservices;

import org.springframework.stereotype.Service;
import pe.edu.upc.ice.track.platform.profiles.application.internal.outboundservices.acl.ExternalAssetsService;
import pe.edu.upc.ice.track.platform.profiles.application.internal.outboundservices.acl.ExternalServiceRequestService;
import pe.edu.upc.ice.track.platform.profiles.application.queryservices.OwnerQueryService;
import pe.edu.upc.ice.track.platform.profiles.domain.model.aggregates.OwnerProfile;
import pe.edu.upc.ice.track.platform.profiles.domain.model.queries.GetAllOwnersQuery;
import pe.edu.upc.ice.track.platform.profiles.domain.model.queries.GetOwnerByIdQuery;
import pe.edu.upc.ice.track.platform.profiles.domain.model.queries.GetOwnerByUserIdQuery;
import pe.edu.upc.ice.track.platform.profiles.domain.model.queries.GetOwnerDirectoryQuery;
import pe.edu.upc.ice.track.platform.profiles.domain.model.readmodels.OwnerDirectoryEntry;
import pe.edu.upc.ice.track.platform.profiles.domain.model.readmodels.OwnerDirectoryPage;
import pe.edu.upc.ice.track.platform.profiles.domain.model.readmodels.OwnerRelationship;
import pe.edu.upc.ice.track.platform.profiles.domain.model.readmodels.WorkedSite;
import pe.edu.upc.ice.track.platform.profiles.domain.model.valueobjects.SearchTerm;
import pe.edu.upc.ice.track.platform.profiles.domain.repositories.OwnerProfileRepository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Application service that resolves owner read queries.
 */
@Service
public class OwnerQueryServiceImpl implements OwnerQueryService {
  private final OwnerProfileRepository ownerProfileRepository;
  private final ExternalServiceRequestService externalServiceRequestService;
  private final ExternalAssetsService externalAssetsService;

  /**
   * Creates the query service with its dependencies.
   *
   * @param ownerProfileRepository        owner profile repository port
   * @param externalServiceRequestService the Service Request Management ACL, telling whom a technician
   *                                      worked for
   * @param externalAssetsService         the Assets ACL, describing the sites a technician worked at
   */
  public OwnerQueryServiceImpl(OwnerProfileRepository ownerProfileRepository,
                               ExternalServiceRequestService externalServiceRequestService,
                               ExternalAssetsService externalAssetsService) {
    this.ownerProfileRepository = ownerProfileRepository;
    this.externalServiceRequestService = externalServiceRequestService;
    this.externalAssetsService = externalAssetsService;
  }

  // inherited javadoc
  @Override
  public Optional<OwnerProfile> handle(GetOwnerByIdQuery query) {
    return ownerProfileRepository.findById(query.ownerId());
  }

  // inherited javadoc
  @Override
  public Optional<OwnerProfile> handle(GetOwnerByUserIdQuery query) {
    return ownerProfileRepository.findByUserId(query.userId());
  }

  // inherited javadoc
  @Override
  public List<OwnerProfile> handle(GetAllOwnersQuery query) {
    return ownerProfileRepository.findAll();
  }

  /**
   * Answers one page of the owner directory a technician searches.
   *
   * <p>The owners the technician worked with are few, so they are read whole, searched by name and by
   * the name and address of the sites the technician worked at, and put first, the most recently
   * engaged first. The page then goes on with the other owners whose name matches the search, by name,
   * read from the database a run at a time. Without a search only the first group is listed, so the
   * directory cannot be walked whole. A site is only searched, and only shown, when the technician
   * worked there.</p>
   *
   * @param query the query naming the technician, the search and the requested page
   * @return the requested page, with the count of every owner matching the search
   */
  @Override
  public OwnerDirectoryPage handle(GetOwnerDirectoryQuery query) {
    var engagements = externalServiceRequestService.fetchEngagementsOfTechnician(query.technicianProfileId());
    var ownersWorkedWith = ownerProfileRepository
        .findByIds(engagements.stream().map(ExternalServiceRequestService.Engagement::ownerProfileId).toList())
        .stream()
        .collect(Collectors.toMap(OwnerProfile::getUserProfileId, Function.identity()));
    var sites = externalAssetsService.fetchWorkedSites(ownerBySite(engagements));
    var workedWith = engagements.stream()
        .filter(engagement -> ownersWorkedWith.containsKey(engagement.ownerProfileId()))
        .map(engagement -> new OwnerDirectoryEntry(
            ownersWorkedWith.get(engagement.ownerProfileId()), toRelationship(engagement, sites)))
        .filter(entry -> query.search() == null || isFoundIn(entry, query.search()))
        .toList();

    var offset = (long) query.page() * query.size();
    var content = new ArrayList<OwnerDirectoryEntry>();
    if (offset < workedWith.size()) {
      content.addAll(workedWith.subList((int) offset, (int) Math.min(offset + query.size(), workedWith.size())));
    }
    long total = workedWith.size();
    if (!query.workedWithOnly() && query.search() != null) {
      var others = ownerProfileRepository.findDirectoryPage(
          query.search(),
          ownersWorkedWith.keySet(),
          Math.max(0, offset - workedWith.size()),
          query.size() - content.size());
      others.content().forEach(owner -> content.add(new OwnerDirectoryEntry(owner, null)));
      total += others.totalElements();
    }
    return new OwnerDirectoryPage(content, query.page(), query.size(), total);
  }

  private static Map<Long, Long> ownerBySite(List<ExternalServiceRequestService.Engagement> engagements) {
    var ownerBySite = new HashMap<Long, Long>();
    engagements.forEach(engagement -> engagement.siteIds()
        .forEach(siteId -> ownerBySite.put(siteId, engagement.ownerProfileId())));
    return ownerBySite;
  }

  private static OwnerRelationship toRelationship(
      ExternalServiceRequestService.Engagement engagement, Map<Long, WorkedSite> sites) {
    return new OwnerRelationship(
        engagement.serviceRequestCount(),
        engagement.lastServiceRequestAt(),
        engagement.active(),
        engagement.siteIds().stream().map(sites::get).filter(Objects::nonNull).toList());
  }

  private static boolean isFoundIn(OwnerDirectoryEntry entry, SearchTerm search) {
    return search.isFoundIn(entry.profile().getFullName().getFullName())
        || entry.relationship().sites().stream()
            .anyMatch(site -> search.isFoundIn(site.name()) || search.isFoundIn(site.address()));
  }
}
