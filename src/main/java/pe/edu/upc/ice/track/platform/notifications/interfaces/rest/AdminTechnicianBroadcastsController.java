package pe.edu.upc.ice.track.platform.notifications.interfaces.rest;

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
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pe.edu.upc.ice.track.platform.notifications.application.commandservices.TechnicianBroadcastCommandService;
import pe.edu.upc.ice.track.platform.notifications.domain.model.commands.BroadcastToTechniciansCommand;
import pe.edu.upc.ice.track.platform.notifications.interfaces.rest.resources.TechnicianBroadcastResource;
import pe.edu.upc.ice.track.platform.notifications.interfaces.rest.resources.TechnicianBroadcastResultResource;
import pe.edu.upc.ice.track.platform.shared.domain.model.valueobjects.RoleAuthorities;
import pe.edu.upc.ice.track.platform.shared.interfaces.rest.resources.ErrorResource;

/**
 * REST controller through which the platform administrator sends a general notice to every technician,
 * from the web or the mobile application, with its own session instead of the operator key.
 *
 * <p>The notice goes to the technicians' role topic, exactly like one sent with the operator key, so it
 * must never carry personal data.</p>
 */
@RestController
@RequestMapping(value = "/api/v1/admin/technician-broadcasts", produces = MediaType.APPLICATION_JSON_VALUE)
@PreAuthorize("hasAuthority('" + RoleAuthorities.ROLE_ADMIN + "')")
@Tag(name = "Administration", description = "Platform administrator endpoints")
public class AdminTechnicianBroadcastsController {

  private final TechnicianBroadcastCommandService technicianBroadcastCommandService;

  public AdminTechnicianBroadcastsController(TechnicianBroadcastCommandService technicianBroadcastCommandService) {
    this.technicianBroadcastCommandService = technicianBroadcastCommandService;
  }

  /**
   * Sends a general notice to every technician.
   *
   * @param resource the title and the text, with no personal data
   * @return 202 with the topic and whether the push service accepted it
   */
  @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
  @Operation(
      summary = "Send a general notice to every technician",
      description = "Pushes a notice without personal data to every technician signed in on the mobile "
          + "application, through their role topic. It is not stored in any inbox. ADMIN_ROLE only.",
      security = @SecurityRequirement(name = "bearerAuth"))
  @ApiResponses({
      @ApiResponse(responseCode = "202", description = "Notice handed to the push service",
          content = @Content(schema = @Schema(implementation = TechnicianBroadcastResultResource.class))),
      @ApiResponse(responseCode = "400", description = "VALIDATION_ERROR - title or body missing or too long",
          content = @Content(schema = @Schema(implementation = ErrorResource.class))),
      @ApiResponse(responseCode = "401", description = "Missing or invalid JWT"),
      @ApiResponse(responseCode = "403", description = "Caller is not the administrator")})
  public ResponseEntity<TechnicianBroadcastResultResource> broadcast(
      @Valid @RequestBody TechnicianBroadcastResource resource) {
    var accepted = technicianBroadcastCommandService.handle(
        new BroadcastToTechniciansCommand(resource.title(), resource.body()));
    return ResponseEntity.status(HttpStatus.ACCEPTED).body(
        new TechnicianBroadcastResultResource(TechnicianBroadcastCommandService.TECHNICIANS_TOPIC, accepted));
  }
}
