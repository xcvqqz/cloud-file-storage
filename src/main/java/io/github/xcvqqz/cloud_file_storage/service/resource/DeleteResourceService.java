package io.github.xcvqqz.cloud_file_storage.service.resource;


import io.github.xcvqqz.cloud_file_storage.dto.request.ResourceRequest;
import io.github.xcvqqz.cloud_file_storage.dto.response.resource.ResourceResponse;
import io.github.xcvqqz.cloud_file_storage.entity.ResourceType;
import io.github.xcvqqz.cloud_file_storage.resolver.ResourcePathResolver;
import io.github.xcvqqz.cloud_file_storage.storage.MinioStorage;
import io.github.xcvqqz.cloud_file_storage.validator.ResourcePathValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class DeleteResourceService {

    private final MinioStorage minioStorage;
    private final GetResourceInfoService getResourceInfoService;
    private final ResourcePathResolver pathResolver;
    private final ResourcePathValidator resourcePathValidator;

    public void delete(ResourceRequest request){

        resourcePathValidator.validate(request);
        String path = pathResolver.resolve(request);

        ResourceResponse response = getResourceInfoService.getResourceInfo(request);

        if(response.getType() == ResourceType.DIRECTORY){
            minioStorage.deleteDir(path);
        } else {
            minioStorage.deleteObject(path);
        }
    }
}
