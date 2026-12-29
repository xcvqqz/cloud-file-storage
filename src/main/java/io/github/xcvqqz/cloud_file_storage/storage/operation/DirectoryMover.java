package io.github.xcvqqz.cloud_file_storage.storage.operation;

import io.github.xcvqqz.cloud_file_storage.configuration.minio.MinioConfig;
import io.github.xcvqqz.cloud_file_storage.dto.response.resource.DirectoryResponse;
import io.github.xcvqqz.cloud_file_storage.exception.StorageException;
import io.github.xcvqqz.cloud_file_storage.mapper.ResourceMapper;
import io.minio.*;
import io.minio.messages.Item;
import org.springframework.stereotype.Component;

@Component
public class DirectoryMover extends AbstractMinioOperation{

    public static final String MOVE_DIRECTORY_EXCEPTION_MESSAGE = "Failed to move directory from %s to %s";

    public DirectoryMover(MinioConfig minioConfig, ResourceMapper resourceMapper, MinioClient minioClient) {
        super(minioConfig, resourceMapper, minioClient);
    }

    public DirectoryResponse execute(String from, String to) {

        try {
            Iterable<Result<Item>> results = minioClient.listObjects(
                    ListObjectsArgs.builder()
                            .bucket(minioConfig.getBucket())
                            .prefix(from)
                            .recursive(true)
                            .build()
            );

            for (Result<Item> result : results) {

                Item item = result.get();
                String sourceObject = item.objectName();
                String relativePath =
                        sourceObject.substring(from.length());

                String targetObject =
                        to + relativePath;

                minioClient.copyObject(
                        CopyObjectArgs.builder()
                                .bucket(minioConfig.getBucket())
                                .object(targetObject)
                                .source(
                                        CopySource.builder()
                                                .bucket(minioConfig.getBucket())
                                                .object(sourceObject)
                                                .build()
                                )
                                .build()
                );
            }


            results = minioClient.listObjects(
                    ListObjectsArgs.builder()
                            .bucket(minioConfig.getBucket())
                            .prefix(from)
                            .recursive(true)
                            .build()
            );

            for (Result<Item> result : results) {

                String objectName = result.get().objectName();

                minioClient.removeObject(
                        RemoveObjectArgs.builder()
                                .bucket(minioConfig.getBucket())
                                .object(objectName)
                                .build()
                );
            }

        } catch (Exception e) {
            throw new StorageException(
                    String.format(MOVE_DIRECTORY_EXCEPTION_MESSAGE, from, to),
                    e
            );
        }

        return resourceMapper.toDirectoryResponse(to);
    }
}