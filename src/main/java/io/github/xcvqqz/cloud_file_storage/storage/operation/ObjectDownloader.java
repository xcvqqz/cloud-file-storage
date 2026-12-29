package io.github.xcvqqz.cloud_file_storage.storage.operation;

import io.github.xcvqqz.cloud_file_storage.configuration.minio.MinioConfig;
import io.github.xcvqqz.cloud_file_storage.exception.ResourceNotFoundException;
import io.github.xcvqqz.cloud_file_storage.exception.StorageException;
import io.github.xcvqqz.cloud_file_storage.mapper.ResourceMapper;
import io.minio.GetObjectArgs;
import io.minio.MinioClient;
import io.minio.errors.ErrorResponseException;
import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import java.io.InputStream;

@Component
public class ObjectDownloader extends AbstractMinioOperation {

    public static final String RESOURCE_NOT_FOUND_MESSAGE = "Resource not found: ";
    public static final String DOWNLOAD_FAILED_MESSAGE = "Failed to download resource: ";

    public ObjectDownloader(MinioConfig minioConfig, ResourceMapper resourceMapper, MinioClient minioClient) {
        super(minioConfig, resourceMapper, minioClient);
    }

    public Resource execute(String path) {
        try {
            InputStream inputStream = minioClient.getObject(
                    GetObjectArgs.builder()
                            .bucket(minioConfig.getBucket())
                            .object(path)
                            .build()
            );
            return new InputStreamResource(inputStream);
        } catch (ErrorResponseException e) {
            if ("NoSuchKey".equals(e.errorResponse().code())) {
                throw new ResourceNotFoundException(RESOURCE_NOT_FOUND_MESSAGE + path);
            }
            throw new StorageException(DOWNLOAD_FAILED_MESSAGE + path, e);

        } catch (Exception e) {
            throw new StorageException(DOWNLOAD_FAILED_MESSAGE + path, e);
        }
    }
}