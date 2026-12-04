package pe.edu.upc.ice.track.platform.assets.interfaces.rest;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import pe.edu.upc.ice.track.platform.assets.application.commandservices.ThresholdChangeRequestCommandService;
import pe.edu.upc.ice.track.platform.assets.application.queryservices.ThresholdChangeRequestQueryService;
import pe.edu.upc.ice.track.platform.assets.domain.model.aggregates.ThresholdChangeRequest;
import pe.edu.upc.ice.track.platform.assets.domain.model.commands.ApproveThresholdChangeCommand;
import pe.edu.upc.ice.track.platform.assets.domain.model.commands.CancelThresholdChangeCommand;
import pe.edu.upc.ice.track.platform.assets.domain.model.commands.RejectThresholdChangeCommand;
import pe.edu.upc.ice.track.platform.assets.domain.model.queries.GetThresholdChangeRequestByIdQuery;
import pe.edu.upc.ice.track.platform.assets.domain.model.queries.GetThresholdChangeRequestDisplayDetailsQuery;
import pe.edu.upc.ice.track.platform.assets.domain.model.queries.ListThresholdChangeRequestsQuery;
import pe.edu.upc.ice.track.platform.assets.domain.model.valueobjects.ThresholdChangeRequestStatus;
import pe.edu.upc.ice.track.platform.assets.interfaces.rest.resources.PagedThresholdChangeRequestResource;
import pe.edu.upc.ice.track.platform.assets.interfaces.rest.resources.ProposeThresholdChangeResource;
import pe.edu.upc.ice.track.platform.assets.interfaces.rest.resources.RejectThresholdChangeResource;
import pe.edu.upc.ice.track.platform.assets.interfaces.rest.resources.ThresholdChangeRequestResource;
import pe.edu.upc.ice.track.platform.assets.interfaces.rest.resources.ThresholdChangeRequestStatusResource;
import pe.edu.upc.ice.track.platform.assets.interfaces.rest.transform.ProposeThresholdChangeCommandFromResourceAssembler;
import pe.edu.upc.ice.track.platform.assets.interfaces.rest.transform.ThresholdChangeRequestResourceFromEntityAssembler;
import pe.edu.upc.ice.track.platform.shared.application.result.ApplicationError;
import pe.edu.upc.ice.track.platform.shared.application.result.Result;
import pe.edu.upc.ice.track.platform.shared.domain.model.valueobjects.RoleAuthorities;
import pe.edu.upc.ice.track.platform.shared.interfaces.rest.resources.ErrorResource;
import pe.edu.upc.ice.track.platform.shared.interfaces.rest.transform.CallerRoleFromAuthenticationAssembler;
import pe.edu.upc.ice.track.platform.shared.interfaces.rest.transform.ErrorResponseAssembler;
import pe.edu.upc.ice.track.platform.shared.interfaces.rest.transform.ResponseEntityAssembler;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * REST controller exposing the threshold change requests: a technician proposes a new threshold for a
 * unit it is working on, and the owner of the unit decides.
 *
 * <p>Every action is scoped to the authenticated caller by the command and query services. A request of
 * another tenant is reported exactly like a request that does not exist.</p>
 */
