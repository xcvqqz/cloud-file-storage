package io.github.xcvqqz.cloud_file_storage.storage.operation;

import io.github.xcvqqz.cloud_file_storage.configuration.MinioConfig;
import io.github.xcvqqz.cloud_file_storage.exception.StorageException;
import io.github.xcvqqz.cloud_file_storage.mapper.ResourceMapper;
import io.minio.ListObjectsArgs;
import io.minio.MinioClient;
import io.minio.Result;
import io.minio.messages.Item;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
public class DirectoryDeleter extends AbstractMinioOperation {

    private static final String DELETE_DIR_ERROR_MESSAGE = "an error occurred while deleting the folder at path: ";

    private final ObjectDeleter objectDeleter;

    public DirectoryDeleter(MinioConfig minioConfig, ResourceMapper resourceMapper, MinioClient minioClient, ObjectDeleter objectDeleter) {
        super(minioConfig, resourceMapper, minioClient);
        this.objectDeleter = objectDeleter;
    }


    public void execute(String dirPath) {

        try {
            Iterable<Result<Item>> results = minioClient.listObjects(
                    ListObjectsArgs.builder()
                            .bucket(minioConfig.getBucket())
                            .prefix(dirPath)
                            .recursive(true)
                            .build()
            );

            for (Result<Item> result : results) {
                Item item = result.get();
                objectDeleter.execute(item.objectName());
            }
            objectDeleter.execute(dirPath);

        } catch (Exception e) {
            throw new StorageException(DELETE_DIR_ERROR_MESSAGE + dirPath, e);
        }
    }
}
