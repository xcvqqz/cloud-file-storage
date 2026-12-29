package io.github.xcvqqz.cloud_file_storage.storage.operation;

import io.github.xcvqqz.cloud_file_storage.configuration.minio.MinioConfig;
import io.github.xcvqqz.cloud_file_storage.dto.response.resource.DirectoryResponse;
import io.github.xcvqqz.cloud_file_storage.exception.StorageException;
import io.github.xcvqqz.cloud_file_storage.mapper.ResourceMapper;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;

@Component
public class DirectoryCreator extends AbstractMinioOperation {

    public static final String DIRECTORY_CREATION_FAILED = "Failed to create directory: ";

    public DirectoryCreator(MinioConfig minioConfig, ResourceMapper resourceMapper, MinioClient minioClient) {
        super(minioConfig, resourceMapper, minioClient);
    }


    public DirectoryResponse execute(String path) {

        try {
            minioClient.putObject(
                    PutObjectArgs.builder()
                            .bucket(minioConfig.getBucket())
                            .object(path)
                            .stream(
                                    new ByteArrayInputStream(new byte[0]),
                                    0,
                                    -1
                            )
                            .build());

            return resourceMapper.toDirectoryResponse(path);

        } catch (Exception e) {
            throw new StorageException(
                    DIRECTORY_CREATION_FAILED + path,
                    e
            );
        }
    }

}
