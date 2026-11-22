package de.campusshop.dispatch.repository;

import de.campusshop.dispatch.config.DispatchProperties;
import de.campusshop.dispatch.exception.DuplicateManifestException;
import de.campusshop.dispatch.exception.ShipmentNotFoundException;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;

import java.io.IOException;
import java.util.Optional;

/**
 * S3 implementation of {@link ManifestArchive}. The bucket is pre-created by the environment; never
 * create it here.
 *
 * <p>TODstudent): implement the three methods with the injected {@link S3Client} — see CW2 spec §4.1.
 */
@Repository
@Profile("!inmemory")
public class S3ManifestArchive implements ManifestArchive {

    private final S3Client s3;
    private final String bucket;

    public S3ManifestArchive(S3Client s3, DispatchProperties properties) {
        this.s3 = s3;
        this.bucket = properties.archive().bucket();
    }

    /** PutObject: the exact bytes, content type application/json. */
    @Override
    public void archive(String manifestKey, byte[] manifest) {
        // TODO: Unsure
        try {
            s3.getObject(GetObjectRequest.builder()
                    .responseContentType("application/json")
                    .bucket(bucket)
                    .key(manifestKey)
                    .build());
            // TODO Recheck that this is the correct error
            throw new DuplicateManifestException(String.format("Manifest of key %s already exists.", manifestKey));
        }
        catch (NoSuchKeyException e) {
            s3.putObject(
                    PutObjectRequest.builder().contentType("application/json")
                            .bucket(bucket)
                            .key(manifestKey)
                            .build(),
                    RequestBody.fromBytes(manifest)
            );
        }
    }

    /** GetObject: the stored bytes, or empty when the key does not exist. */
    @Override
    public Optional<byte[]> fetch(String manifestKey) {
        // TODO: Unsure
        ResponseInputStream<GetObjectResponse> response = s3.getObject(GetObjectRequest.builder().bucket(bucket).key(manifestKey).build());
        try {
            return Optional.of(response.readAllBytes());
        } catch (IOException e) {
			throw new RuntimeException(e);
		}
    }

    /** DeleteObject. */
    @Override
    public void remove(String manifestKey) {
        // TODO: Unsure
        try {
            s3.deleteObject(DeleteObjectRequest.builder().bucket(bucket).key(manifestKey).build());
        }
        catch (Exception e){
            // TODO Verify that this is the right exception
            throw new ShipmentNotFoundException(e.getMessage());
        }
        throw new UnsupportedOperationException("TODO: implement S3ManifestArchive.remove");
    }
}
