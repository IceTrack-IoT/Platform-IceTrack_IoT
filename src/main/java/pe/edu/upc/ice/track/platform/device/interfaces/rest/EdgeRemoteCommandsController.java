package pe.edu.upc.ice.track.platform.device.interfaces.rest;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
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
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pe.edu.upc.ice.track.platform.device.application.commandservices.RemoteCommandCommandService;
import pe.edu.upc.ice.track.platform.device.domain.model.commands.CollectRemoteCommandsCommand;
import pe.edu.upc.ice.track.platform.device.domain.model.commands.RecordRemoteCommandResultCommand;
import pe.edu.upc.ice.track.platform.device.interfaces.rest.resources.EdgeRemoteCommandResource;
import pe.edu.upc.ice.track.platform.device.interfaces.rest.resources.RecordRemoteCommandResultResource;
import pe.edu.upc.ice.track.platform.device.interfaces.rest.resources.RemoteCommandResource;
import pe.edu.upc.ice.track.platform.device.interfaces.rest.transform.RemoteCommandResourceFromEntityAssembler;
import pe.edu.upc.ice.track.platform.shared.application.result.ApplicationError;
import pe.edu.upc.ice.track.platform.shared.domain.model.valueobjects.AuthenticatedDevice;
import pe.edu.upc.ice.track.platform.shared.infrastructure.documentation.openapi.configuration.OpenApiConfiguration;
import pe.edu.upc.ice.track.platform.shared.interfaces.rest.resources.ErrorResource;
import pe.edu.upc.ice.track.platform.shared.interfaces.rest.transform.ErrorResponseAssembler;
import pe.edu.upc.ice.track.platform.shared.interfaces.rest.transform.ResponseEntityAssembler;

import java.time.Instant;
import java.util.UUID;

/**
 * REST controller through which an edge gateway collects the remote commands of its board and answers
 * them.
 *
 * <p>An edge route: authenticated by the device API key on the edge filter chain, never by a user JWT.
 * The gateway polls the list every few seconds, applies each command once by its {@code command_uid},
 * exactly like a command given on its local network, and posts the outcome.</p>
 */
@RestController
@RequestMapping(value = "/api/v1/devices/me/commands", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Edge configuration", description = "Configuration polling endpoint for edge gateways")
public class EdgeRemoteCommandsController {

  private final RemoteCommandCommandService remoteCommandCommandService;

  public EdgeRemoteCommandsController(RemoteCommandCommandService remoteCommandCommandService) {
    this.remoteCommandCommandService = remoteCommandCommandService;
  }

  /**
   * Hands the gateway the commands of its board it has not answered yet, oldest first.
   *
   * @param device the device authenticated by its API key
   * @return 200 with the open commands, possibly none
   */
  @GetMapping
  @Operation(
      summary = "Collect the remote commands of the board",
      description = "Returns the commands the apps gave to the authenticated board that the gateway has not "
          + "answered yet, oldest first, and marks them DELIVERED. A command not answered is returned again on "
          + "the next poll until it expires, two minutes after it was given; apply each one once by command_uid. "
          + "Authenticated by the X-API-Key header only.",
      security = @SecurityRequirement(name = OpenApiConfiguration.DEVICE_API_KEY_SCHEME))
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Open commands, possibly none",
          content = @Content(array = @ArraySchema(schema = @Schema(implementation = EdgeRemoteCommandResource.class)))),
      @ApiResponse(responseCode = "401", description = "Missing, unknown, revoked or malformed API key")})
  public ResponseEntity<?> collectCommands(
      @Parameter(hidden = true) @AuthenticationPrincipal AuthenticatedDevice device) {
    if (device == null) {
      return ErrorResponseAssembler.toErrorResponseFromApplicationError(
          ApplicationError.unauthorized("A device API key is required"));
    }
    return ResponseEntity.ok(remoteCommandCommandService.handle(new CollectRemoteCommandsCommand(device.deviceId()))
        .stream()
        .map(RemoteCommandResourceFromEntityAssembler::toEdgeResourceFromEntity)
        .toList());
  }

  /**
   * Records the gateway's answer to one command.
   *
   * @param commandUid the command answered
   * @param resource   whether it was applied, and what the board shows now
   * @param device     the device authenticated by its API key
   * @return 200 with the answered command
   */
  @PostMapping(value = "/{commandUid}/result", consumes = MediaType.APPLICATION_JSON_VALUE)
  @Operation(
      summary = "Answer a remote command",
      description = "Records whether the gateway applied the command and the indication the board shows from its "
          + "next reading on. Sending the same answer again changes nothing. Authenticated by the X-API-Key "
          + "header only.",
      security = @SecurityRequirement(name = OpenApiConfiguration.DEVICE_API_KEY_SCHEME))
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Answer recorded",
          content = @Content(schema = @Schema(implementation = RemoteCommandResource.class))),
      @ApiResponse(responseCode = "400", description = "VALIDATION_ERROR",
          content = @Content(schema = @Schema(implementation = ErrorResource.class))),
      @ApiResponse(responseCode = "401", description = "Missing, unknown, revoked or malformed API key"),
      @ApiResponse(responseCode = "404", description = "REMOTECOMMAND_NOT_FOUND - the board holds no such command",
          content = @Content(schema = @Schema(implementation = ErrorResource.class))),
      @ApiResponse(responseCode = "409", description = "REMOTECOMMAND_CONFLICT - the command expired or was already "
          + "answered otherwise",
          content = @Content(schema = @Schema(implementation = ErrorResource.class)))})
  public ResponseEntity<?> recordResult(
      @PathVariable UUID commandUid,
      @Valid @RequestBody RecordRemoteCommandResultResource resource,
      @Parameter(hidden = true) @AuthenticationPrincipal AuthenticatedDevice device) {
    if (device == null) {
      return ErrorResponseAssembler.toErrorResponseFromApplicationError(
          ApplicationError.unauthorized("A device API key is required"));
    }
    var command = new RecordRemoteCommandResultCommand(device.deviceId(), commandUid, resource.applied(),
        resource.detail(), RemoteCommandResourceFromEntityAssembler.toStateFromResource(resource.resultingState()));
    return ResponseEntityAssembler.toResponseEntityFromResult(
        remoteCommandCommandService.handle(command),
        answered -> RemoteCommandResourceFromEntityAssembler.toResourceFromEntity(answered, Instant.now()),
        HttpStatus.OK);
  }
}
