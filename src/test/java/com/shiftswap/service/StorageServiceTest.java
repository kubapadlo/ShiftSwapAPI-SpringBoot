package com.shiftswap.service;

import com.shiftswap.config.TestAppProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedGetObjectRequest;

import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StorageServiceTest {

    @Mock
    private S3Client s3Client;

    @Mock
    private S3Presigner s3Presigner;

    @Mock
    private PresignedGetObjectRequest presignedRequest;

    private StorageService storageService;

    @BeforeEach
    void setUp() {
        storageService = new StorageService(s3Client, s3Presigner, TestAppProperties.valid());
    }

    @Test
    void uploadSendsFileToBucket() {
        byte[] csv = "name,email,hours\n".getBytes(StandardCharsets.UTF_8);

        storageService.upload("reports/1.csv", csv, "text/csv");

        ArgumentCaptor<PutObjectRequest> captor = ArgumentCaptor.forClass(PutObjectRequest.class);
        verify(s3Client).putObject(captor.capture(), any(RequestBody.class));
        PutObjectRequest request = captor.getValue();
        assertEquals("shiftswap-test", request.bucket());
        assertEquals("reports/1.csv", request.key());
        assertEquals("text/csv", request.contentType());
    }

    @Test
    void generateDownloadUrlReturnsLinkValidForTenMinutes() throws Exception {
        URL url = URI.create("https://test.r2.dev/reports/1.csv?signature=abc").toURL();
        when(presignedRequest.url()).thenReturn(url);
        when(s3Presigner.presignGetObject(any(GetObjectPresignRequest.class))).thenReturn(presignedRequest);

        String result = storageService.generateDownloadUrl("reports/1.csv");

        assertEquals(url.toString(), result);
        ArgumentCaptor<GetObjectPresignRequest> captor = ArgumentCaptor.forClass(GetObjectPresignRequest.class);
        verify(s3Presigner).presignGetObject(captor.capture());
        GetObjectPresignRequest request = captor.getValue();
        assertEquals(Duration.ofMinutes(10), request.signatureDuration());
        assertEquals("shiftswap-test", request.getObjectRequest().bucket());
        assertEquals("reports/1.csv", request.getObjectRequest().key());
    }
}
