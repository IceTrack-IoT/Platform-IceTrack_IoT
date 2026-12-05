package pe.edu.upc.ice.track.platform.device.interfaces.rest;

import io.swagger.v3.oas.annotations.Operation;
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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pe.edu.upc.ice.track.platform.device.application.commandservices.RemoteCommandCommandService;
import pe.edu.upc.ice.track.platform.device.application.queryservices.RemoteCommandQueryService;
import pe.edu.upc.ice.track.platform.device.domain.model.commands.IssueRemoteCommandCommand;
import pe.edu.upc.ice.track.platform.device.domain.model.queries.GetRemoteCommandByIdQuery;
import pe.edu.upc.ice.track.platform.device.interfaces.rest.resources.IssueRemoteCommandResource;
import pe.edu.upc.ice.track.platform.device.interfaces.rest.resources.RemoteCommandResource;
import pe.edu.upc.ice.track.platform.device.interfaces.rest.transform.RemoteCommandResourceFromEntityAssembler;
import pe.edu.upc.ice.track.platform.shared.application.result.ApplicationError;
import pe.edu.upc.ice.track.platform.shared.domain.model.valueobjects.RoleAuthorities;
import pe.edu.upc.ice.track.platform.shared.interfaces.rest.resources.ErrorResource;
import pe.edu.upc.ice.track.platform.shared.interfaces.rest.transform.ErrorResponseAssembler;
import pe.edu.upc.ice.track.platform.shared.interfaces.rest.transform.ResponseEntityAssembler;

import java.time.Instant;

/**
 * REST controller through which the apps give commands to the board of a unit from anywhere.
 *
 * <p>The apps never reach the site's edge gateway: the command is stored here, the gateway collects it
 * within a few seconds, applies it and answers, and the board receives it with the response to its next
 * reading. The caller follows it with {@code GET /api/v1/device-commands/{commandId}}.</p>
 */
@RestController
@RequestMapping(value = "/api/v1/device-commands", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Device commands", description = "Remote maintenance, buzzer and signal test commands for a board")
public class RemoteCommandsController {

  private static final String RESOURCE = "RemoteCommand";

  private final RemoteCommandCommandService remoteCommandCommandService;
  private final RemoteCommandQueryService remoteCommandQueryService;

  public RemoteCommandsController(
      RemoteCommandCommandService remoteCommandCommandService,
      RemoteCommandQueryService remoteCommandQueryService) {
    this.remoteCommandCommandService = remoteCommandCommandService;
    this.remoteCommandQueryService = remoteCommandQueryService;
  }

  /**
   * Gives a command to the board of a unit.
   *
   * @param resource       the unit, the command and whether it turns something on or off
   * @param authentication the authenticated technician or owner
   * @return 202 with the pending command
   */
  @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
  @PreAuthorize("hasAnyAuthority('" + RoleAuthorities.ROLE_TECHNICIAN + "', '" + RoleAuthorities.ROLE_OWNER + "')")
  @Operation(
      summary = "Give a command to the board of a unit",
      description = "Stores a MAINTENANCE, BUZZER_MUTE or SIGNAL_TEST command for the board paired with the unit. "
          + "A technician may give any of them while working on the unit under an ACCEPTED or IN_PROGRESS "
          + "request; the owner of the unit may only give BUZZER_MUTE. The site's edge gateway collects the "
          + "command within a few seconds, applies it and answers; the board shows it after its next reading. "
          + "No local network access is needed.",
      security = @SecurityRequirement(name = "bearerAuth"))
  @ApiResponses({
      @ApiResponse(responseCode = "202", description = "Command stored; follow it by its id",
          content = @Content(schema = @Schema(implementation = RemoteCommandResource.class))),
      @ApiResponse(responseCode = "400", description = "VALIDATION_ERROR - active missing or not applicable",
          content = @Content(schema = @Schema(implementation = ErrorResource.class))),
      @ApiResponse(responseCode = "401", description = "Missing or invalid JWT"),
      @ApiResponse(responseCode = "403", description = "ACCESS_DENIED - the technician does not work on the unit, "
          + "or the owner asked for something other than BUZZER_MUTE",
          content = @Content(schema = @Schema(implementation = ErrorResource.class))),
      @ApiResponse(responseCode = "404", description = "EQUIPMENT_NOT_FOUND - the owner does not own the unit",
          content = @Content(schema = @Schema(implementation = ErrorResource.class))),
      @ApiResponse(responseCode = "409", description = "REMOTECOMMAND_CONFLICT - the unit has no paired device",
          content = @Content(schema = @Schema(implementation = ErrorResource.class)))})
  public ResponseEntity<?> issueCommand(
      @Valid @RequestBody IssueRemoteCommandResource resource, Authentication authentication) {
    var command = new IssueRemoteCommandCommand(
        authentication.getName(), resource.equipmentId(), resource.type().toDomain(), resource.active());
    return ResponseEntityAssembler.toResponseEntityFromResult(
        remoteCommandCommandService.handle(command),
        issued -> RemoteCommandResourceFromEntityAssembler.toResourceFromEntity(issued, Instant.now()),
        HttpStatus.ACCEPTED);
  }

  /**
   * Returns a command and where it stands.
   *
   * @param commandId      the command
   * @param authentication the authenticated technician who gave it, or the owner of its unit
   * @return 200 with the command, or 404
   */
  @GetMapping("/{commandId}")
  @PreAuthorize("hasAnyAuthority('" + RoleAuthorities.ROLE_TECHNICIAN + "', '" + RoleAuthorities.ROLE_OWNER + "')")
  @Operation(
      summary = "Follow a command given to a board",
      description = "Returns the command while it travels: PENDING, DELIVERED, then APPLIED, REJECTED or EXPIRED. "
          + "Visible to the technician who gave it and to the owner of the unit. Poll it every two or three "
          + "seconds until it is no longer PENDING or DELIVERED.",
      security = @SecurityRequirement(name = "bearerAuth"))
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Command found",
          content = @Content(schema = @Schema(implementation = RemoteCommandResource.class))),
      @ApiResponse(responseCode = "401", description = "Missing or invalid JWT"),
      @ApiResponse(responseCode = "404", description = "REMOTECOMMAND_NOT_FOUND - no such command visible to the caller",
          content = @Content(schema = @Schema(implementation = ErrorResource.class)))})
  public ResponseEntity<?> getCommand(@PathVariable Long commandId, Authentication authentication) {
    return remoteCommandQueryService.handle(new GetRemoteCommandByIdQuery(commandId, authentication.getName()))
        .<ResponseEntity<?>>map(command -> ResponseEntity.ok(
            RemoteCommandResourceFromEntityAssembler.toResourceFromEntity(command, Instant.now())))
        .orElseGet(() -> ErrorResponseAssembler.toErrorResponseFromApplicationError(
            ApplicationError.notFound(RESOURCE, String.valueOf(commandId))));
  }
}
