package io.github.xcvqqz.cloud_file_storage.service.resource;


import io.github.xcvqqz.cloud_file_storage.dto.request.ResourceRequest;
import io.github.xcvqqz.cloud_file_storage.dto.response.resource.DirectoryResponse;
import io.github.xcvqqz.cloud_file_storage.exception.ResourceAlreadyExistsException;
import io.github.xcvqqz.cloud_file_storage.resolver.ResourcePathResolver;
import io.github.xcvqqz.cloud_file_storage.storage.MinioStorage;
import io.github.xcvqqz.cloud_file_storage.validator.ResourcePathValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CreateDirectoryService {   //+

    private static final String FOLDER_ALREADY_EXISTS_MSG =
            "folder with username %s already exists. Conflict";

    private final MinioStorage minioStorage;
    private final ResourcePathResolver pathResolver;
    private final ResourcePathValidator pathValidator;

    public DirectoryResponse create(ResourceRequest request) {

        pathValidator.validate(request);

        String path = pathResolver.resolve(request.path());
        path = path.endsWith("/") ? path : path + "/";

            if (minioStorage.resourceExists(path)) {
                throw new ResourceAlreadyExistsException(
                        String.format(FOLDER_ALREADY_EXISTS_MSG, path.substring(path.indexOf("/") + 1)));
            }

        return minioStorage.createDirectory(path);

    }

}