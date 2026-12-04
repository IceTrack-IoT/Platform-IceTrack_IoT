package pe.edu.upc.ice.track.platform.assets.application.internal.commandservices;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.upc.ice.track.platform.assets.application.commandservices.ThresholdChangeRequestCommandService;
import pe.edu.upc.ice.track.platform.assets.application.internal.outboundservices.acl.AssetsExternalOwnerService;
import pe.edu.upc.ice.track.platform.assets.application.internal.outboundservices.acl.AssetsExternalServiceRequestService;
import pe.edu.upc.ice.track.platform.assets.domain.model.aggregates.Equipment;
import pe.edu.upc.ice.track.platform.assets.domain.model.aggregates.ThresholdChangeRequest;
import pe.edu.upc.ice.track.platform.assets.domain.model.commands.ApproveThresholdChangeCommand;
import pe.edu.upc.ice.track.platform.assets.domain.model.commands.CancelThresholdChangeCommand;
import pe.edu.upc.ice.track.platform.assets.domain.model.commands.ProposeThresholdChangeCommand;
import pe.edu.upc.ice.track.platform.assets.domain.model.commands.RejectThresholdChangeCommand;
import pe.edu.upc.ice.track.platform.assets.domain.model.valueobjects.TemperatureThreshold;
import pe.edu.upc.ice.track.platform.assets.domain.repositories.EquipmentRepository;
import pe.edu.upc.ice.track.platform.assets.domain.repositories.SiteRepository;
import pe.edu.upc.ice.track.platform.assets.domain.repositories.ThresholdChangeRequestRepository;
import pe.edu.upc.ice.track.platform.shared.application.result.ApplicationError;
import pe.edu.upc.ice.track.platform.shared.application.result.Result;

import java.time.Instant;

/**
 * Threshold Change Request Command Service Implementation.
 *
 * <p>A technician proposes only while it holds an accepted or in-progress service request on the unit,
 * and withdraws only its own proposals; only the owner of the unit decides. Whatever the caller cannot
 * reach is reported as missing, so identifiers of other tenants cannot be harvested.</p>
 *
 * <p>Every domain rule is checked before the first write, and persistence failures are left to
 * propagate, so a decision is stored whole or not at all: a concurrent decision surfaces as
 * {@code CONCURRENT_MODIFICATION_CONFLICT} and a concurrent proposal on the same unit as
 * {@code DUPLICATE_RESOURCE_CONFLICT}, both answered with 409.</p>
 */
@Service
@Slf4j
public class ThresholdChangeRequestCommandServiceImpl implements ThresholdChangeRequestCommandService {

