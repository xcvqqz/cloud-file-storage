package io.github.xcvqqz.cloud_file_storage.service.resource;


import io.github.xcvqqz.cloud_file_storage.dto.request.ResourceRequest;
import io.github.xcvqqz.cloud_file_storage.dto.response.resource.FileResponse;
import io.github.xcvqqz.cloud_file_storage.dto.response.resource.ResourceResponse;
import io.github.xcvqqz.cloud_file_storage.entity.ResourceType;
import io.github.xcvqqz.cloud_file_storage.exception.ResourceAlreadyExistsException;
import io.github.xcvqqz.cloud_file_storage.resolver.ResourcePathResolver;
import io.github.xcvqqz.cloud_file_storage.storage.MinioStorage;
import io.github.xcvqqz.cloud_file_storage.validator.ObjectValidator;
import io.github.xcvqqz.cloud_file_storage.validator.ResourcePathValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.util.*;

@Service
@RequiredArgsConstructor
public class UploadResourceService {

    private final static String OBJECT_ALREADY_EXISTS_MESSAGE = "The object at path '%s' already exists, conflict";
    private final static String DIRECTORY_ALREADY_EXISTS_MESSAGE = "A directory with this name already exists";

    private final ResourcePathResolver pathResolver;
    private final MinioStorage minioStorage;
    private final ResourcePathValidator resourcePathValidator;
    private final ObjectValidator fileValidator;
    private final CreateDirectoryService createDirectoryService;

    public List<ResourceResponse> upload(ResourceRequest request, List<MultipartFile> objects) {

        resourcePathValidator.validate(request);

        String folderPath = request.path() == null
                ? ""
                : request.path();

        if (!folderPath.isEmpty() && !folderPath.endsWith("/")) {
            folderPath += "/";
        }


        Map<MultipartFile, String> filesToUpload = new LinkedHashMap<>();

        Set<String> directories = new LinkedHashSet<>();

        List<ResourceResponse> result = new ArrayList<>();


        for (MultipartFile object : objects) {

            fileValidator.validate(object);

            String originalObjectName = object.getOriginalFilename();

            String objectPath = folderPath + originalObjectName;

            String storagePath = pathResolver.resolve(objectPath);

            if (filesToUpload.containsValue(storagePath)) {
                throw new IllegalArgumentException(
                        "Duplicate file path: " + storagePath
                );
            }

            filesToUpload.put(object, storagePath);

            int lastSeparator = storagePath.lastIndexOf('/');

            if (lastSeparator >= 0) {
                String directoryPath = storagePath.substring(
                        0,
                        lastSeparator + 1
                );

                directories.add(directoryPath);
            }
        }

        for (String storagePath : filesToUpload.values()) {

            if (minioStorage.resourceExists(storagePath)) {
                throw new ResourceAlreadyExistsException(
                        String.format(OBJECT_ALREADY_EXISTS_MESSAGE, storagePath)
                );
            }
        }

        for (String directoryPath : directories) {
            if (!minioStorage.resourceExists(directoryPath)) {
                result.add(minioStorage.createDirectory(directoryPath));
            }
        }

        for (Map.Entry<MultipartFile, String> entry : filesToUpload.entrySet()) {

            MultipartFile file = entry.getKey();
            String storagePath = entry.getValue();

            result.add(minioStorage.upload(storagePath, file));

        }

        return result;
    }
}