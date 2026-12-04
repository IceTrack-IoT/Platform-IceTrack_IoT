package pe.edu.upc.ice.track.platform.assets.interfaces.rest;

import jakarta.servlet.Filter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import pe.edu.upc.ice.track.platform.assets.domain.repositories.SiteRepository;
import pe.edu.upc.ice.track.platform.assets.test.fixtures.AssetsDomainFixtures;
import pe.edu.upc.ice.track.platform.shared.infrastructure.outbox.OutboxEventDispatcher;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Exercises the threshold change requests over HTTP, from the security filters to the database and the
 * notifications delivered by the outbox.
 */
@SpringBootTest
@ActiveProfiles("test")
class ThresholdChangeRequestFlowTest {

  private static final String PASSWORD = "SecurePass123!";
  private static final String REASON = "The manufacturer recommends a maximum of 6 degrees";
  private static final String REQUESTS = "/api/v1/assets/threshold-change-requests";
  private static final AtomicLong RUC = new AtomicLong(20100000000L);

  @Autowired
  private WebApplicationContext context;
  @Autowired
  @Qualifier("springSecurityFilterChain")
  private Filter securityFilter;
  @Autowired
  private SiteRepository siteRepository;
  @Autowired
  private OutboxEventDispatcher outboxEventDispatcher;
  @Autowired
  private ObjectMapper objectMapper;

  private MockMvc mockMvc;
  private Account owner;
  private Account technician;
  private long equipmentId;
  private long serviceRequestId;

  /** An account with its profile and a bearer token. */
  private record Account(String token, long profileId) {
  }

  /** Status and body of an answer. */
  private record Answer(int status, JsonNode body) {
    private String code() {
      return body.path("code").asString();
    }
  }

  @BeforeEach
  void ownerWithATechnicianWhoAcceptedAnOrder() {
    mockMvc = MockMvcBuilders.webAppContextSetup(context).addFilters(securityFilter).build();
    owner = owner();
    technician = technician();
    var site = siteRepository.save(
        AssetsDomainFixtures.siteBuilder().id(null).version(null).ownerId(owner.profileId()).build());
    equipmentId = created(owner, "/api/v1/assets/equipments", """
        {"site_id": %d, "uid": "%s", "name": "Cold Room", "equipment_type": "COLD_ROOM",
         "min_celsius": 2.0, "max_celsius": 8.0, "reminder_interval_days": 90}""".formatted(site.getSiteId(), shortId()));
    serviceRequestId = assignedOrder();
    assertThat(call(technician, HttpMethod.PUT, order("accept"), null).status()).isEqualTo(200);
  }

  @Test
  @DisplayName("propose -> 201 PENDING; the threshold and config_version stay, and the owner is notified")
  void proposeChangesNothingOnTheUnit() {
    var before = equipment();

    var answer = propose(technician, 2.0, 6.0, REASON);

    assertThat(answer.status()).isEqualTo(201);
    assertThat(answer.body().path("status").asString()).isEqualTo("PENDING");
    assertThat(answer.body().path("previous_max_celsius").asDouble()).isEqualTo(8.0);
    assertThat(answer.body().path("max_celsius").asDouble()).isEqualTo(6.0);
    assertThat(answer.body().path("service_request_id").asLong()).isEqualTo(serviceRequestId);
    assertThat(answer.body().path("technician_id").asLong()).isEqualTo(technician.profileId());
    assertThat(answer.body().path("technician_name").asString()).isEqualTo("Jane Doe");
    assertThat(answer.body().path("equipment_name").asString()).isEqualTo("Cold Room");
    assertThat(answer.body().path("resolved_at").isNull()).isTrue();
    assertThat(equipment()).isEqualTo(before);
    var notification = latestNotification(owner);
    assertThat(notification.path("type").asString()).isEqualTo("THRESHOLD_CHANGE_REQUEST");
    assertThat(notification.path("message_key").asString()).isEqualTo("threshold_change.requested");
    assertThat(notification.path("message_params").path("threshold_change_request_id").asLong()).isEqualTo(id(answer));
    assertThat(notification.path("message_params").path("reason").asString()).isEqualTo(REASON);
  }

