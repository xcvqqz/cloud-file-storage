package io.github.xcvqqz.cloud_file_storage.storage.operation;

import io.github.xcvqqz.cloud_file_storage.configuration.minio.MinioConfig;
import io.github.xcvqqz.cloud_file_storage.dto.response.resource.DirectoryResponse;
import io.github.xcvqqz.cloud_file_storage.dto.response.resource.FileResponse;
import io.github.xcvqqz.cloud_file_storage.dto.response.resource.ResourceResponse;
import io.github.xcvqqz.cloud_file_storage.exception.StorageException;
import io.github.xcvqqz.cloud_file_storage.mapper.ResourceMapper;
import io.minio.ListObjectsArgs;
import io.minio.MinioClient;
import io.minio.Result;
import io.minio.messages.Item;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

import static io.github.xcvqqz.cloud_file_storage.entity.ResourceType.DIRECTORY;
import static io.github.xcvqqz.cloud_file_storage.entity.ResourceType.FILE;

@Component
public class DirectoryContentProvider extends AbstractMinioOperation {

    private static final String GET_DIR_INFO_FAILED_MESSAGE = "Failed to get directory info: ";

    public DirectoryContentProvider(MinioConfig minioConfig, ResourceMapper resourceMapper, MinioClient minioClient) {
        super(minioConfig, resourceMapper, minioClient);
    }

    public List<ResourceResponse> execute(String path) {   //getContentByDirectory

        List<ResourceResponse> resources = new ArrayList<>();

        try {
            Iterable<Result<Item>> results = minioClient.listObjects(
                    ListObjectsArgs.builder()
                            .bucket(minioConfig.getBucket())
                            .prefix(path)
                            .recursive(false)
                            .build()
            );

            for (Result<Item> result : results) {

                Item item = result.get();
                String absolutePath = item.objectName();

                if (absolutePath.equals(path)) {
                    continue;
                }

                int rootSeparator = absolutePath.indexOf("/") + 1;
                String relativePath = absolutePath.substring(rootSeparator);

                if (item.isDir()) {

                    String directoryPath = relativePath.substring(
                            0, relativePath.length() - 1
                    );

                    int lastSeparator = directoryPath.lastIndexOf("/");
                    String directoryName = directoryPath.substring(lastSeparator + 1);

                    String parentPath = lastSeparator >= 0
                            ? directoryPath.substring(0, lastSeparator + 1)
                            : "";

                    resources.add(
                            DirectoryResponse.builder()
                                    .name(directoryName)
                                    .path(parentPath)
                                    .type(DIRECTORY)
                                    .build()
                    );

                } else {

                    int lastSeparator = relativePath.lastIndexOf("/");

                    String fileName = relativePath.substring(lastSeparator + 1);

                    String parentPath = lastSeparator >= 0
                            ? relativePath.substring(0, lastSeparator + 1)
                            : "";

                    resources.add(
                            FileResponse.builder()
                                    .name(fileName)
                                    .path(parentPath)
                                    .size(item.size())
                                    .type(FILE)
                                    .build()
                    );
                }
            }

        } catch (Exception e) {
            throw new StorageException(GET_DIR_INFO_FAILED_MESSAGE, e);
        }

        return resources;
    }
}
