package pe.edu.upc.ice.track.platform.notifications.interfaces.rest;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pe.edu.upc.ice.track.platform.notifications.application.commandservices.TechnicianBroadcastCommandService;
import pe.edu.upc.ice.track.platform.notifications.domain.model.commands.BroadcastToTechniciansCommand;
import pe.edu.upc.ice.track.platform.notifications.interfaces.rest.resources.TechnicianBroadcastResource;
import pe.edu.upc.ice.track.platform.notifications.interfaces.rest.resources.TechnicianBroadcastResultResource;
import pe.edu.upc.ice.track.platform.shared.application.result.ApplicationError;
import pe.edu.upc.ice.track.platform.shared.interfaces.rest.transform.ErrorResponseAssembler;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * REST controller through which the platform operator pushes general notices to every technician.
 *
 * <p>There is no operator role among the platform accounts, so the caller presents the operator key
 * configured in {@code notifications.broadcast.operator-key} in the {@value #OPERATOR_KEY_HEADER}
 * header; no bearer token is involved. While no key is configured the endpoint refuses every call. The
 * notice goes to the technicians' topic, which any device holding the app's Firebase configuration
 * can join, so it must carry no personal data, and it is not stored in any inbox.</p>
 */
@RestController
@RequestMapping(value = "/api/v1/notifications/technician-broadcasts", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Notifications", description = "Notification management endpoints")
public class TechnicianBroadcastsController {

  /** Header carrying the operator key. */
  public static final String OPERATOR_KEY_HEADER = "X-Operator-Key";

  private final TechnicianBroadcastCommandService technicianBroadcastCommandService;
  private final byte[] operatorKey;

  /**
   * Constructor
   *
   * @param technicianBroadcastCommandService the service pushing the notices
   * @param operatorKey                       the operator key; blank disables the endpoint
   */
  public TechnicianBroadcastsController(
      TechnicianBroadcastCommandService technicianBroadcastCommandService,
      @Value("${notifications.broadcast.operator-key:}") String operatorKey) {
    this.technicianBroadcastCommandService = technicianBroadcastCommandService;
    this.operatorKey = operatorKey == null ? new byte[0] : operatorKey.strip().getBytes(StandardCharsets.UTF_8);
  }

  /**
   * Push a general notice to every technician
   *
   * @param key      the operator key, sent in {@value #OPERATOR_KEY_HEADER}
   * @param resource the {@link TechnicianBroadcastResource} payload
   * @return 202 with a {@link TechnicianBroadcastResultResource}, or 403 for a missing or wrong key
   */
  @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
  @Operation(
      summary = "Push a general notice to every technician",
      description = "Pushes a notice without personal data to the role_technician_role topic, which every signed-in "
          + "technician's device subscribes to. Authenticated with the operator key in X-Operator-Key, not with a "
          + "bearer token; refused while no key is configured. Nothing is stored in any inbox. accepted is false "
          + "when the push provider refused the notice or could not be reached.")
  @ApiResponses(value = {
      @ApiResponse(
          responseCode = "202",
          description = "Notice handed to the push provider",
          content = @Content(schema = @Schema(implementation = TechnicianBroadcastResultResource.class))
      ),
      @ApiResponse(responseCode = "400", description = "VALIDATION_ERROR - blank or too long title or body"),
      @ApiResponse(responseCode = "403", description = "ACCESS_DENIED - missing or wrong operator key, or no key "
          + "configured")
  })
  public ResponseEntity<?> broadcast(
      @RequestHeader(value = OPERATOR_KEY_HEADER, required = false)
      @Parameter(description = "Operator key configured on the server", required = true)
      String key,
      @Valid @RequestBody TechnicianBroadcastResource resource
  ) {
    if (!isOperator(key)) {
      return ErrorResponseAssembler.toErrorResponseFromApplicationError(
          ApplicationError.accessDenied("A valid operator key is required to broadcast"));
    }
    var accepted = technicianBroadcastCommandService.handle(
        new BroadcastToTechniciansCommand(resource.title(), resource.body()));
    return ResponseEntity.status(HttpStatus.ACCEPTED).body(
        new TechnicianBroadcastResultResource(TechnicianBroadcastCommandService.TECHNICIANS_TOPIC, accepted));
  }

  /** Compares the key in constant time; nobody is the operator while no key is configured. */
  private boolean isOperator(String key) {
    return operatorKey.length > 0 && key != null
        && MessageDigest.isEqual(operatorKey, key.strip().getBytes(StandardCharsets.UTF_8));
  }
}
