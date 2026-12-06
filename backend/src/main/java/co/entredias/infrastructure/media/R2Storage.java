package co.entredias.infrastructure.media;

import co.entredias.application.media.ObjectStorage;
import co.entredias.domain.Failure;
import co.entredias.domain.media.MediaRepository.Key;
import jakarta.annotation.PreDestroy;
import java.net.URI;
import java.nio.file.Path;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.*;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

@Component
class R2Storage implements ObjectStorage {
  private final S3Client storage;
  private final S3Presigner signer;
  private final String bucket;

  R2Storage(@Value("${R2_BUCKET:}") String bucket, @Value("${R2_ENDPOINT:}") String endpoint,
            @Value("${vala.r2.access-key:}") String accessKey,
            @Value("${vala.r2.secret-key:}") String secretKey) {
    this.bucket = bucket;
    if (bucket.isBlank()) {
      storage = null;
      signer = null;
      return;
    }
    var uri = URI.create(endpoint);
    var region = Region.of("auto");
    var client = S3Client.builder().region(region).endpointOverride(uri).forcePathStyle(true);
    var presigner = S3Presigner.builder().region(region).endpointOverride(uri)
        .serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(true).build());
    if (accessKey.isBlank() != secretKey.isBlank()) {
      throw new IllegalArgumentException("La configuración de credenciales R2 está incompleta");
    }
    if (!accessKey.isBlank()) {
      var credentials = StaticCredentialsProvider.create(AwsBasicCredentials.create(accessKey, secretKey));
      client.credentialsProvider(credentials);
      presigner.credentialsProvider(credentials);
    }
    storage = client.build();
    signer = presigner.build();
  }

  public boolean enabled() {
    return storage != null;
  }

  public void put(Key key, String mime, Path file) {
    try {
      storage.putObject(
          b -> b.bucket(bucket).key(key.objectKey()).contentType(mime),
          RequestBody.fromFile(file));
    } catch (SdkException ex) {
      throw new Failure(Failure.Reason.STORAGE_UNAVAILABLE);
    }
  }

  public URI location(Key key) {
    try {
      var signed =
          signer.presignGetObject(
              b ->
                  b.signatureDuration(Duration.ofMinutes(5))
                      .getObjectRequest(q -> q.bucket(bucket).key(key.objectKey())));
      return URI.create(signed.url().toString());
    } catch (SdkException ex) {
      throw new Failure(Failure.Reason.STORAGE_UNAVAILABLE);
    }
  }

  public void delete(Key key) {
    try {
      storage.deleteObject(b -> b.bucket(bucket).key(key.objectKey()));
    } catch (SdkException ex) {
      throw new Failure(Failure.Reason.STORAGE_UNAVAILABLE);
    }
  }

  @PreDestroy
  void close() {
    if (signer != null) signer.close();
    if (storage != null) storage.close();
  }
}