  @Test
  @DisplayName("approve -> 200, the band applies, config_version moves once and the technician is notified")
  void approveAppliesTheThreshold() {
    var versionBefore = equipment().path("config_version").asInt();
    var requestId = id(propose(technician, 2.0, 6.0, REASON));

    var answer = decide(owner, requestId, "approve", null);

    assertThat(answer.status()).isEqualTo(200);
    assertThat(answer.body().path("status").asString()).isEqualTo("APPROVED");
    assertThat(answer.body().path("resolved_at").isNull()).isFalse();
    assertThat(equipment().path("max_celsius").asDouble()).isEqualTo(6.0);
    assertThat(equipment().path("config_version").asInt()).isEqualTo(versionBefore + 1);
    assertThat(latestNotification(technician).path("message_key").asString()).isEqualTo("threshold_change.approved");
    // The unit is free for another proposal once the previous one is resolved.
    assertThat(propose(technician, 2.0, 7.0, REASON).status()).isEqualTo(201);
  }

  @Test
  @DisplayName("reject -> requires a reason, keeps the threshold and tells the technician why")
  void rejectKeepsTheThreshold() {
    var before = equipment();
    var requestId = id(propose(technician, 2.0, 6.0, REASON));

    assertThat(decide(owner, requestId, "reject", "{\"reason\": \" \"}").code()).isEqualTo("VALIDATION_ERROR");
    var answer = decide(owner, requestId, "reject", "{\"reason\": \"The stock needs 8 degrees\"}");

    assertThat(answer.status()).isEqualTo(200);
    assertThat(answer.body().path("status").asString()).isEqualTo("REJECTED");
    assertThat(answer.body().path("rejection_reason").asString()).isEqualTo("The stock needs 8 degrees");
    assertThat(equipment()).isEqualTo(before);
    var notification = latestNotification(technician);
    assertThat(notification.path("message_key").asString()).isEqualTo("threshold_change.rejected");
    assertThat(notification.path("message_params").path("reason").asString()).isEqualTo("The stock needs 8 degrees");
  }

  @Test
  @DisplayName("cancel -> only by its author, keeps the threshold and can no longer be approved")
  void cancelWithdrawsTheProposal() {
    var before = equipment();
    var requestId = id(propose(technician, 2.0, 6.0, REASON));

    assertThat(decide(technician(), requestId, "cancel", null).status()).isEqualTo(404);
    assertThat(decide(technician, requestId, "cancel", null).body().path("status").asString()).isEqualTo("CANCELED");

    var late = decide(owner, requestId, "approve", null);
    assertThat(late.status()).isEqualTo(409);
    assertThat(late.code()).isEqualTo("INVALID_STATUS_TRANSITION");
    assertThat(equipment()).isEqualTo(before);
  }

  @Test
  @DisplayName("a direct threshold change supersedes the pending proposal; saving the same band does not")
  void directChangeSupersedes() {
    var requestId = id(propose(technician, 2.0, 6.0, REASON));

    changeThreshold(2.0, 8.0);
    assertThat(request(owner, requestId).body().path("status").asString()).isEqualTo("PENDING");
    changeThreshold(3.0, 9.0);

    assertThat(request(owner, requestId).body().path("status").asString()).isEqualTo("SUPERSEDED");
    assertThat(decide(owner, requestId, "approve", null).status()).isEqualTo(409);
    assertThat(equipment().path("max_celsius").asDouble()).isEqualTo(9.0);
    assertThat(latestNotification(technician).path("message_key").asString()).isEqualTo("threshold_change.superseded");
  }

  @Test
  @DisplayName("propose -> 400 for an invalid band or reason, 409 while another proposal is pending")
  void invalidProposals() {
    assertThat(propose(technician, 6.0, 2.0, REASON).code()).isEqualTo("VALIDATION_ERROR");
    assertThat(propose(technician, 2.0, 31.0, REASON).code()).isEqualTo("VALIDATION_ERROR");
    assertThat(propose(technician, 2.0, 8.0, REASON).code()).isEqualTo("VALIDATION_ERROR");
    assertThat(propose(technician, 2.0, 6.0, "too short").code()).isEqualTo("VALIDATION_ERROR");
    assertThat(propose(technician, 2.0, 6.0, "short          ").code()).isEqualTo("VALIDATION_ERROR");
    assertThat(propose(technician, 2.0, 6.0, "x".repeat(501)).code()).isEqualTo("VALIDATION_ERROR");

    assertThat(propose(technician, 2.0, 6.0, REASON).status()).isEqualTo(201);
    var duplicate = propose(technician, 2.0, 7.0, REASON);
    assertThat(duplicate.status()).isEqualTo(409);
    assertThat(duplicate.code()).isEqualTo("THRESHOLD_CHANGE_REQUEST_CONFLICT");
  }

