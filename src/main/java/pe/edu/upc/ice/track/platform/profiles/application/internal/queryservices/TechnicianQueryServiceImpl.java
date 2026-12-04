package pe.edu.upc.ice.track.platform.profiles.application.internal.queryservices;

import org.springframework.stereotype.Service;
import pe.edu.upc.ice.track.platform.profiles.application.internal.outboundservices.acl.ExternalServiceRequestService;
import pe.edu.upc.ice.track.platform.profiles.application.queryservices.TechnicianQueryService;
import pe.edu.upc.ice.track.platform.profiles.domain.model.aggregates.TechnicianProfile;
import pe.edu.upc.ice.track.platform.profiles.domain.model.queries.GetAllTechniciansQuery;
import pe.edu.upc.ice.track.platform.profiles.domain.model.queries.GetPublicTechnicianDirectoryQuery;
import pe.edu.upc.ice.track.platform.profiles.domain.model.queries.GetTechnicianByIdQuery;
import pe.edu.upc.ice.track.platform.profiles.domain.model.queries.GetTechnicianByUserIdQuery;
import pe.edu.upc.ice.track.platform.profiles.domain.model.queries.GetTechnicianMetricsQuery;
import pe.edu.upc.ice.track.platform.profiles.domain.model.queries.GetTechniciansWhoServedOwnerQuery;
import pe.edu.upc.ice.track.platform.profiles.domain.model.readmodels.TechnicianDirectoryEntry;
import pe.edu.upc.ice.track.platform.profiles.domain.model.readmodels.TechnicianDirectoryPage;
import pe.edu.upc.ice.track.platform.profiles.domain.model.readmodels.TechnicianMetrics;
import pe.edu.upc.ice.track.platform.profiles.domain.model.valueobjects.TechnicianDirectoryCriteria;
import pe.edu.upc.ice.track.platform.profiles.domain.repositories.TechnicianMetricsRepository;
import pe.edu.upc.ice.track.platform.profiles.domain.repositories.TechnicianProfileRepository;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Application service that resolves technician read queries.
 */
@Service
public class TechnicianQueryServiceImpl implements TechnicianQueryService {
  private final TechnicianProfileRepository technicianProfileRepository;
  private final TechnicianMetricsRepository technicianMetricsRepository;
  private final ExternalServiceRequestService externalServiceRequestService;

  /**
   * Creates the query service with its repository dependencies.
   *
   * @param technicianProfileRepository   technician profile repository port
   * @param technicianMetricsRepository   technician metrics read model repository port
   * @param externalServiceRequestService the Service Request Management ACL, telling which technicians
   *                                      served an owner
   */
  public TechnicianQueryServiceImpl(TechnicianProfileRepository technicianProfileRepository,
                                    TechnicianMetricsRepository technicianMetricsRepository,
                                    ExternalServiceRequestService externalServiceRequestService) {
    this.technicianProfileRepository = technicianProfileRepository;
    this.technicianMetricsRepository = technicianMetricsRepository;
    this.externalServiceRequestService = externalServiceRequestService;
  }

  // inherited javadoc
  @Override
  public Optional<TechnicianMetrics> handle(GetTechnicianMetricsQuery query) {
    return technicianMetricsRepository.findByTechnicianProfileId(query.technicianId());
  }

  // inherited javadoc
  @Override
  public Optional<TechnicianProfile> handle(GetTechnicianByIdQuery query) {
    return technicianProfileRepository.findById(query.technicianId());
  }

  // inherited javadoc
  @Override
  public Optional<TechnicianProfile> handle(GetTechnicianByUserIdQuery query) {
    return technicianProfileRepository.findByUserId(query.userId());
  }

  // inherited javadoc
  @Override
  public List<TechnicianProfile> handle(GetAllTechniciansQuery query) {
    return technicianProfileRepository.findAll();
  }

  /**
   * Answers one page of the public technician directory.
   *
   * <p>The repository searches, filters, orders and pages the profiles in the database, joining the
   * metrics projection by identifier; the statistics of the page's technicians are then read in one
   * more query. Which technicians served the caller comes from Service Request Management, once per
   * read, to filter by it and to mark each entry.</p>
   *
   * @param query the query naming the filters, the order and the requested page
   * @return the requested page, with the count of every matching technician
   */
  @Override
  public TechnicianDirectoryPage handle(GetPublicTechnicianDirectoryQuery query) {
    var servedCaller = query.callerOwnerId() == null
        ? Set.<Long>of()
        : externalServiceRequestService.fetchTechnicianIdsWhoServed(query.callerOwnerId());
    var criteria = new TechnicianDirectoryCriteria(
        query.searchTerm(),
        query.speciality(),
        query.minRating(),
        query.servedMeOnly() ? servedCaller : null,
        query.sort());
    var slice = technicianProfileRepository.findDirectoryPage(
        criteria, (long) query.page() * query.size(), query.size());
    var metricsByTechnician = slice.content().isEmpty()
        ? Map.<Long, TechnicianMetrics>of()
        : technicianMetricsRepository
            .findByTechnicianProfileIds(slice.content().stream().map(TechnicianProfile::getUserProfileId).toList())
            .stream()
            .collect(Collectors.toMap(TechnicianMetrics::getTechnicianProfileId, Function.identity()));
    var content = slice.content().stream()
        .map(profile -> new TechnicianDirectoryEntry(
            profile,
            metricsByTechnician.get(profile.getUserProfileId()),
            servedCaller.contains(profile.getUserProfileId())))
        .toList();
    return new TechnicianDirectoryPage(content, query.page(), query.size(), slice.totalElements());
  }

  // inherited javadoc
  @Override
  public Set<Long> handle(GetTechniciansWhoServedOwnerQuery query) {
    return query.ownerProfileId() == null
        ? Set.of()
        : externalServiceRequestService.fetchTechnicianIdsWhoServed(query.ownerProfileId());
  }
}
