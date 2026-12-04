package pe.edu.upc.ice.track.platform.assets.application.internal.queryservices;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.upc.ice.track.platform.assets.application.internal.outboundservices.acl.AssetsExternalOwnerService;
import pe.edu.upc.ice.track.platform.assets.application.internal.outboundservices.acl.AssetsExternalServiceRequestService;
import pe.edu.upc.ice.track.platform.assets.application.queryservices.ThresholdChangeRequestQueryService;
import pe.edu.upc.ice.track.platform.assets.domain.model.aggregates.ThresholdChangeRequest;
import pe.edu.upc.ice.track.platform.assets.domain.model.queries.GetThresholdChangeRequestByIdQuery;
import pe.edu.upc.ice.track.platform.assets.domain.model.queries.GetThresholdChangeRequestDisplayDetailsQuery;
import pe.edu.upc.ice.track.platform.assets.domain.model.queries.ListThresholdChangeRequestsQuery;
import pe.edu.upc.ice.track.platform.assets.domain.model.valueobjects.ThresholdChangeRequestDisplayDetails;
import pe.edu.upc.ice.track.platform.assets.domain.model.valueobjects.ThresholdChangeRequestPage;
import pe.edu.upc.ice.track.platform.assets.domain.repositories.EquipmentRepository;
import pe.edu.upc.ice.track.platform.assets.domain.repositories.SiteRepository;
import pe.edu.upc.ice.track.platform.assets.domain.repositories.ThresholdChangeRequestRepository;
import pe.edu.upc.ice.track.platform.shared.domain.model.valueobjects.CallerRole;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Application service that resolves threshold change request read queries.
 *
 * <p>An owner reads the requests made on its units. A technician reads the ones it made, even after the
 * service request they were made under ended, so it can still learn the owner's decision.</p>
 */
@Service
public class ThresholdChangeRequestQueryServiceImpl implements ThresholdChangeRequestQueryService {

  private final ThresholdChangeRequestRepository thresholdChangeRequestRepository;
  private final EquipmentRepository equipmentRepository;
  private final SiteRepository siteRepository;
  private final AssetsExternalOwnerService assetsExternalOwnerService;
  private final AssetsExternalServiceRequestService assetsExternalServiceRequestService;

  /**
   * Constructor
   *
   * @param thresholdChangeRequestRepository    the request repository port
   * @param equipmentRepository                 the equipment repository port
   * @param siteRepository                      the site repository port, used to check ownership
   * @param assetsExternalOwnerService          the ACL service resolving the caller to its owner
   * @param assetsExternalServiceRequestService the ACL service resolving the caller to its technician
   */
  public ThresholdChangeRequestQueryServiceImpl(
      ThresholdChangeRequestRepository thresholdChangeRequestRepository,
      EquipmentRepository equipmentRepository,
      SiteRepository siteRepository,
      AssetsExternalOwnerService assetsExternalOwnerService,
      AssetsExternalServiceRequestService assetsExternalServiceRequestService) {
    this.thresholdChangeRequestRepository = thresholdChangeRequestRepository;
    this.equipmentRepository = equipmentRepository;
    this.siteRepository = siteRepository;
    this.assetsExternalOwnerService = assetsExternalOwnerService;
    this.assetsExternalServiceRequestService = assetsExternalServiceRequestService;
  }

  // inherited javadoc
  @Override
  @Transactional(readOnly = true)
  public Optional<ThresholdChangeRequest> handle(GetThresholdChangeRequestByIdQuery query) {
    if (query.callerRole() == CallerRole.TECHNICIAN) {
      return assetsExternalServiceRequestService.fetchTechnicianIdByUsername(query.username())
          .flatMap(technicianId -> thresholdChangeRequestRepository.findById(query.thresholdChangeRequestId())
              .filter(request -> request.wasRequestedBy(technicianId)));
    }
    return assetsExternalOwnerService.fetchOwnerIdByUsername(query.username())
        .flatMap(ownerId -> thresholdChangeRequestRepository.findById(query.thresholdChangeRequestId())
            .filter(request -> isEquipmentOwnedBy(request.getEquipmentId(), ownerId)));
  }

  // inherited javadoc
  @Override
  @Transactional(readOnly = true)
  public ThresholdChangeRequestPage handle(ListThresholdChangeRequestsQuery query) {
    var page = query.callerRole() == CallerRole.TECHNICIAN
        ? assetsExternalServiceRequestService.fetchTechnicianIdByUsername(query.username())
            .map(technicianId -> thresholdChangeRequestRepository.findPageByTechnicianId(
                technicianId, query.statuses(), query.equipmentId(), query.page(), query.size()))
        : assetsExternalOwnerService.fetchOwnerIdByUsername(query.username())
            .map(ownerId -> thresholdChangeRequestRepository.findPageByOwnerId(
                ownerId, query.statuses(), query.equipmentId(), query.page(), query.size()));
    return page.orElseGet(() -> new ThresholdChangeRequestPage(List.of(), query.page(), query.size(), 0));
  }

  // inherited javadoc
  @Override
  @Transactional(readOnly = true)
  public ThresholdChangeRequestDisplayDetails handle(GetThresholdChangeRequestDisplayDetailsQuery query) {
    if (query.requests().isEmpty()) {
      return new ThresholdChangeRequestDisplayDetails(null, null);
    }
    return new ThresholdChangeRequestDisplayDetails(
        equipmentRepository.findNamesByIds(query.requests().stream()
            .map(ThresholdChangeRequest::getEquipmentId)
            .collect(Collectors.toSet())),
        assetsExternalServiceRequestService.fetchTechnicianFullNames(query.requests().stream()
            .map(ThresholdChangeRequest::getTechnicianId)
            .collect(Collectors.toSet())));
  }

  private boolean isEquipmentOwnedBy(Long equipmentId, Long ownerId) {
    return equipmentRepository.findById(equipmentId)
        .flatMap(equipment -> siteRepository.findById(equipment.getSiteId()))
        .filter(site -> site.belongsTo(ownerId))
        .isPresent();
  }
}
