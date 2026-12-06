package co.entredias.presentation;

import co.entredias.application.media.MediaCases.Operations;
import co.entredias.application.media.AudioCompressionPort;
import co.entredias.application.media.TemporaryMedia;
import co.entredias.domain.Failure;
import co.entredias.domain.media.MediaRules;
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
  record Uploaded(UUID id, String url, String type, int originalSize, int size) {}

  @PostMapping
  Uploaded upload(@RequestParam MultipartFile file, @RequestParam(defaultValue = "opus") String audioFormat,
      HttpServletRequest request) {
    var owner = sessions.owner(request);
    if (file.getSize() > MediaRules.MAX_UPLOAD) throw new Failure(Failure.Reason.TOO_LARGE);
    var format = switch (audioFormat) {
      case "opus" -> AudioCompressionPort.Format.OPUS;
      case "aac" -> AudioCompressionPort.Format.AAC;
      default -> throw new Failure(Failure.Reason.INVALID_INPUT);
    };
    try (var source = new TemporaryMedia()) {
      file.transferTo(source.path());
      var saved = media.upload(owner, source.path(), format);
      return new Uploaded(saved.id(), "/api/v1/media/" + saved.id(), saved.type(), saved.originalSize(), saved.size());
    } catch (IOException ex) {
      throw new Failure(Failure.Reason.STORAGE_UNAVAILABLE);
    }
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