@RestController
@RequestMapping(value = "/api/v1/assets", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Threshold Change Requests", description = "Technician proposals to change the threshold of a unit, decided by its owner")
public class ThresholdChangeRequestsController {

  private static final String REQUEST_RESOURCE = "Threshold_Change_Request";

  private final ThresholdChangeRequestCommandService commandService;
  private final ThresholdChangeRequestQueryService queryService;

  /**
   * Constructor
   *
   * @param commandService The {@link ThresholdChangeRequestCommandService} instance
   * @param queryService   The {@link ThresholdChangeRequestQueryService} instance
   */
  public ThresholdChangeRequestsController(
      ThresholdChangeRequestCommandService commandService, ThresholdChangeRequestQueryService queryService) {
    this.commandService = commandService;
    this.queryService = queryService;
  }

  /**
   * Proposes a new threshold for a unit the authenticated technician is working on.
   *
   * @param equipmentId    The unit identifier
   * @param resource       The {@link ProposeThresholdChangeResource} payload
   * @param authentication The authenticated principal, whose name identifies the caller
   * @return The pending {@link ThresholdChangeRequestResource}, with 201 Created
   */
  @PostMapping(value = "/equipments/{equipmentId}/threshold-change-requests", consumes = MediaType.APPLICATION_JSON_VALUE)
  @PreAuthorize("hasAuthority('" + RoleAuthorities.ROLE_TECHNICIAN + "')")
  @Operation(
      summary = "Propose a threshold change",
      description = "Proposes a new temperature band for a unit on which the calling technician has an ACCEPTED or "
          + "IN_PROGRESS service request. The threshold in force and config_version do not change until the owner "
          + "approves it. A unit has at most one PENDING request. The owner is notified.",
      security = @SecurityRequirement(name = "bearerAuth"))
  @ApiResponses(value = {
      @ApiResponse(
          responseCode = "201",
          description = "Proposal created, PENDING",
          content = @Content(schema = @Schema(implementation = ThresholdChangeRequestResource.class))),
      @ApiResponse(responseCode = "400", description = "VALIDATION_ERROR - a bound outside 0 to 30 °C, a minimum not below "
          + "the maximum, the threshold already in force, or a reason outside 10 to 500 characters",
          content = @Content(schema = @Schema(implementation = ErrorResource.class))),
      @ApiResponse(responseCode = "401", description = "Unauthorized - JWT token required or invalid"),
      @ApiResponse(responseCode = "403", description = "Forbidden - the authenticated account is not a technician"),
      @ApiResponse(responseCode = "404", description = "EQUIPMENT_NOT_FOUND - no such unit, or the caller has no ACCEPTED or "
          + "IN_PROGRESS service request on it",
          content = @Content(schema = @Schema(implementation = ErrorResource.class))),
      @ApiResponse(responseCode = "409", description = "THRESHOLD_CHANGE_REQUEST_CONFLICT - the unit already has a PENDING "
          + "request; DUPLICATE_RESOURCE_CONFLICT - another one was stored at the same time",
          content = @Content(schema = @Schema(implementation = ErrorResource.class)))
  })
  public ResponseEntity<?> proposeThresholdChange(
      @PathVariable
      @Parameter(description = "Equipment unique identifier", example = "10", required = true)
      Long equipmentId,
      @Valid @RequestBody ProposeThresholdChangeResource resource,
      Authentication authentication) {
    return toResponse(
        commandService.handle(ProposeThresholdChangeCommandFromResourceAssembler.toCommandFromResource(
            equipmentId, authentication.getName(), resource)),
        HttpStatus.CREATED);
  }

  /**
   * Lists one page of the threshold change requests the caller may read, newest first.
   *
   * @param status         Restrict to these statuses, comma-separated or repeated; optional
   * @param equipmentId    Restrict to one unit; optional
   * @param page           Zero-based page index; defaults to 0
   * @param size           Page size, from 1 to 100; defaults to 20
   * @param authentication The authenticated principal, whose name and role identify the caller
   * @return A {@link PagedThresholdChangeRequestResource}
   */
  @GetMapping("/threshold-change-requests")
  @PreAuthorize("hasAnyAuthority('" + RoleAuthorities.ROLE_OWNER + "', '" + RoleAuthorities.ROLE_TECHNICIAN + "')")
  @Operation(
      summary = "List threshold change requests",
      description = "An owner lists the requests made on its units; a technician lists the ones it made, even after "
          + "their service request ended. Always paged, newest first. Filters only narrow the caller's own "
          + "requests, so a unit of another owner yields an empty page.",
      security = @SecurityRequirement(name = "bearerAuth"))
  @ApiResponses(value = {
      @ApiResponse(
          responseCode = "200",
          description = "Requests found",
          content = @Content(schema = @Schema(implementation = PagedThresholdChangeRequestResource.class))),
      @ApiResponse(responseCode = "400", description = "VALIDATION_ERROR - unknown status, or a page size outside 1 to 100",
          content = @Content(schema = @Schema(implementation = ErrorResource.class))),
      @ApiResponse(responseCode = "401", description = "Unauthorized - JWT token required or invalid"),
      @ApiResponse(responseCode = "403", description = "Forbidden - the authenticated account is neither an owner nor a technician")
  })
  public ResponseEntity<PagedThresholdChangeRequestResource> listThresholdChangeRequests(
      @RequestParam(required = false)
      @Parameter(description = "Restrict to these statuses, comma-separated", example = "PENDING")
      List<ThresholdChangeRequestStatusResource> status,
      @RequestParam(name = "equipment_id", required = false)
      @Parameter(description = "Restrict to one unit", example = "10")
      Long equipmentId,
      @RequestParam(required = false)
      @Parameter(description = "Zero-based page index", example = "0")
      Integer page,
      @RequestParam(required = false)
      @Parameter(description = "Page size, from 1 to 100", example = "20")
      Integer size,
      Authentication authentication) {
    var requests = queryService.handle(new ListThresholdChangeRequestsQuery(
        authentication.getName(),
        CallerRoleFromAuthenticationAssembler.toCallerRoleFromAuthentication(authentication),
        toDomainStatuses(status),
        equipmentId,
        page,
        size));
    return ResponseEntity.ok(ThresholdChangeRequestResourceFromEntityAssembler.toPagedResourceFromPage(
        requests, queryService.handle(new GetThresholdChangeRequestDisplayDetailsQuery(requests.content()))));
  }

  /**
   * Fetches one threshold change request the caller may read.
   *
   * @param requestId      The request identifier
   * @param authentication The authenticated principal, whose name and role identify the caller
   * @return The {@link ThresholdChangeRequestResource}, or 404 when it is not reachable by the caller
   */
  @GetMapping("/threshold-change-requests/{requestId}")
  @PreAuthorize("hasAnyAuthority('" + RoleAuthorities.ROLE_OWNER + "', '" + RoleAuthorities.ROLE_TECHNICIAN + "')")
  @Operation(
      summary = "Get a threshold change request by ID",
      description = "Only the owner of the unit and the technician who made the proposal can read it.",
      security = @SecurityRequirement(name = "bearerAuth"))
  @ApiResponses(value = {
      @ApiResponse(
          responseCode = "200",
          description = "Request found",
          content = @Content(schema = @Schema(implementation = ThresholdChangeRequestResource.class))),
      @ApiResponse(responseCode = "401", description = "Unauthorized - JWT token required or invalid"),
      @ApiResponse(responseCode = "403", description = "Forbidden - the authenticated account is neither an owner nor a technician"),
      @ApiResponse(responseCode = "404", description = "THRESHOLD_CHANGE_REQUEST_NOT_FOUND - no such request is reachable by the caller",
          content = @Content(schema = @Schema(implementation = ErrorResource.class)))
  })
  public ResponseEntity<?> getThresholdChangeRequestById(
      @PathVariable
      @Parameter(description = "Threshold change request unique identifier", example = "15", required = true)
      Long requestId,
      Authentication authentication) {
    var request = queryService.handle(new GetThresholdChangeRequestByIdQuery(
        requestId,
        authentication.getName(),
        CallerRoleFromAuthenticationAssembler.toCallerRoleFromAuthentication(authentication)));
    if (request.isEmpty()) {
      return ErrorResponseAssembler.toErrorResponseFromApplicationError(
          ApplicationError.notFound(REQUEST_RESOURCE, String.valueOf(requestId)));
    }
    return ResponseEntity.ok(toResource(request.get()));
  }

  /**
   * Approves a pending request made on one of the authenticated owner's units.
   *
   * @param requestId      The request identifier
   * @param authentication The authenticated principal, whose name identifies the caller
   * @return The approved {@link ThresholdChangeRequestResource}
   */
  @PutMapping("/threshold-change-requests/{requestId}/approve")
  @PreAuthorize("hasAuthority('" + RoleAuthorities.ROLE_OWNER + "')")
  @Operation(
      summary = "Approve a threshold change request",
      description = "Applies the proposed band to the unit and increments its config_version, so the edge gateway "
          + "downloads it on its next poll. The technician is notified.",
      security = @SecurityRequirement(name = "bearerAuth"))
  @ApiResponses(value = {
      @ApiResponse(
          responseCode = "200",
          description = "Request approved and threshold applied",
          content = @Content(schema = @Schema(implementation = ThresholdChangeRequestResource.class))),
      @ApiResponse(responseCode = "401", description = "Unauthorized - JWT token required or invalid"),
      @ApiResponse(responseCode = "403", description = "Forbidden - the authenticated account is not an owner"),
      @ApiResponse(responseCode = "404", description = "THRESHOLD_CHANGE_REQUEST_NOT_FOUND - no such request is reachable by the caller",
          content = @Content(schema = @Schema(implementation = ErrorResource.class))),
      @ApiResponse(responseCode = "409", description = "INVALID_STATUS_TRANSITION - the request was already resolved; "
          + "CONCURRENT_MODIFICATION_CONFLICT - another decision was stored at the same time",
          content = @Content(schema = @Schema(implementation = ErrorResource.class)))
  })
  public ResponseEntity<?> approveThresholdChange(
      @PathVariable
      @Parameter(description = "Threshold change request unique identifier", example = "15", required = true)
      Long requestId,
      Authentication authentication) {
    return toResponse(
        commandService.handle(new ApproveThresholdChangeCommand(requestId, authentication.getName())), HttpStatus.OK);
  }

  /**
   * Rejects a pending request made on one of the authenticated owner's units.
   *
   * @param requestId      The request identifier
   * @param resource       The {@link RejectThresholdChangeResource} payload
   * @param authentication The authenticated principal, whose name identifies the caller
   * @return The rejected {@link ThresholdChangeRequestResource}
   */
  @PutMapping(value = "/threshold-change-requests/{requestId}/reject", consumes = MediaType.APPLICATION_JSON_VALUE)
  @PreAuthorize("hasAuthority('" + RoleAuthorities.ROLE_OWNER + "')")
  @Operation(
      summary = "Reject a threshold change request",
      description = "Rejects the proposal with a reason. The threshold in force does not change. The technician is notified.",
      security = @SecurityRequirement(name = "bearerAuth"))
  @ApiResponses(value = {
      @ApiResponse(
          responseCode = "200",
          description = "Request rejected",
          content = @Content(schema = @Schema(implementation = ThresholdChangeRequestResource.class))),
      @ApiResponse(responseCode = "400", description = "VALIDATION_ERROR - missing reason, or longer than 500 characters",
          content = @Content(schema = @Schema(implementation = ErrorResource.class))),
      @ApiResponse(responseCode = "401", description = "Unauthorized - JWT token required or invalid"),
      @ApiResponse(responseCode = "403", description = "Forbidden - the authenticated account is not an owner"),
      @ApiResponse(responseCode = "404", description = "THRESHOLD_CHANGE_REQUEST_NOT_FOUND - no such request is reachable by the caller",
          content = @Content(schema = @Schema(implementation = ErrorResource.class))),
      @ApiResponse(responseCode = "409", description = "INVALID_STATUS_TRANSITION - the request was already resolved; "
          + "CONCURRENT_MODIFICATION_CONFLICT - another decision was stored at the same time",
          content = @Content(schema = @Schema(implementation = ErrorResource.class)))
  })
  public ResponseEntity<?> rejectThresholdChange(
      @PathVariable
      @Parameter(description = "Threshold change request unique identifier", example = "15", required = true)
      Long requestId,
      @Valid @RequestBody RejectThresholdChangeResource resource,
      Authentication authentication) {
    return toResponse(
        commandService.handle(new RejectThresholdChangeCommand(
            requestId, authentication.getName(), resource.reason())),
        HttpStatus.OK);
  }

  /**
   * Withdraws a pending request the authenticated technician made.
   *
   * @param requestId      The request identifier
   * @param authentication The authenticated principal, whose name identifies the caller
   * @return The canceled {@link ThresholdChangeRequestResource}
   */
  @PutMapping("/threshold-change-requests/{requestId}/cancel")
  @PreAuthorize("hasAuthority('" + RoleAuthorities.ROLE_TECHNICIAN + "')")
  @Operation(
      summary = "Cancel a threshold change request",
      description = "Withdraws a proposal of the calling technician. The threshold in force does not change.",
      security = @SecurityRequirement(name = "bearerAuth"))
  @ApiResponses(value = {
      @ApiResponse(
          responseCode = "200",
          description = "Request canceled",
          content = @Content(schema = @Schema(implementation = ThresholdChangeRequestResource.class))),
      @ApiResponse(responseCode = "401", description = "Unauthorized - JWT token required or invalid"),
      @ApiResponse(responseCode = "403", description = "Forbidden - the authenticated account is not a technician"),
      @ApiResponse(responseCode = "404", description = "THRESHOLD_CHANGE_REQUEST_NOT_FOUND - no such request is reachable by the caller",
          content = @Content(schema = @Schema(implementation = ErrorResource.class))),
      @ApiResponse(responseCode = "409", description = "INVALID_STATUS_TRANSITION - the request was already resolved; "
          + "CONCURRENT_MODIFICATION_CONFLICT - another decision was stored at the same time",
          content = @Content(schema = @Schema(implementation = ErrorResource.class)))
  })
  public ResponseEntity<?> cancelThresholdChange(
      @PathVariable
      @Parameter(description = "Threshold change request unique identifier", example = "15", required = true)
      Long requestId,
      Authentication authentication) {
    return toResponse(
        commandService.handle(new CancelThresholdChangeCommand(requestId, authentication.getName())), HttpStatus.OK);
  }

  private ResponseEntity<?> toResponse(Result<ThresholdChangeRequest, ApplicationError> result, HttpStatus status) {
    return ResponseEntityAssembler.toResponseEntityFromResult(result, this::toResource, status);
  }

  private ThresholdChangeRequestResource toResource(ThresholdChangeRequest request) {
    return ThresholdChangeRequestResourceFromEntityAssembler.toResourceFromEntity(
        request, queryService.handle(new GetThresholdChangeRequestDisplayDetailsQuery(List.of(request))));
  }

  /**
   * Translates the status filter. An empty entry, as left by a trailing comma, is ignored.
   */
  private static Set<ThresholdChangeRequestStatus> toDomainStatuses(List<ThresholdChangeRequestStatusResource> statuses) {
    if (statuses == null) {
      return Set.of();
    }
    return statuses.stream()
        .filter(Objects::nonNull)
        .map(ThresholdChangeRequestStatusResource::toDomain)
        .collect(Collectors.toUnmodifiableSet());
  }
}
