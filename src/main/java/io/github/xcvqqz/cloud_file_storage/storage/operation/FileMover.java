package io.github.xcvqqz.cloud_file_storage.storage.operation;

import io.github.xcvqqz.cloud_file_storage.configuration.minio.MinioConfig;
import io.github.xcvqqz.cloud_file_storage.dto.response.resource.FileResponse;
import io.github.xcvqqz.cloud_file_storage.exception.StorageException;
import io.github.xcvqqz.cloud_file_storage.mapper.ResourceMapper;
import io.minio.*;
import org.springframework.stereotype.Component;


@Component
public class FileMover extends AbstractMinioOperation{

    public static final String MOVE_FILE_EXCEPTION_MESSAGE = "an error occurred while renaming the file";

    public FileMover(MinioConfig minioConfig, ResourceMapper resourceMapper, MinioClient minioClient) {
        super(minioConfig, resourceMapper, minioClient);
    }

    public FileResponse execute(String from, String to) {

        StatObjectResponse response;

        try {
            minioClient.copyObject(
                    CopyObjectArgs.builder()
                            .bucket(minioConfig.getBucket())
                            .object(to)
                            .source(
                                    CopySource.builder()
                                            .bucket(minioConfig.getBucket())
                                            .object(from)
                                            .build()
                            )
                            .build()
            );

            response = minioClient.statObject(
                    StatObjectArgs.builder()
                            .bucket(minioConfig.getBucket())
                            .object(to)
                            .build()
            );

            minioClient.removeObject(
                    RemoveObjectArgs.builder()
                            .bucket(minioConfig.getBucket())
                            .object(from)
                            .build()
            );

        } catch (Exception e) {
            throw new StorageException(MOVE_FILE_EXCEPTION_MESSAGE, e);
        }
        return resourceMapper.toFileResponse(to, response);
    }


}