  @Test
  @DisplayName("both reasons are measured once trimmed, so surrounding spaces never push them over 500")
  void reasonsAreMeasuredTrimmed() {
    var proposed = propose(technician, 2.0, 6.0, "  " + "x".repeat(500) + "  ");
    assertThat(proposed.status()).as("propose: %s", proposed.body()).isEqualTo(201);
    assertThat(proposed.body().path("reason").asString()).isEqualTo("x".repeat(500));

    var rejected = decide(owner, id(proposed), "reject", "{\"reason\": \" %s \"}".formatted("y".repeat(500)));
    assertThat(rejected.status()).as("reject: %s", rejected.body()).isEqualTo(200);
    assertThat(rejected.body().path("rejection_reason").asString()).isEqualTo("y".repeat(500));
    assertThat(decide(owner, id(propose(technician, 2.0, 7.0, REASON)), "reject",
        "{\"reason\": \"%s\"}".formatted("y".repeat(501))).code()).isEqualTo("VALIDATION_ERROR");
  }

  @Test
  @DisplayName("propose -> 404 for a technician with no order, or one it has not accepted yet")
  void technicianWithoutAnAcceptedOrder() {
    var stranger = technician();
    assertThat(propose(stranger, 2.0, 6.0, REASON).code()).isEqualTo("EQUIPMENT_NOT_FOUND");

    assertThat(call(owner, HttpMethod.PUT, order("assign"),
        "{\"technician_profile_id\": %d}".formatted(stranger.profileId())).status()).isEqualTo(200);
    assertThat(propose(stranger, 2.0, 6.0, REASON).status()).isEqualTo(404);
    assertThat(propose(technician, 2.0, 6.0, REASON).status()).isEqualTo(404);

    assertThat(call(stranger, HttpMethod.PUT, order("accept"), null).status()).isEqualTo(200);
    assertThat(propose(stranger, 2.0, 6.0, REASON).status()).isEqualTo(201);
  }

  @Test
  @DisplayName("a proposal outlives the technician's order: its author reads it and the owner still decides")
  void proposalOutlivesTheOrder() {
    var requestId = id(propose(technician, 2.0, 6.0, REASON));
    assertThat(call(owner, HttpMethod.PUT, order("cancel"), "{\"reason\": \"No longer needed\"}").status()).isEqualTo(200);

    assertThat(request(technician, requestId).body().path("status").asString()).isEqualTo("PENDING");
    assertThat(decide(owner, requestId, "approve", null).status()).isEqualTo(200);
  }

  @Test
  @DisplayName("every caller only reaches what its role and ownership allow")
  void isolation() {
    var requestId = id(propose(technician, 2.0, 6.0, REASON));
    var otherOwner = owner();
    var otherTechnician = technician();

    assertThat(propose(owner, 2.0, 6.0, REASON).status()).isEqualTo(403);
    assertThat(decide(technician, requestId, "approve", null).status()).isEqualTo(403);
    assertThat(decide(technician, requestId, "reject", "{\"reason\": \"No\"}").status()).isEqualTo(403);
    assertThat(decide(owner, requestId, "cancel", null).status()).isEqualTo(403);
    for (var stranger : List.of(otherOwner, otherTechnician)) {
      assertThat(request(stranger, requestId).code()).isEqualTo("THRESHOLD_CHANGE_REQUEST_NOT_FOUND");
      assertThat(list(stranger, "?equipment_id=" + equipmentId).path("total_elements").asLong()).isZero();
    }
    assertThat(decide(otherOwner, requestId, "approve", null).status()).isEqualTo(404);
    assertThat(decide(otherOwner, requestId, "reject", "{\"reason\": \"No\"}").status()).isEqualTo(404);
    assertThat(request(owner, requestId).body().path("status").asString()).isEqualTo("PENDING");
  }

