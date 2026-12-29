package io.github.xcvqqz.cloud_file_storage.storage.operation;

import io.github.xcvqqz.cloud_file_storage.configuration.minio.MinioConfig;
import io.github.xcvqqz.cloud_file_storage.exception.StorageException;
import io.github.xcvqqz.cloud_file_storage.mapper.ResourceMapper;
import io.minio.ListObjectsArgs;
import io.minio.MinioClient;
import io.minio.Result;
import io.minio.StatObjectArgs;
import io.minio.errors.ErrorResponseException;
import io.minio.messages.Item;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Iterator;

@Component
@Slf4j
public class ResourceExistenceChecker extends AbstractMinioOperation {

    public static final String FILE_EXIST_INFO_RETRIEVAL_FAILED = "Failed to get file exist information";

    public ResourceExistenceChecker(MinioConfig minioConfig, ResourceMapper resourceMapper, MinioClient minioClient) {
        super(minioConfig, resourceMapper, minioClient);
    }

    public boolean execute(String resourcePath) {
        if (resourcePath.endsWith("/")) {
            return directoryExists(resourcePath);
        } else {
            return fileExists(resourcePath);
        }
    }

    private boolean fileExists(String filePath) {
        try {
            minioClient.statObject(
                    StatObjectArgs.builder()
                            .bucket(minioConfig.getBucket())
                            .object(filePath)
                            .build()
            );
            return true;
        } catch (ErrorResponseException e) {
            if ("NoSuchKey".equals(e.errorResponse().code())) {
                return false;
            }
            throw new StorageException(FILE_EXIST_INFO_RETRIEVAL_FAILED, e);
        } catch (Exception e) {
            throw new StorageException(FILE_EXIST_INFO_RETRIEVAL_FAILED, e);
        }
    }

    private boolean directoryExists(String directoryPath) {

        try {
            Iterable<Result<Item>> results = minioClient.listObjects(
                    ListObjectsArgs.builder()
                            .bucket(minioConfig.getBucket())
                            .prefix(directoryPath)
                            .recursive(false)
                            .maxKeys(1)
                            .build()
            );

            Iterator<Result<Item>> iterator = results.iterator();
            if (!iterator.hasNext()) {
                log.debug("Directory does not exist: {}", directoryPath);
                return false;
            }

            iterator.next().get();
            return true;
        } catch (ErrorResponseException e) {
            String code = e.errorResponse().code();
            if ("NoSuchKey".equals(code) || "NoSuchBucket".equals(code)) {
                return false;
            }
            throw new StorageException(FILE_EXIST_INFO_RETRIEVAL_FAILED, e);
        } catch (Exception e) {
            throw new StorageException(FILE_EXIST_INFO_RETRIEVAL_FAILED, e);
        }
    }
}