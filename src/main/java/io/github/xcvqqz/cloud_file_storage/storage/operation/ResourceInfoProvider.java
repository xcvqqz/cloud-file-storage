package io.github.xcvqqz.cloud_file_storage.storage.operation;

import io.github.xcvqqz.cloud_file_storage.configuration.minio.MinioConfig;
import io.github.xcvqqz.cloud_file_storage.dto.response.resource.DirectoryResponse;
import io.github.xcvqqz.cloud_file_storage.dto.response.resource.FileResponse;
import io.github.xcvqqz.cloud_file_storage.dto.response.resource.ResourceResponse;
import io.github.xcvqqz.cloud_file_storage.exception.ResourceNotFoundException;
import io.github.xcvqqz.cloud_file_storage.exception.StorageException;
import io.github.xcvqqz.cloud_file_storage.mapper.ResourceMapper;
import io.minio.*;
import io.minio.errors.ErrorResponseException;
import io.minio.messages.Item;
import org.springframework.stereotype.Component;

import java.util.Iterator;

@Component
public class ResourceInfoProvider extends AbstractMinioOperation {

    private static final String DIRECTORY_NOT_FOUND_MESSAGE =
            "The folder at the specified path was not found." +
                    " Please check that the folder exists or that the path was entered correctly";
    private static final String FILE_NOT_FOUND_MESSAGE = "The file at the specified path was not found. " +
            "Please check that the file exists or that the path was entered correctly";
    private static final String GET_DIR_INFO_FAILED_MESSAGE = "Failed to get directory info: ";
    private static final String GET_FILE_INFO_FAILED_MESSAGE = "Failed to get file information";

    public ResourceInfoProvider(MinioConfig minioConfig, ResourceMapper resourceMapper, MinioClient minioClient) {
        super(minioConfig, resourceMapper, minioClient);
    }

    public ResourceResponse execute(String path) {   //getResourceInfo

        return path.endsWith("/") ?
                getDirectoryInfo(path) :
                getFileInfo(path);
    }

    private DirectoryResponse getDirectoryInfo(String path) {

        try {
            Iterable<Result<Item>> results = minioClient.listObjects(
                    ListObjectsArgs.builder()
                            .bucket(minioConfig.getBucket())
                            .prefix(path)
                            .recursive(false)
                            .maxKeys(1)
                            .build()
            );

            Iterator<Result<Item>> iterator = results.iterator();

            if (!iterator.hasNext()) {
                throw new ResourceNotFoundException(
                        DIRECTORY_NOT_FOUND_MESSAGE
                );
            }
            iterator.next().get();

            return resourceMapper.toDirectoryResponse(path);

        } catch (ResourceNotFoundException e) {
            throw e;
        } catch (Exception e) {
            throw new StorageException(GET_DIR_INFO_FAILED_MESSAGE, e);
        }
    }

    private FileResponse getFileInfo(String path) {

        try {
            StatObjectResponse response = minioClient.statObject(
                    StatObjectArgs.builder()
                            .bucket(minioConfig.getBucket())
                            .object(path)
                            .build()
            );

            return resourceMapper.toFileResponse(path, response);

        } catch (ErrorResponseException e) {
            if ("NoSuchKey".equals(e.errorResponse().code())) {
                throw new ResourceNotFoundException(FILE_NOT_FOUND_MESSAGE);
            }
            throw new StorageException(GET_FILE_INFO_FAILED_MESSAGE);

        } catch (Exception e) {
            throw new StorageException(GET_FILE_INFO_FAILED_MESSAGE, e);
        }
    }


}
