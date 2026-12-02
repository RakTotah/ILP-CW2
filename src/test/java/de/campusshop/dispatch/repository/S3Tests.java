package de.campusshop.dispatch.repository;

import de.campusshop.dispatch.config.DispatchProperties;
import de.campusshop.dispatch.exception.DuplicateManifestException;
import de.campusshop.dispatch.exception.ShipmentNotFoundException;
import de.campusshop.dispatch.mapper.ManifestMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.services.dynamodb.model.*;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;

import java.io.IOException;
import java.io.InputStream;

import static org.junit.jupiter.api.Assertions.assertThrowsExactly;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class S3Tests {

	private S3ManifestArchive s3Arch;
	@Mock
	private S3Client s3 = mock(S3Client.class);
	private final ManifestMapper mapper = new ManifestMapper();
	private final DispatchProperties properties = mock(DispatchProperties.class);

	@BeforeEach
	void setup(){
		when(properties.archive()).thenReturn(new DispatchProperties.Archive("hello"));
		s3Arch = new S3ManifestArchive(s3, properties);
	}

	@Test
	void postingNormallyCorrectlyTerminates(){
		// Make s3 throw, meaning the item does not exist
		when(s3.getObject(GetObjectRequest.builder()
				.responseContentType("application/json")
				.bucket(properties.archive().bucket())
				.key("123")
				.build())).thenThrow(NoSuchKeyException.class);

		s3Arch.archive("123", new byte[0]);
		verify(s3).putObject(any(PutObjectRequest.class), any(software.amazon.awssdk.core.sync.RequestBody.class));
	}

	@Test
	void postingDuplicateManifestThrows(){
		// Make s3 return normally, meaning the item exists
		when(s3.getObject(GetObjectRequest.builder()
				.responseContentType("application/json")
				.bucket(properties.archive().bucket())
				.key("123")
				.build())).thenReturn(new ResponseInputStream<>(GetObjectResponse.builder().build(), InputStream.nullInputStream()));

		assertThrowsExactly(DuplicateManifestException.class, () -> s3Arch.archive("123", new byte[0]));
	}

	@Test
	void failedByteReadThrows() throws IOException {
		// Make s3 return normally, meaning the item exists
		ResponseInputStream<GetObjectResponse> response = mock(ResponseInputStream.class);
		when(s3.getObject(GetObjectRequest.builder().bucket("hello").key("123").build()))
				.thenReturn(response);

		when(response.readAllBytes()).thenThrow(IOException.class);

		assertThrowsExactly(RuntimeException.class, () -> s3Arch.fetch("123"));
	}

	@Test
	void removingNonExistentObjectThrows(){
		when(s3.deleteObject(DeleteObjectRequest.builder().bucket("hello").key("123").build())).thenThrow(NoSuchKeyException.class);
		assertThrowsExactly(ShipmentNotFoundException.class, () -> s3Arch.remove("123"));
	}
}
