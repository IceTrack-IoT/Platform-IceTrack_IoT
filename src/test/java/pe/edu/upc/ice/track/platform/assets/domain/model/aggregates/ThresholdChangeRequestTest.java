package pe.edu.upc.ice.track.platform.assets.domain.model.aggregates;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import pe.edu.upc.ice.track.platform.assets.domain.model.events.ThresholdChangeRequestResolvedEvent;
import pe.edu.upc.ice.track.platform.assets.domain.model.events.ThresholdChangeRequestedEvent;
import pe.edu.upc.ice.track.platform.assets.domain.model.valueobjects.TemperatureThreshold;
import pe.edu.upc.ice.track.platform.assets.domain.model.valueobjects.ThresholdChangeRequestStatus;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static pe.edu.upc.ice.track.platform.assets.test.fixtures.AssetsDomainFixtures.*;

class ThresholdChangeRequestTest {

  private static final Instant NOW = Instant.parse("2026-12-04T15:00:00Z");
  private static final TemperatureThreshold PROPOSED = new TemperatureThreshold(2.0, 6.0);
  private static final String REASON = "The manufacturer recommends it";

  private static ThresholdChangeRequest withStatus(ThresholdChangeRequestStatus status) {
    return new ThresholdChangeRequest(15L, EQUIPMENT_ID, TECHNICIAN_ID, 42L, temperatureThreshold(), PROPOSED,
        REASON, status, NOW, null, null, 0L);
  }

  @Test
  @DisplayName("propose -> PENDING, with the band in force, a trimmed reason and the unit untouched")
  void propose() {
    var unit = equipment();

    var request = ThresholdChangeRequest.propose(unit, TECHNICIAN_ID, 42L, PROPOSED, "  " + REASON + " ", NOW);

    assertThat(request.isPending()).isTrue();
    assertThat(request.getPreviousThreshold()).isEqualTo(temperatureThreshold());
    assertThat(request.getReason()).isEqualTo(REASON);
    assertThat(request.wasRequestedBy(TECHNICIAN_ID)).isTrue();
    assertThat(unit.getTemperatureThreshold()).isEqualTo(temperatureThreshold());
    assertThat(unit.domainEvents()).isEmpty();
  }

  @Test
  @DisplayName("propose -> rejects the band in force and a reason out of bounds")
  void proposeInvalid() {
    assertThatThrownBy(() -> ThresholdChangeRequest.propose(
        equipment(), TECHNICIAN_ID, 42L, temperatureThreshold(), REASON, NOW))
        .isInstanceOf(IllegalArgumentException.class);
    for (var reason : new String[] {null, "   short   ", "x".repeat(501)}) {
      assertThatThrownBy(() -> ThresholdChangeRequest.propose(
          equipment(), TECHNICIAN_ID, 42L, PROPOSED, reason, NOW))
          .isInstanceOf(IllegalArgumentException.class);
    }
  }

  @Test
  @DisplayName("every resolution registers its event; only a rejection carries a reason")
  void resolutions() {
    var approved = withStatus(ThresholdChangeRequestStatus.PENDING);
    approved.approve(NOW);
    var rejected = withStatus(ThresholdChangeRequestStatus.PENDING);
    rejected.reject(" No ", NOW);

    assertThat(approved.getStatus()).isEqualTo(ThresholdChangeRequestStatus.APPROVED);
    assertThat(approved.getResolvedAt()).isEqualTo(NOW);
    assertThat(approved.getRejectionReason()).isNull();
    assertThat(rejected.getRejectionReason()).isEqualTo("No");
    assertThat(rejected.domainEvents()).singleElement()
        .isInstanceOfSatisfying(ThresholdChangeRequestResolvedEvent.class, event -> {
          assertThat(event.outcome()).isEqualTo(ThresholdChangeRequestStatus.REJECTED);
          assertThat(event.rejectionReason()).isEqualTo("No");
        });
  }

  @ParameterizedTest
  @EnumSource(value = ThresholdChangeRequestStatus.class, mode = EnumSource.Mode.EXCLUDE, names = "PENDING")
  @DisplayName("a resolved request cannot be resolved again")
  void finalStatuses(ThresholdChangeRequestStatus status) {
    var request = withStatus(status);

    assertThatThrownBy(() -> request.approve(NOW)).isInstanceOf(IllegalStateException.class);
    assertThatThrownBy(() -> request.reject("No", NOW)).isInstanceOf(IllegalStateException.class);
    assertThatThrownBy(() -> request.cancel(NOW)).isInstanceOf(IllegalStateException.class);
    assertThatThrownBy(() -> request.supersede(NOW)).isInstanceOf(IllegalStateException.class);
    assertThat(request.getStatus()).isEqualTo(status);
    assertThat(request.domainEvents()).isEmpty();
  }

  @Test
  @DisplayName("onRequested -> announces a persisted request only")
  void onRequested() {
    var persisted = withStatus(ThresholdChangeRequestStatus.PENDING);
    persisted.onRequested();

    assertThat(persisted.domainEvents()).singleElement().isInstanceOf(ThresholdChangeRequestedEvent.class);
    assertThatThrownBy(() -> ThresholdChangeRequest
        .propose(equipment(), TECHNICIAN_ID, 42L, PROPOSED, REASON, NOW).onRequested())
        .isInstanceOf(IllegalStateException.class);
  }
}
