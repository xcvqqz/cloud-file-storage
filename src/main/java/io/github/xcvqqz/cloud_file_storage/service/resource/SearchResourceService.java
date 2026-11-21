package io.github.xcvqqz.cloud_file_storage.service.resource;


import io.github.xcvqqz.cloud_file_storage.dto.request.ResourceRequest;
import io.github.xcvqqz.cloud_file_storage.dto.response.resource.ResourceResponse;
import io.github.xcvqqz.cloud_file_storage.entity.User;
import io.github.xcvqqz.cloud_file_storage.resolver.ResourcePathResolver;
import io.github.xcvqqz.cloud_file_storage.service.auth.UserService;
import io.github.xcvqqz.cloud_file_storage.storage.MinioStorage;
import io.minio.MinioClient;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SearchResourceService {

    private final MinioStorage minioStorage;
    private final ResourcePathResolver pathResolver;

    public List<ResourceResponse> search(ResourceRequest request) {

        String path = request.path();
        String resolvePrefix = pathResolver.resolve(request).substring(0, path.indexOf("/") + 1);
        return minioStorage.searchResources(path, resolvePrefix);
    }
}
