package dev.markdsouza.godmodecode.integrity;

import dev.markdsouza.godmodecode.user.RecognitionCookie;
import dev.markdsouza.godmodecode.user.User;
import dev.markdsouza.godmodecode.user.UserService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.time.Clock;
import java.time.Duration;
import java.util.Arrays;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Rate limits, enforced here rather than at the edge.
 *
 * Cloudflare's free tier allows one rate-limiting rule, and there are four
 * things to limit. The binding one is Unclaimed User creation per source
 * address: once guests are ranked, minting identities is how a Leaderboard gets
 * farmed (ADR-0007). Issuing a Challenge and submitting either kind of Run are
 * limited per User and per address, Solve Runs tightest because judging is the
 * only expensive thing this application does.
 *
 * Counted before the request reaches a controller, refused or not — hammering
 * an endpoint with garbage spends the same allowance as using it.
 *
 * In memory, because there is exactly one api instance (ADR-0009); a restart
 * forgives everybody, which costs nothing anyone would notice.
 */
@Configuration
@EnableConfigurationProperties(RateLimits.Properties.class)
class RateLimits implements WebMvcConfigurer {

    /**
     * The allowances, per window. Proposed rather than tuned — see
     * application.yaml for the figures and why.
     */
    @ConfigurationProperties("gmc.rate-limits")
    record Properties(Allowance unclaimedUsers, Allowance challenges, Allowance typingRuns, Allowance solveRuns) {}

    /** @param perUser absent where there is no User yet to count against. */
    record Allowance(int perAddress, Integer perUser, Duration window) {}

    private final Properties properties;
    private final UserService users;
    private final Clock clock;

    RateLimits(Properties properties, UserService users, Clock clock) {
        this.properties = properties;
        this.users = users;
        this.clock = clock;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new Limit(properties.unclaimedUsers())).addPathPatterns("/api/users");
        registry.addInterceptor(new Limit(properties.challenges()))
                .addPathPatterns("/api/challenges", "/api/patterns/*/challenges");
        registry.addInterceptor(new Limit(properties.typingRuns())).addPathPatterns("/api/typing-runs");
        registry.addInterceptor(new Limit(properties.solveRuns())).addPathPatterns("/api/solve-runs");
    }

    /** One allowance, over the POSTs to the paths it is registered on. */
    private final class Limit implements HandlerInterceptor {

        private final Window perAddress;
        private final Window perUser;

        Limit(Allowance allowance) {
            this.perAddress = new Window(allowance.perAddress(), allowance.window());
            this.perUser = allowance.perUser() == null ? null : new Window(allowance.perUser(), allowance.window());
        }

        @Override
        public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
            if (!"POST".equals(request.getMethod())) {
                return true;
            }
            // The address first: it costs nothing to check, and the User lookup
            // behind it is a database read an abuser should not get for free.
            if (!perAddress.admit(ClientAddress.of(request))) {
                return refuse(response, perAddress);
            }
            if (perUser != null) {
                // No User means the controller answers 401 and does no work, so
                // there is nothing further to count.
                Optional<User> user = recognitionKey(request).flatMap(users::recognise);
                if (user.isPresent() && !perUser.admit(user.get().id().toString())) {
                    return refuse(response, perUser);
                }
            }
            return true;
        }

        private boolean refuse(HttpServletResponse response, Window window) {
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setHeader(HttpHeaders.RETRY_AFTER, Long.toString(window.secondsUntilReset()));
            return false;
        }
    }

    private static Optional<String> recognitionKey(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        return cookies == null
                ? Optional.empty()
                : Arrays.stream(cookies)
                        .filter(cookie -> RecognitionCookie.NAME.equals(cookie.getName()))
                        .map(Cookie::getValue)
                        .findFirst();
    }

    /**
     * A fixed window of counts per key, all of them discarded together when it
     * ends — which is what bounds the memory to the keys seen in one window.
     *
     * ponytail: fixed window lets up to twice the allowance through across a
     * window boundary; a sliding log per key if that burst ever matters.
     */
    private final class Window {

        private record Counts(long startedAt, ConcurrentHashMap<String, AtomicInteger> byKey) {}

        private final int allowance;
        private final long lengthMillis;
        private final AtomicReference<Counts> current;

        Window(int allowance, Duration length) {
            this.allowance = allowance;
            this.lengthMillis = length.toMillis();
            this.current = new AtomicReference<>(new Counts(clock.millis(), new ConcurrentHashMap<>()));
        }

        boolean admit(String key) {
            return counts().byKey().computeIfAbsent(key, k -> new AtomicInteger()).incrementAndGet() <= allowance;
        }

        long secondsUntilReset() {
            long remaining = counts().startedAt() + lengthMillis - clock.millis();
            return Math.max(1, (remaining + 999) / 1000);
        }

        private Counts counts() {
            long now = clock.millis();
            return current.updateAndGet(counts ->
                    now - counts.startedAt() >= lengthMillis ? new Counts(now, new ConcurrentHashMap<>()) : counts);
        }
    }
}
