package io.github.xcvqqz.cloud_file_storage.resolver;


import io.github.xcvqqz.cloud_file_storage.dto.request.ResourceRequest;
import io.github.xcvqqz.cloud_file_storage.entity.ResourceType;
import io.github.xcvqqz.cloud_file_storage.exception.BadRequestException;
import io.github.xcvqqz.cloud_file_storage.service.auth.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

@Component
@RequiredArgsConstructor
public class ResourcePathResolver {

    private final UserService userService;

    public String resolve(String folderPath){

       return String.format(
                "user-%d-files/%s",
               userService.getCurrentUserId(),
                folderPath);
    }

    public String getUserRootPrefix(){
        return String.format(
                "user-%d-files/",
                userService.getCurrentUserId());
    }


    public String resolve(String folderPath, String originalFilename){

        if (!folderPath.endsWith("/")) {
            folderPath += "/";
        }

        return String.format(
                "user-%d-files/%s%s",
                userService.getCurrentUserId(),
                folderPath,
                originalFilename
        );
    }



}
