package io.github.xcvqqz.cloud_file_storage.storage;


import io.github.xcvqqz.cloud_file_storage.dto.response.resource.DirectoryResponse;
import io.github.xcvqqz.cloud_file_storage.dto.response.resource.FileResponse;
import io.github.xcvqqz.cloud_file_storage.dto.response.resource.ResourceResponse;
import io.minio.errors.*;
import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.util.List;

public interface ObjectStorage {



    ResourceResponse getResourceInfo(String path);

    FileResponse upload(String resourcePath, MultipartFile multipartFile);

    DirectoryResponse createDirectory(String path);

    Resource downloadFile(String path);

    List<ResourceResponse> getContentByDirectory(String path);

    List<ResourceResponse> searchResources(String query, String userRoot);

    DirectoryResponse moveDirectory(String from, String to);
    FileResponse moveFile(String from, String to);

    void deleteObject(String filePath);

    void deleteDir(String dirPath);

    boolean resourceExists(String resourcePath);

    Resource downloadDirectory(String path);
}
