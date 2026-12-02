package co.entredias;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.server.ResponseStatusException;

@Component
class WriteGuard extends OncePerRequestFilter {

  private final String mediaOrigin =
    System.getenv("R2_ENDPOINT") == null
      ? ""
      : " " + java.net.URI.create(System.getenv("R2_ENDPOINT")).toASCIIString();

  protected void doFilterInternal(
    HttpServletRequest req,
    HttpServletResponse res,
    FilterChain chain
  ) throws ServletException, IOException {
    if (req.getRequestURI().startsWith("/api/")) {
      res.setHeader("Cache-Control", "private, no-store");
      res.setHeader("X-Content-Type-Options", "nosniff");
      if (
        !Set.of("GET", "HEAD", "OPTIONS").contains(req.getMethod()) &&
        !"journal".equals(req.getHeader("X-Entre-Dias"))
      ) {
        res.sendError(403);
        return;
      }
    }
    res.setHeader(
      "Content-Security-Policy",
      "default-src 'self'; script-src 'self'; style-src 'self' 'unsafe-inline'; img-src 'self' data: blob:" +
        mediaOrigin +
        "; media-src 'self' blob:" +
        mediaOrigin +
        "; font-src 'self' data:; frame-ancestors 'none'; object-src 'none'; base-uri 'self'"
    );
    chain.doFilter(req, res);
  }
}

@RestController
@RequestMapping("/api/v1")
class Access {

  final JdbcTemplate db;
  private final Accounts accounts;
  private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(12);

  Access(JdbcTemplate db, Accounts accounts) {
    this.db = db;
    this.accounts = accounts;
  }

  static ResponseStatusException error(int code) {
    return new ResponseStatusException(HttpStatus.valueOf(code));
  }

  static String hash(String s) {
    try {
      return HexFormat.of().formatHex(
        MessageDigest.getInstance("SHA-256").digest(
          s.getBytes(StandardCharsets.UTF_8)
        )
      );
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException(e);
    }
  }

  UUID owner(HttpServletRequest req) {
    var session = req.getSession(false);
    if (
      session == null || !(session.getAttribute("id") instanceof UUID id)
    ) throw error(401);
    var expected = req.getHeader("X-Journal-Owner");
    if (expected != null && !expected.equals(id.toString())) throw error(401);
    if (
      !Objects.equals(
        session.getAttribute("epoch"),
        db.queryForObject(
          "select epoch from account where id=?",
          Integer.class,
          id
        )
      )
    ) throw error(401);
    return id;
  }

  record Credentials(String email, String password, String code) {}

  String email(Credentials c) {
    if (
      c.email() == null ||
      !c.email().matches("^[^\\s@]{1,100}@[^\\s@]{1,150}$") ||
      c.password() == null ||
      c.password().length() > 150
    ) throw error(422);
    return c.email().strip().toLowerCase(Locale.ROOT);
  }

  String password(Credentials c) {
    if (
      c.password().length() < 10 ||
      c.password().getBytes(StandardCharsets.UTF_8).length > 72
    ) throw error(422);
    return encoder.encode(c.password());
  }

  String secret() {
    return UUID.randomUUID().toString() + UUID.randomUUID();
  }

  void limit(HttpServletRequest r) {
    int n = db.queryForObject(
      "insert into access_attempt values (?,1,now()) on conflict(address) do update set attempts=case when access_attempt.since<now()-interval '10 minutes' then 1 else access_attempt.attempts+1 end,since=case when access_attempt.since<now()-interval '10 minutes' then now() else access_attempt.since end returning attempts",
      Integer.class,
      r.getRemoteAddr()
    );
    if (n > 40) throw error(429);
  }

  void identify(HttpServletRequest req, UUID id, int epoch) {
    if (req.getSession(false) != null) req.getSession(false).invalidate();
    var s = req.getSession(true);
    s.setAttribute("id", id);
    s.setAttribute("epoch", epoch);
  }

  @GetMapping("/health")
  Map<String, Object> health() {
    return Map.of("ready", db.queryForObject("select 1", Integer.class) == 1);
  }

  @GetMapping("/me")
  Map<String, Object> me(HttpServletRequest req) {
    return Map.of("id", owner(req));
  }

  @PostMapping("/register")
  @Transactional
  Map<String, Object> register(
    @RequestBody Credentials c,
    HttpServletRequest req
  ) {
    var email = email(c);
    String invite = System.getenv("INVITE_CODE");
    if (c.code() == null || c.code().length() > 180) throw error(403);
    String codeHash = hash(c.code());
    if (
      invite != null &&
      MessageDigest.isEqual(hash(invite).getBytes(), codeHash.getBytes())
    ) db.update(
      "insert into invitation(hash,used) values (?,false) on conflict do nothing",
      codeHash
    );
    if (
      db.update(
        "update invitation set used=true where hash=? and used=false",
        codeHash
      ) != 1
    ) throw error(403);
    var id = UUID.randomUUID();
    var recovery = secret();
    db.update(
      "insert into account(id,email,password_hash,recovery_hash) values (?,?,?,?)",
      id,
      email,
      password(c),
      hash(recovery)
    );
    identify(req, id, 0);
    return Map.of("id", id, "recovery", recovery);
  }

  @PostMapping("/login")
  Map<String, Object> login(
    @RequestBody Credentials c,
    HttpServletRequest req
  ) {
    limit(req);
    Account account = accounts
      .findByEmail(email(c))
      .orElseThrow(() -> error(401));
    if (!encoder.matches(c.password(), account.passwordHash())) throw error(
      401
    );
    UUID id = account.id();
    identify(req, id, account.epoch());
    return Map.of("id", id);
  }

  @PostMapping("/recover")
  Map<String, Object> recover(
    @RequestBody Credentials c,
    HttpServletRequest req
  ) {
    limit(req);
    String mail = email(c),
      token = secret();
    if (
      db.update(
        "update account set password_hash=?,recovery_hash=?,epoch=epoch+1 where email=? and recovery_hash=?",
        password(c),
        hash(token),
        mail,
        hash(Objects.toString(c.code(), ""))
      ) != 1
    ) throw error(403);
    return Map.of("recovery", token);
  }

  @PostMapping("/logout")
  void logout(HttpServletRequest req) {
    if (req.getSession(false) != null) req.getSession(false).invalidate();
  }
}
