package pe.edu.upc.ice.track.platform.iam.interfaces.rest;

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
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import pe.edu.upc.ice.track.platform.iam.application.commandservices.AccountAdministrationCommandService;
import pe.edu.upc.ice.track.platform.iam.application.queryservices.AccountAdministrationQueryService;
import pe.edu.upc.ice.track.platform.iam.domain.model.commands.ChangeAccountStatusCommand;
import pe.edu.upc.ice.track.platform.iam.domain.model.queries.GetAccountsQuery;
import pe.edu.upc.ice.track.platform.iam.domain.model.valueobjects.Roles;
import pe.edu.upc.ice.track.platform.iam.interfaces.rest.resources.AdministeredAccountResource;
import pe.edu.upc.ice.track.platform.iam.interfaces.rest.resources.ChangeAccountStatusResource;
import pe.edu.upc.ice.track.platform.iam.interfaces.rest.resources.PagedAdministeredAccountResource;
import pe.edu.upc.ice.track.platform.iam.interfaces.rest.transform.AdministeredAccountResourceFromResultAssembler;
import pe.edu.upc.ice.track.platform.shared.application.result.ApplicationError;
import pe.edu.upc.ice.track.platform.shared.domain.model.valueobjects.RoleAuthorities;
import pe.edu.upc.ice.track.platform.shared.interfaces.rest.resources.ErrorResource;
import pe.edu.upc.ice.track.platform.shared.interfaces.rest.transform.ErrorResponseAssembler;
import pe.edu.upc.ice.track.platform.shared.interfaces.rest.transform.ResponseEntityAssembler;

/**
 * REST controller through which the platform administrator supervises the accounts: every owner and
 * technician, and whether they may sign in. Only {@code ADMIN_ROLE} reaches it.
 */
@RestController
@RequestMapping(value = "/api/v1/admin/accounts", produces = MediaType.APPLICATION_JSON_VALUE)
@PreAuthorize("hasAuthority('" + RoleAuthorities.ROLE_ADMIN + "')")
@Tag(name = "Administration", description = "Platform administrator endpoints")
public class AdminAccountsController {

  private final AccountAdministrationQueryService accountAdministrationQueryService;
  private final AccountAdministrationCommandService accountAdministrationCommandService;

  public AdminAccountsController(
      AccountAdministrationQueryService accountAdministrationQueryService,
      AccountAdministrationCommandService accountAdministrationCommandService) {
    this.accountAdministrationQueryService = accountAdministrationQueryService;
    this.accountAdministrationCommandService = accountAdministrationCommandService;
  }

  /**
   * Lists the platform's accounts.
   *
   * @param role   restrict to one role, optional
   * @param status ACTIVE or SUSPENDED, optional
   * @param search text matched against the username, the name and the email, optional
   * @param page   zero-based page index
   * @param size   accounts per page, 1 to 100
   * @return 200 with the page
   */
  @GetMapping
  @Operation(
      summary = "List the accounts of the platform",
      description = "Every owner, technician and the administrator, by username, with the name and email of "
          + "their profile and whether they are suspended. Filters by role, status and text. ADMIN_ROLE only.",
      security = @SecurityRequirement(name = "bearerAuth"))
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Page of accounts",
          content = @Content(schema = @Schema(implementation = PagedAdministeredAccountResource.class))),
      @ApiResponse(responseCode = "400", description = "VALIDATION_ERROR - unknown role or status, or invalid page",
          content = @Content(schema = @Schema(implementation = ErrorResource.class))),
      @ApiResponse(responseCode = "401", description = "Missing or invalid JWT"),
      @ApiResponse(responseCode = "403", description = "Caller is not the administrator")})
  public ResponseEntity<?> listAccounts(
      @Parameter(description = "OWNER_ROLE, TECHNICIAN_ROLE or ADMIN_ROLE") @RequestParam(required = false) String role,
      @Parameter(description = "ACTIVE or SUSPENDED") @RequestParam(required = false) String status,
      @Parameter(description = "Text in the username, name or email") @RequestParam(required = false) String search,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size) {
    final GetAccountsQuery query;
    try {
      query = new GetAccountsQuery(role == null || role.isBlank() ? null : Roles.fromName(role),
          toDisabled(status), search, page, size);
    } catch (IllegalArgumentException e) {
      return ErrorResponseAssembler.toErrorResponseFromApplicationError(
          ApplicationError.validationError("query", e.getMessage()));
    }
    return ResponseEntity.ok(AdministeredAccountResourceFromResultAssembler.toResourceFromResult(
        accountAdministrationQueryService.handle(query)));
  }

  /**
   * Suspends an account or lifts its suspension.
   *
   * @param userId   the account
   * @param resource the new status
   * @return 200 with the account
   */
  @PutMapping(value = "/{userId}/status", consumes = MediaType.APPLICATION_JSON_VALUE)
  @Operation(
      summary = "Suspend an account or lift its suspension",
      description = "A suspended account can no longer sign in, refresh a session or use the access token it "
          + "holds; its sessions are revoked at once and its data is kept. The administrator's own account "
          + "cannot be suspended. ADMIN_ROLE only.",
      security = @SecurityRequirement(name = "bearerAuth"))
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Status changed",
          content = @Content(schema = @Schema(implementation = AdministeredAccountResource.class))),
      @ApiResponse(responseCode = "400", description = "VALIDATION_ERROR",
          content = @Content(schema = @Schema(implementation = ErrorResource.class))),
      @ApiResponse(responseCode = "401", description = "Missing or invalid JWT"),
      @ApiResponse(responseCode = "403", description = "Caller is not the administrator"),
      @ApiResponse(responseCode = "404", description = "USER_NOT_FOUND",
          content = @Content(schema = @Schema(implementation = ErrorResource.class))),
      @ApiResponse(responseCode = "409", description = "ACCOUNT_CONFLICT - the administrator's own account",
          content = @Content(schema = @Schema(implementation = ErrorResource.class)))})
  public ResponseEntity<?> changeStatus(
      @PathVariable Long userId, @Valid @RequestBody ChangeAccountStatusResource resource) {
    return ResponseEntityAssembler.toResponseEntityFromResult(
        accountAdministrationCommandService.handle(new ChangeAccountStatusCommand(userId, resource.disabled())),
        AdministeredAccountResourceFromResultAssembler::toResourceFromEntity,
        HttpStatus.OK);
  }

  private static Boolean toDisabled(String status) {
    if (status == null || status.isBlank()) {
      return null;
    }
    return switch (status.strip().toUpperCase(java.util.Locale.ROOT)) {
      case "ACTIVE" -> false;
      case "SUSPENDED" -> true;
      default -> throw new IllegalArgumentException("Parameter 'status' must be ACTIVE or SUSPENDED");
    };
  }
}
