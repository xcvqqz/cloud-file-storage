package io.github.xcvqqz.cloud_file_storage.storage.operation;

import io.github.xcvqqz.cloud_file_storage.configuration.minio.MinioConfig;
import io.github.xcvqqz.cloud_file_storage.exception.StorageException;
import io.github.xcvqqz.cloud_file_storage.mapper.ResourceMapper;
import io.minio.MinioClient;
import io.minio.RemoveObjectArgs;
import org.springframework.stereotype.Component;


@Component
public class ObjectDeleter extends AbstractMinioOperation {

    private static final String DELETE_OBJECT_ERROR_MESSAGE = "Failed to delete object: ";

    public ObjectDeleter(MinioConfig minioConfig, ResourceMapper resourceMapper, MinioClient minioClient) {
        super(minioConfig, resourceMapper, minioClient);
    }


    public void execute(String objectPath) {

        try {
            minioClient.removeObject(
                    RemoveObjectArgs.builder()
                            .bucket(minioConfig.getBucket())
                            .object(objectPath)
                            .build()
            );
        } catch (Exception e) {
            throw new StorageException(DELETE_OBJECT_ERROR_MESSAGE + objectPath, e);
        }
    }

}
