package io.github.xcvqqz.cloud_file_storage.service.resource;


import io.github.xcvqqz.cloud_file_storage.dto.request.ResourceRequest;
import io.github.xcvqqz.cloud_file_storage.dto.response.resource.FileResponse;
import io.github.xcvqqz.cloud_file_storage.dto.response.resource.ResourceResponse;
import io.github.xcvqqz.cloud_file_storage.entity.ResourceType;
import io.github.xcvqqz.cloud_file_storage.exception.ResourceAlreadyExistsException;
import io.github.xcvqqz.cloud_file_storage.resolver.ResourcePathResolver;
import io.github.xcvqqz.cloud_file_storage.storage.MinioStorage;
import io.github.xcvqqz.cloud_file_storage.validator.FileValidator;
import io.github.xcvqqz.cloud_file_storage.validator.ResourcePathValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class UploadResourceService {

    private final static String RESOURCE_ALREADY_EXISTS_MESSAGE = "The resource at path '%s' already exists, conflict";

    private final ResourcePathResolver pathResolver;
    private final MinioStorage minioStorage;
    private final ResourcePathValidator resourcePathValidator;
    private final FileValidator fileValidator;

    public ResourceResponse upload(ResourceRequest request, MultipartFile file) {

        fileValidator.validate(file);
        resourcePathValidator.validate(request);

        String path = pathResolver.resolve(request, file);

        if(minioStorage.resourceExists(path)){
            throw new ResourceAlreadyExistsException(String.format
                    (RESOURCE_ALREADY_EXISTS_MESSAGE, path.substring(path.indexOf("/")+1)));
        }

        minioStorage.upload(path, file);

        return FileResponse.builder()
                .path(request.path())
                .name(file.getOriginalFilename())
                .size(file.getSize())
                .type(ResourceType.FILE)
                .build();
    }


}