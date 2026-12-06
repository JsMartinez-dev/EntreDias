package co.entredias.presentation;

import co.entredias.application.media.MediaCases.Operations;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.util.UUID;
import org.springframework.core.io.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/media")
record MediaController(Operations media, SessionIdentity sessions) {
  record Uploaded(UUID id, String url, String type) {}

  @PostMapping
  Uploaded upload(@RequestParam MultipartFile file, HttpServletRequest request) throws IOException {
    var saved = media.upload(sessions.owner(request), file.getBytes());
    return new Uploaded(saved.id(), "/api/v1/media/" + saved.id(), saved.type());
  }

  @GetMapping("/{id}")
  ResponseEntity<Resource> read(@PathVariable UUID id, HttpServletRequest request) {
    var file = media.read(sessions.owner(request), id);
    if (file.location() != null)
      return ResponseEntity.status(HttpStatus.TEMPORARY_REDIRECT).location(file.location()).build();
    return ResponseEntity.ok()
        .contentType(MediaType.parseMediaType(file.mime()))
        .body(new AbstractResource() {
          @Override public String getDescription() { return "Private media"; }
          @Override public long contentLength() { return file.size(); }
          @Override public java.io.InputStream getInputStream() { return file.content().get(); }
        });
  }
}
