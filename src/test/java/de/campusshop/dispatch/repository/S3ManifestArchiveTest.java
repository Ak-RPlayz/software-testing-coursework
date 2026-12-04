
package de.campusshop.dispatch.repository;

import de.campusshop.dispatch.config.DispatchProperties;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class S3ManifestArchiveTest {

    private S3Client s3;
    private S3ManifestArchive archive;

    private static final String BUCKET = "test-bucket";
    private static final String KEY = "manifests/carrier/shipment.json";

    @BeforeEach
    void setUp() {
        s3 = mock(S3Client.class);

        DispatchProperties properties = new DispatchProperties(
                new DispatchProperties.Archive(BUCKET),
                new DispatchProperties.Shipments("test-table"),
                null
        );

        archive = new S3ManifestArchive(s3, properties);
    }

    @Test
    void archivesExactOriginalBytes() throws Exception {

        byte[] original = """
                {
                    "manifestNo": "test",
                    "unknownField": "preserve me"
                }
                """.getBytes(StandardCharsets.UTF_8);

        archive.archive(KEY, original);

        ArgumentCaptor<PutObjectRequest> requestCaptor =
                ArgumentCaptor.forClass(PutObjectRequest.class);

        ArgumentCaptor<RequestBody> bodyCaptor =
                ArgumentCaptor.forClass(RequestBody.class);

        verify(s3).putObject(
                requestCaptor.capture(),
                bodyCaptor.capture()
        );

        PutObjectRequest request = requestCaptor.getValue();

        assertThat(request.bucket()).isEqualTo(BUCKET);
        assertThat(request.key()).isEqualTo(KEY);
        assertThat(request.contentType())
                .isEqualTo("application/json");

        byte[] archivedBytes;

        try (var stream = bodyCaptor.getValue()
                .contentStreamProvider().newStream()) {

            archivedBytes = stream.readAllBytes();
        }

        assertThat(archivedBytes).containsExactly(original);

        verifyNoMoreInteractions(s3);
    }

    @Test
    void retrievesOriginalManifestBytes() {

        byte[] original = """
                {"message":"unchanged"}
                """.getBytes(StandardCharsets.UTF_8);

        when(s3.getObjectAsBytes(any(GetObjectRequest.class)))
                .thenReturn(ResponseBytes.fromByteArray(
                        GetObjectResponse.builder().build(),
                        original
                ));

        assertThat(archive.fetch(KEY))
                .isPresent()
                .hasValueSatisfying(bytes ->
                        assertThat(bytes).containsExactly(original));

        ArgumentCaptor<GetObjectRequest> captor =
                ArgumentCaptor.forClass(GetObjectRequest.class);

        verify(s3).getObjectAsBytes(captor.capture());

        assertThat(captor.getValue().bucket())
                .isEqualTo(BUCKET);

        assertThat(captor.getValue().key())
                .isEqualTo(KEY);
    }

    @Test
    void returnsEmptyWhenObjectDoesNotExist() {

        when(s3.getObjectAsBytes(any(GetObjectRequest.class)))
                .thenThrow(NoSuchKeyException.builder()
                        .message("Object not found")
                        .build());

        assertThat(archive.fetch(KEY)).isEmpty();
    }

    @Test
    void doesNotHideUnexpectedStorageFailures() {

        when(s3.getObjectAsBytes(any(GetObjectRequest.class)))
                .thenThrow(S3Exception.builder()
                        .statusCode(500)
                        .message("Storage failure")
                        .build());

        assertThatThrownBy(() -> archive.fetch(KEY))
                .isInstanceOf(S3Exception.class);
    }

    @Test
    void deletesCorrectArchivedObject() {

        archive.remove(KEY);

        ArgumentCaptor<DeleteObjectRequest> captor =
                ArgumentCaptor.forClass(DeleteObjectRequest.class);

        verify(s3).deleteObject(captor.capture());

        assertThat(captor.getValue().bucket())
                .isEqualTo(BUCKET);

        assertThat(captor.getValue().key())
                .isEqualTo(KEY);

        verifyNoMoreInteractions(s3);
    }

    @Test
    void propagatesArchiveWriteFailure() {

        when(s3.putObject(
                any(PutObjectRequest.class),
                any(RequestBody.class)
        )).thenThrow(S3Exception.builder()
                .statusCode(503)
                .message("Storage unavailable")
                .build());

        assertThatThrownBy(() ->
                archive.archive(KEY, new byte[]{1, 2, 3}))
                .isInstanceOf(S3Exception.class);
    }
}
