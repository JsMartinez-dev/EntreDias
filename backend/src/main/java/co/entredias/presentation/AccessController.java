package co.entredias.presentation;

import co.entredias.application.identity.AccessLimiter;
import co.entredias.application.identity.IdentityCases.Operations;
import jakarta.servlet.http.HttpServletRequest;
import java.util.UUID;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
class AccessController {
  private final Operations identity;
  private final SessionIdentity sessions;
  private final AccessLimiter attempts;

  AccessController(Operations identity, SessionIdentity sessions, AccessLimiter attempts) {
    this.identity = identity;
    this.sessions = sessions;
    this.attempts = attempts;
  }

  record Credentials(String email, String password, String code) {}

  record Registration(String name, String email, String password) {}

  record Registered(UUID id, String recovery) {}

  record User(UUID id) {}

  record Recovered(String recovery) {}

  @GetMapping("/me")
  User me(HttpServletRequest req) {
    return new User(sessions.owner(req));
  }

  @PostMapping("/register")
  Registered register(@RequestBody Registration body, HttpServletRequest req) {
    attempts.check(req.getRemoteAddr());
    var result = identity.register(body.name(), body.email(), body.password());
    sessions.identify(req, result.identity());
    return new Registered(result.identity().id(), result.recovery());
  }

  @PostMapping("/login")
  User login(@RequestBody Credentials body, HttpServletRequest req) {
    attempts.check(req.getRemoteAddr());
    var user = identity.login(body.email(), body.password());
    sessions.identify(req, user);
    return new User(user.id());
  }

  @PostMapping("/recover")
  Recovered recover(@RequestBody Credentials body, HttpServletRequest req) {
    attempts.check(req.getRemoteAddr());
    return new Recovered(identity.recover(body.email(), body.password(), body.code()));
  }

  @PostMapping("/logout")
  void logout(HttpServletRequest req) {
    if (req.getSession(false) != null && req.getHeader("X-Journal-Owner") != null)
      sessions.owner(req);
    sessions.close(req);
  }
}
