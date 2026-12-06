package co.entredias.domain.media;

import static co.entredias.domain.Failure.Reason.*;

import co.entredias.domain.Failure;
import java.nio.charset.StandardCharsets;

public final class MediaRules {
  private MediaRules() {}

  public static final long QUOTA = 512L * 1024 * 1024;
  public static final int MAX_UPLOAD = 25 * 1024 * 1024;

  public static String inspect(byte[] header, long size) {
    if (size > MAX_UPLOAD) throw new Failure(TOO_LARGE);
    String mime = type(header);
    if (mime.startsWith("image/") && size > 10 * 1024 * 1024) throw new Failure(TOO_LARGE);
    return mime;
  }

  private static boolean starts(byte[] b, int... prefix) {
    if (b.length < prefix.length) return false;
    for (int i = 0; i < prefix.length; i++) if ((b[i] & 255) != prefix[i]) return false;
    return true;
  }

  private static String type(byte[] bytes) {
    if (bytes.length < 12) throw new Failure(INVALID_INPUT);
    String tag = new String(bytes, 0, 12, StandardCharsets.ISO_8859_1);
    if (starts(bytes, 255, 216, 255)) return "image/jpeg";
    if (starts(bytes, 137, 80, 78, 71, 13, 10, 26, 10)) return "image/png";
    if (tag.startsWith("RIFF") && tag.endsWith("WEBP")) return "image/webp";
    if (tag.startsWith("RIFF") && tag.endsWith("WAVE")) return "audio/wav";
    if (tag.startsWith("OggS")) return "audio/ogg";
    if (tag.startsWith("fLaC")) return "audio/flac";
    if (tag.substring(4, 8).equals("ftyp")) return "audio/mp4";
    if (tag.startsWith("ID3") || ((bytes[0] & 255) == 255 && (bytes[1] & 224) == 224))
      return "audio/unknown"; // MP3 and ADTS AAC can share sync prefixes.
    throw new Failure(UNSUPPORTED_MEDIA);
  }
}