  private static final String EQUIPMENT_RESOURCE = "Equipment";
  private static final String REQUEST_RESOURCE = "Threshold_Change_Request";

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
   *                                            and its ongoing work
   */
  public ThresholdChangeRequestCommandServiceImpl(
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
  @Transactional
  public Result<ThresholdChangeRequest, ApplicationError> handle(ProposeThresholdChangeCommand command) {
    var technicianId = assetsExternalServiceRequestService.fetchTechnicianIdByUsername(command.username());
    var serviceRequestId = technicianId.flatMap(id ->
        assetsExternalServiceRequestService.fetchOngoingServiceRequestId(id, command.equipmentId()));
    var equipment = serviceRequestId.flatMap(id -> equipmentRepository.findById(command.equipmentId()));
    if (equipment.isEmpty()) {
      return Result.failure(ApplicationError.notFound(EQUIPMENT_RESOURCE, String.valueOf(command.equipmentId())));
    }
    ThresholdChangeRequest request;
    try {
      request = ThresholdChangeRequest.propose(
          equipment.get(), technicianId.get(), serviceRequestId.get(),
          new TemperatureThreshold(command.minCelsius(), command.maxCelsius()), command.reason(), Instant.now());
    } catch (IllegalArgumentException e) {
      return Result.failure(ApplicationError.validationError(REQUEST_RESOURCE, e.getMessage()));
    }
    if (thresholdChangeRequestRepository.findPendingByEquipmentId(command.equipmentId()).isPresent()) {
      return Result.failure(ApplicationError.conflict(
          REQUEST_RESOURCE, "The equipment already has a threshold change request under review"));
    }
    var saved = thresholdChangeRequestRepository.save(request);
    log.info("Technician {} proposed threshold [{}, {}]C for equipment {} (request {})",
        saved.getTechnicianId(), command.minCelsius(), command.maxCelsius(), saved.getEquipmentId(), saved.getId());
    return Result.success(saved);
  }

  // inherited javadoc
  @Override
  @Transactional
  public Result<ThresholdChangeRequest, ApplicationError> handle(ApproveThresholdChangeCommand command) {
    return ownedRequest(command.thresholdChangeRequestId(), command.username()).flatMap(owned ->
        resolve(owned.request(), () -> owned.request().approve(Instant.now())).map(request -> {
          owned.equipment().changeThreshold(request.getProposedThreshold());
          equipmentRepository.save(owned.equipment());
          // The edge gateway only downloads the new band when the configuration version moved.
          var configVersion = equipmentRepository.incrementConfigVersion(request.getEquipmentId());
          var saved = thresholdChangeRequestRepository.save(request);
          log.info("Approved threshold change request {} on equipment {}; edge configuration version {}",
              saved.getId(), saved.getEquipmentId(), configVersion.orElse(null));
          return saved;
        }));
  }

  // inherited javadoc
  @Override
  @Transactional
  public Result<ThresholdChangeRequest, ApplicationError> handle(RejectThresholdChangeCommand command) {
    return ownedRequest(command.thresholdChangeRequestId(), command.username())
        .flatMap(owned -> resolve(
            owned.request(), () -> owned.request().reject(command.reason(), Instant.now())))
        .map(this::persistResolution);
  }

  // inherited javadoc
  @Override
  @Transactional
  public Result<ThresholdChangeRequest, ApplicationError> handle(CancelThresholdChangeCommand command) {
    var request = assetsExternalServiceRequestService.fetchTechnicianIdByUsername(command.username())
        .flatMap(technicianId -> thresholdChangeRequestRepository.findById(command.thresholdChangeRequestId())
            .filter(candidate -> candidate.wasRequestedBy(technicianId)));
    if (request.isEmpty()) {
      return Result.failure(notReachable(command.thresholdChangeRequestId()));
    }
    return resolve(request.get(), () -> request.get().cancel(Instant.now())).map(this::persistResolution);
  }

  private ThresholdChangeRequest persistResolution(ThresholdChangeRequest request) {
    var saved = thresholdChangeRequestRepository.save(request);
    log.info("Threshold change request {} on equipment {} is {}",
        saved.getId(), saved.getEquipmentId(), saved.getStatus());
    return saved;
  }

  /**
   * Runs a transition of a request, translating its domain failures.
   *
   * @param request    the request
   * @param transition the transition
   * @return the request; a 400 failure for an invalid value; or a 409 failure when it was already
   *         resolved
   */
  private static Result<ThresholdChangeRequest, ApplicationError> resolve(
      ThresholdChangeRequest request, Runnable transition) {
    try {
      transition.run();
      return Result.success(request);
    } catch (IllegalStateException e) {
      return Result.failure(new ApplicationError(
          "INVALID_STATUS_TRANSITION", "The threshold change request was already resolved", e.getMessage()));
    } catch (IllegalArgumentException e) {
      return Result.failure(ApplicationError.validationError(REQUEST_RESOURCE, e.getMessage()));
    }
  }

  /**
   * Loads a request, with its unit, that the caller may decide on: the site of the unit must belong to
   * the owner the caller's username resolves to.
   *
   * @param requestId the request identifier
   * @param username  username of the requesting caller
   * @return the request and its unit, or a 404 failure when the caller cannot reach it
   */
  private Result<OwnedRequest, ApplicationError> ownedRequest(Long requestId, String username) {
    var owned = assetsExternalOwnerService.fetchOwnerIdByUsername(username)
        .flatMap(ownerId -> thresholdChangeRequestRepository.findById(requestId)
            .flatMap(request -> equipmentRepository.findById(request.getEquipmentId())
                .filter(equipment -> siteRepository.findById(equipment.getSiteId())
                    .filter(site -> site.belongsTo(ownerId))
                    .isPresent())
                .map(equipment -> new OwnedRequest(request, equipment))));
    return owned.<Result<OwnedRequest, ApplicationError>>map(Result::success)
        .orElseGet(() -> Result.failure(notReachable(requestId)));
  }

  private static ApplicationError notReachable(Long requestId) {
    return ApplicationError.notFound(REQUEST_RESOURCE, String.valueOf(requestId));
  }

  /**
   * A request the caller may decide on, with the unit it is about.
   *
   * @param request   the request
   * @param equipment its unit
   */
  private record OwnedRequest(ThresholdChangeRequest request, Equipment equipment) {
  }
}