  @Test
  @DisplayName("list -> newest first, filtered by status and unit, paged")
  void listing() {
    var first = id(propose(technician, 2.0, 6.0, REASON));
    decide(technician, first, "cancel", null);
    var second = id(propose(technician, 2.0, 7.0, REASON));

    for (var caller : List.of(owner, technician)) {
      var all = list(caller, "?equipment_id=" + equipmentId);
      assertThat(all.path("total_elements").asLong()).isEqualTo(2);
      assertThat(all.path("content").path(0).path("id").asLong()).isEqualTo(second);
      assertThat(all.path("content").path(0).path("technician_name").asString()).isEqualTo("Jane Doe");
      var pending = list(caller, "?status=PENDING");
      assertThat(pending.path("content").size()).isEqualTo(1);
      assertThat(pending.path("content").path(0).path("id").asLong()).isEqualTo(second);
      var page = list(caller, "?page=1&size=1&status=PENDING,CANCELED");
      assertThat(page.path("total_pages").asInt()).isEqualTo(2);
      assertThat(page.path("content").path(0).path("id").asLong()).isEqualTo(first);
    }
    assertThat(call(owner, HttpMethod.GET, REQUESTS + "?status=UNKNOWN", null).status()).isEqualTo(400);
    assertThat(call(owner, HttpMethod.GET, REQUESTS + "?size=101", null).status()).isEqualTo(400);
  }

  @RepeatedTest(5)
  @DisplayName("concurrent decisions -> exactly one is stored, and the edge version moves once at most")
  void concurrentDecisions() throws Exception {
    var versionBefore = equipment().path("config_version").asInt();
    var requestId = id(propose(technician, 2.0, 6.0, REASON));

    var answers = atOnce(
        () -> decide(owner, requestId, "approve", null),
        () -> decide(owner, requestId, "approve", null),
        () -> decide(owner, requestId, "reject", "{\"reason\": \"No\"}"),
        () -> decide(technician, requestId, "cancel", null));

    assertThat(answers).extracting(Answer::status).containsExactlyInAnyOrder(200, 409, 409, 409);
    var approved = "APPROVED".equals(request(owner, requestId).body().path("status").asString());
    assertThat(equipment().path("config_version").asInt()).isEqualTo(approved ? versionBefore + 1 : versionBefore);
    assertThat(equipment().path("max_celsius").asDouble()).isEqualTo(approved ? 6.0 : 8.0);
  }

  @RepeatedTest(5)
  @DisplayName("concurrent proposals -> a single pending one is kept")
  void concurrentProposals() throws Exception {
    var answers = atOnce(
        () -> propose(technician, 2.0, 6.0, REASON),
        () -> propose(technician, 2.0, 7.0, REASON),
        () -> propose(technician, 3.0, 7.0, REASON));

    assertThat(answers).extracting(Answer::status).containsExactlyInAnyOrder(201, 409, 409);
    assertThat(list(owner, "?status=PENDING").path("total_elements").asLong()).isEqualTo(1);
  }

  @SafeVarargs
  private static List<Answer> atOnce(Callable<Answer>... calls) throws Exception {
    var barrier = new CyclicBarrier(calls.length);
    try (var executor = Executors.newFixedThreadPool(calls.length)) {
      var futures = Arrays.stream(calls)
          .map(call -> executor.submit(() -> {
            barrier.await();
            return call.call();
          }))
          .toList();
      var answers = new ArrayList<Answer>();
      for (var future : futures) {
        answers.add(future.get());
      }
      return answers;
    }
  }

  private Account owner() {
    return signUp("owner", "WEB", "\"ruc\": %d".formatted(RUC.incrementAndGet()), "/api/v1/profiles/owners/user/");
  }

  private Account technician() {
    return signUp("technician", "MOBILE",
        "\"speciality\": \"Refrigeration\", \"certification_number\": \"CERT-%s\"".formatted(shortId()),
        "/api/v1/profiles/technicians/user/");
  }

