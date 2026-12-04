package pe.edu.upc.ice.track.platform.profiles.infrastructure.ratelimiting;

import org.springframework.stereotype.Component;
import pe.edu.upc.ice.track.platform.profiles.application.internal.outboundservices.ratelimiting.DirectorySearchRateLimiterPort;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory sliding-window limiter for the directory reads: at most {@value #MAX_READS} reads per key
 * within any {@value #WINDOW_SECONDS}-second window, both directories together.
 *
 * <p>Enough for a person typing - clients wait 300 ms after the last keystroke - and too little to walk
 * a directory by trying every pair of letters. Counters live in this instance only, as the address
 * validation and sign-in throttling do. Each key keeps the instants of its recent reads; those older
 * than the window are dropped on every call, so memory is bounded by the reads of the last minute.</p>
 */
@Component
public class DirectorySearchRateLimiter implements DirectorySearchRateLimiterPort {

  /** Reads allowed per key within one window. */
  static final int MAX_READS = 60;

  /** Length of the sliding window, in seconds. */
  static final long WINDOW_SECONDS = 60;

  private static final Duration WINDOW = Duration.ofSeconds(WINDOW_SECONDS);

  private final Clock clock;
  private final Map<String, Deque<Instant>> reads = new ConcurrentHashMap<>();

  public DirectorySearchRateLimiter() {
    this(Clock.systemUTC());
  }

  DirectorySearchRateLimiter(Clock clock) {
    this.clock = clock;
  }

  // inherited javadoc
  @Override
  public boolean tryAcquire(String key) {
    var now = clock.instant();
    var window = reads.computeIfAbsent(key, ignored -> new ArrayDeque<>());
    synchronized (window) {
      while (!window.isEmpty() && window.peekFirst().plus(WINDOW).isBefore(now)) {
        window.pollFirst();
      }
      if (window.size() >= MAX_READS) {
        return false;
      }
      window.addLast(now);
      return true;
    }
  }
}
