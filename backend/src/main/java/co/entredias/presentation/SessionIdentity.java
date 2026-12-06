package co.entredias.presentation;

import co.entredias.application.identity.IdentityCases.*;
import co.entredias.domain.Failure;
import jakarta.servlet.http.HttpServletRequest;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
record SessionIdentity(VerifySessionUseCase verifySession) {
  UUID owner(HttpServletRequest request) {
    var session = request.getSession(false);
    if (session == null
        || !(session.getAttribute("id") instanceof UUID id)
        || !(session.getAttribute("epoch") instanceof Integer epoch)) throw unauthorized();
    String expected = request.getHeader("X-Journal-Owner");
    if (expected != null && !expected.equals(id.toString())) throw unauthorized();
    verifySession.verify(new Identity(id, epoch));
    return id;
  }

  void identify(HttpServletRequest request, Identity identity) {
    close(request);
    var session = request.getSession(true);
    session.setAttribute("id", identity.id());
    session.setAttribute("epoch", identity.epoch());
  }

  void close(HttpServletRequest request) {
    var session = request.getSession(false);
    if (session != null) session.invalidate();
  }

  private Failure unauthorized() {
    return new Failure(Failure.Reason.UNAUTHENTICATED);
  }
}