  private Account signUp(String role, String channel, String roleFields, String profilePath) {
    var username = role.charAt(0) + shortId();
    var signedUp = call(null, HttpMethod.POST, "/api/v1/authentication/sign-up/" + role, """
        {"username": "%s", "password": "%s", "email": "%s@example.com", "full_name": "Jane Doe",
         "phone": "+51 987654321", "street": "Av. Primavera", "number": "123", "city": "Lima",
         "postal_code": "15023", "country": "Peru", "accepted_legal_version": "2026-12-04",
         %s}""".formatted(username, PASSWORD, username, roleFields));
    assertThat(signedUp.status()).as("sign-up: %s", signedUp.body()).isEqualTo(201);
    var signedIn = call(null, HttpMethod.POST, "/api/v1/authentication/sign-in/local",
        "{\"username\": \"%s\", \"password\": \"%s\", \"channel\": \"%s\"}".formatted(username, PASSWORD, channel));
    assertThat(signedIn.status()).as("sign-in: %s", signedIn.body()).isEqualTo(200);
    var token = signedIn.body().path("token").asString();
    var profile = call(new Account(token, 0), HttpMethod.GET, profilePath + signedIn.body().path("id").asLong(), null);
    assertThat(profile.status()).as("profile: %s", profile.body()).isEqualTo(200);
    return new Account(token, profile.body().path("id").asLong());
  }

  private long assignedOrder() {
    var id = created(owner, "/api/v1/service-requests", """
        {"equipment_id": %d, "type": "REPAIR", "priority": "HIGH",
         "description": "The unit does not hold its range"}""".formatted(equipmentId));
    var assigned = call(owner, HttpMethod.PUT, "/api/v1/service-requests/" + id + "/assign",
        "{\"technician_profile_id\": %d}".formatted(technician.profileId()));
    assertThat(assigned.status()).as("assign: %s", assigned.body()).isEqualTo(200);
    return id;
  }

  private String order(String action) {
    return "/api/v1/service-requests/" + serviceRequestId + "/" + action;
  }

  private Answer propose(Account caller, double min, double max, String reason) {
    return call(caller, HttpMethod.POST, "/api/v1/assets/equipments/" + equipmentId + "/threshold-change-requests",
        "{\"min_celsius\": %s, \"max_celsius\": %s, \"reason\": \"%s\"}".formatted(min, max, reason));
  }

  private Answer decide(Account caller, long requestId, String action, String body) {
    return call(caller, HttpMethod.PUT, REQUESTS + "/" + requestId + "/" + action, body);
  }

  private Answer request(Account caller, long requestId) {
    return call(caller, HttpMethod.GET, REQUESTS + "/" + requestId, null);
  }

  private JsonNode list(Account caller, String query) {
    var answer = call(caller, HttpMethod.GET, REQUESTS + query, null);
    assertThat(answer.status()).isEqualTo(200);
    return answer.body();
  }

  /** Reads the unit without its connectivity, which is evaluated anew on every read. */
  private JsonNode equipment() {
    var unit = call(owner, HttpMethod.GET, "/api/v1/assets/equipments/" + equipmentId, null).body();
    ((ObjectNode) unit).remove("connectivity");
    return unit;
  }

  private void changeThreshold(double min, double max) {
    assertThat(call(owner, HttpMethod.PUT, "/api/v1/assets/equipments/" + equipmentId + "/threshold",
        "{\"min_celsius\": %s, \"max_celsius\": %s}".formatted(min, max)).status()).isEqualTo(200);
  }

  private JsonNode latestNotification(Account caller) {
    outboxEventDispatcher.dispatchPendingEvents();
    return call(caller, HttpMethod.GET, "/api/v1/notifications?type=THRESHOLD_CHANGE_REQUEST", null)
        .body().path("items").path(0);
  }

  private long created(Account caller, String path, String body) {
    var answer = call(caller, HttpMethod.POST, path, body);
    assertThat(answer.status()).as("%s: %s", path, answer.body()).isEqualTo(201);
    return id(answer);
  }

  private static long id(Answer answer) {
    return answer.body().path("id").asLong();
  }

  private static String shortId() {
    return UUID.randomUUID().toString().replace("-", "").substring(0, 12);
  }

  private Answer call(Account caller, HttpMethod method, String path, String body) {
    try {
      var request = MockMvcRequestBuilders.request(method, path);
      if (caller != null) {
        request.header("Authorization", "Bearer " + caller.token());
      }
      if (body != null) {
        request.contentType(MediaType.APPLICATION_JSON).content(body);
      }
      var response = mockMvc.perform(request).andReturn().getResponse();
      var content = response.getContentAsString(StandardCharsets.UTF_8);
      return new Answer(response.getStatus(), objectMapper.readTree(content.isBlank() ? "{}" : content));
    } catch (Exception e) {
      throw new IllegalStateException(method + " " + path, e);
    }
  }
}
