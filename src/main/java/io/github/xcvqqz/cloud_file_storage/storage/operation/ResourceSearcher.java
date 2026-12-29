package io.github.xcvqqz.cloud_file_storage.storage.operation;

import io.github.xcvqqz.cloud_file_storage.configuration.minio.MinioConfig;
import io.github.xcvqqz.cloud_file_storage.dto.response.resource.DirectoryResponse;
import io.github.xcvqqz.cloud_file_storage.dto.response.resource.FileResponse;
import io.github.xcvqqz.cloud_file_storage.dto.response.resource.ResourceResponse;
import io.github.xcvqqz.cloud_file_storage.exception.ResourceNotFoundException;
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
public class ResourceSearcher extends AbstractMinioOperation{

    public static final String NO_RESOURCES_FOUND =
            "No resources were found for your request, please try searching for your resource using a different keyword";
    public static final String RESOURCE_LIST_RETRIEVAL_ERROR_TEMPLATE =
            "An error occurred while retrieving the list of resources for the request - '%s' , please try again";

    public ResourceSearcher(MinioConfig minioConfig, ResourceMapper resourceMapper, MinioClient minioClient) {
        super(minioConfig, resourceMapper, minioClient);
    }

    public List<ResourceResponse> execute(String query, String userRoot) {

        try {
            Iterable<Result<Item>> results = minioClient.listObjects(
                    ListObjectsArgs.builder()
                            .bucket(minioConfig.getBucket())
                            .prefix(userRoot)
                            .recursive(true)
                            .build()
            );

            List<ResourceResponse> foundResources = new ArrayList<>();

            String normalizedQuery = query.toLowerCase();

            for (Result<Item> result : results) {

                Item item = result.get();

                String absolutePath = item.objectName();

                String relativePath = absolutePath.substring(userRoot.length());

                if (relativePath.endsWith("/")) {

                    String directoryName = relativePath.substring(
                            relativePath.substring(0, relativePath.length() - 1)
                                    .lastIndexOf("/") + 1,
                            relativePath.length() - 1
                    );

                    boolean hasContent = false;

                    for (Result<Item> child : minioClient.listObjects(
                            ListObjectsArgs.builder()
                                    .bucket(minioConfig.getBucket())
                                    .prefix(absolutePath)
                                    .recursive(true)
                                    .build()
                    )) {
                        Item childItem = child.get();

                        if (!childItem.objectName().equals(absolutePath)) {
                            hasContent = true;
                            break;
                        }
                    }

                    if (!hasContent) {
                        continue;
                    }

                    if (directoryName.toLowerCase().contains(normalizedQuery)) {

                        int lastSeparator = relativePath.lastIndexOf(
                                "/", relativePath.length() - 2
                        );

                        String parentPath = lastSeparator >= 0
                                ? relativePath.substring(0, lastSeparator + 1)
                                : "";

                        foundResources.add(
                                DirectoryResponse.builder()
                                        .name(directoryName)
                                        .path(parentPath)
                                        .type(DIRECTORY)
                                        .build()
                        );
                    }

                    continue;
                }

                int lastSeparator = relativePath.lastIndexOf("/");

                String fileName = relativePath.substring(lastSeparator + 1);

                String parentPath = lastSeparator >= 0
                        ? relativePath.substring(0, lastSeparator + 1)
                        : "";

                if (fileName.toLowerCase().contains(normalizedQuery)) {

                    foundResources.add(
                            FileResponse.builder()
                                    .path(parentPath)
                                    .name(fileName)
                                    .size(item.size())
                                    .type(FILE)
                                    .build()
                    );
                }
            }

            if (foundResources.isEmpty()) {
                throw new ResourceNotFoundException(NO_RESOURCES_FOUND);
            }

            return foundResources;

        } catch (ResourceNotFoundException e) {
            throw e;
        } catch (Exception e) {
            throw new StorageException(
                    String.format(RESOURCE_LIST_RETRIEVAL_ERROR_TEMPLATE, query),
                    e
            );
        }
    }
}