package io.github.xcvqqz.cloud_file_storage.resolver;

import io.github.xcvqqz.cloud_file_storage.service.auth.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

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
}