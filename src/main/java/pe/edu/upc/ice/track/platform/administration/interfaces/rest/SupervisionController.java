package pe.edu.upc.ice.track.platform.administration.interfaces.rest;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import pe.edu.upc.ice.track.platform.administration.application.queryservices.SupervisionQueryService;
import pe.edu.upc.ice.track.platform.administration.domain.model.queries.GetPlatformSummaryQuery;
import pe.edu.upc.ice.track.platform.administration.domain.model.queries.GetSupervisedAlertsQuery;
import pe.edu.upc.ice.track.platform.administration.domain.model.queries.GetSupervisedEquipmentQuery;
import pe.edu.upc.ice.track.platform.administration.domain.model.queries.GetSupervisedServiceRequestsQuery;
import pe.edu.upc.ice.track.platform.administration.interfaces.rest.resources.PagedSupervisedServiceRequestResource;
import pe.edu.upc.ice.track.platform.administration.interfaces.rest.resources.PlatformSummaryResource;
import pe.edu.upc.ice.track.platform.administration.interfaces.rest.resources.SupervisedAlertResource;
import pe.edu.upc.ice.track.platform.administration.interfaces.rest.resources.SupervisedEquipmentResource;
import pe.edu.upc.ice.track.platform.administration.interfaces.rest.transform.SupervisionResourceAssembler;
import pe.edu.upc.ice.track.platform.shared.application.result.ApplicationError;
import pe.edu.upc.ice.track.platform.shared.domain.model.valueobjects.RoleAuthorities;
import pe.edu.upc.ice.track.platform.shared.interfaces.rest.resources.ErrorResource;
import pe.edu.upc.ice.track.platform.shared.interfaces.rest.transform.ErrorResponseAssembler;

import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * REST controller of the administrator's read-only view of the whole platform: its counts, every unit,
 * every active alert and every request, whatever the owner. Only {@code ADMIN_ROLE} reaches it; the
 * administrator never changes an owner's operation from here.
 */
@RestController
@RequestMapping(value = "/api/v1/admin", produces = MediaType.APPLICATION_JSON_VALUE)
@PreAuthorize("hasAuthority('" + RoleAuthorities.ROLE_ADMIN + "')")
@Tag(name = "Administration", description = "Platform administrator endpoints")
public class SupervisionController {

  private final SupervisionQueryService supervisionQueryService;

  public SupervisionController(SupervisionQueryService supervisionQueryService) {
    this.supervisionQueryService = supervisionQueryService;
  }

  @GetMapping("/summary")
  @Operation(summary = "Counts of the whole platform",
      description = "Accounts, sites, units, boards, active alerts and requests of every owner. ADMIN_ROLE only.",
      security = @SecurityRequirement(name = "bearerAuth"))
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Counts",
          content = @Content(schema = @Schema(implementation = PlatformSummaryResource.class))),
      @ApiResponse(responseCode = "401", description = "Missing or invalid JWT"),
      @ApiResponse(responseCode = "403", description = "Caller is not the administrator")})
  public ResponseEntity<PlatformSummaryResource> getSummary() {
    return ResponseEntity.ok(SupervisionResourceAssembler.toResourceFromResult(
        supervisionQueryService.handle(new GetPlatformSummaryQuery())));
  }

  @GetMapping("/equipment")
  @Operation(summary = "Every unit of the platform",
      description = "Every unit by name, with its site, owner, last reading and active alerts. ADMIN_ROLE only.",
      security = @SecurityRequirement(name = "bearerAuth"))
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Units",
          content = @Content(array = @ArraySchema(schema = @Schema(implementation = SupervisedEquipmentResource.class)))),
      @ApiResponse(responseCode = "401", description = "Missing or invalid JWT"),
      @ApiResponse(responseCode = "403", description = "Caller is not the administrator")})
  public ResponseEntity<?> getEquipment(
      @Parameter(description = "Text in the unit, site or owner name") @RequestParam(required = false) String search) {
    return ResponseEntity.ok(supervisionQueryService.handle(new GetSupervisedEquipmentQuery(search)).stream()
        .map(SupervisionResourceAssembler::toResourceFromResult)
        .toList());
  }

  @GetMapping("/alerts")
  @Operation(summary = "Every active alert of the platform",
      description = "Every OPEN or ACKNOWLEDGED alert, most recently opened first, with its unit, site and owner. "
          + "ADMIN_ROLE only.",
      security = @SecurityRequirement(name = "bearerAuth"))
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Active alerts",
          content = @Content(array = @ArraySchema(schema = @Schema(implementation = SupervisedAlertResource.class)))),
      @ApiResponse(responseCode = "401", description = "Missing or invalid JWT"),
      @ApiResponse(responseCode = "403", description = "Caller is not the administrator")})
  public ResponseEntity<?> getAlerts() {
    return ResponseEntity.ok(supervisionQueryService.handle(new GetSupervisedAlertsQuery()).stream()
        .map(SupervisionResourceAssembler::toResourceFromResult)
        .toList());
  }

  @GetMapping("/service-requests")
  @Operation(summary = "Every request of the platform",
      description = "One page of every request, newest first, with its unit, owner and technician. ADMIN_ROLE only.",
      security = @SecurityRequirement(name = "bearerAuth"))
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Page of requests",
          content = @Content(schema = @Schema(implementation = PagedSupervisedServiceRequestResource.class))),
      @ApiResponse(responseCode = "400", description = "VALIDATION_ERROR - invalid page",
          content = @Content(schema = @Schema(implementation = ErrorResource.class))),
      @ApiResponse(responseCode = "401", description = "Missing or invalid JWT"),
      @ApiResponse(responseCode = "403", description = "Caller is not the administrator")})
  public ResponseEntity<?> getServiceRequests(
      @Parameter(description = "Statuses, comma-separated") @RequestParam(required = false) String status,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size) {
    var statuses = status == null ? java.util.Set.<String>of() : Arrays.stream(status.split(","))
        .map(String::strip).filter(value -> !value.isEmpty()).map(String::toUpperCase).collect(Collectors.toSet());
    final GetSupervisedServiceRequestsQuery query;
    try {
      query = new GetSupervisedServiceRequestsQuery(statuses, page, size);
    } catch (IllegalArgumentException e) {
      return ErrorResponseAssembler.toErrorResponseFromApplicationError(
          ApplicationError.validationError("query", e.getMessage()));
    }
    return ResponseEntity.ok(SupervisionResourceAssembler.toResourceFromResult(supervisionQueryService.handle(query)));
  }
}
