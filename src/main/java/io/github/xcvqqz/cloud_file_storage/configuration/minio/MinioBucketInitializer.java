package io.github.xcvqqz.cloud_file_storage.configuration.minio;

import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class MinioBucketInitializer implements CommandLineRunner {

    @Value("${minio.bucket}")
    private String bucket;

    private final MinioClient minioClient;

    @Override
    public void run(String... args) throws Exception {

        if (!minioClient.bucketExists(
                BucketExistsArgs.builder()
                        .bucket(bucket)
                        .build())) {

            minioClient.makeBucket(
                    MakeBucketArgs.builder()
                            .bucket(bucket)
                            .build());

            log.info("MinIO bucket '{}' created successfully", bucket);

        } else {
            log.info("MinIO bucket '{}' already exists", bucket);
        }
    }

}