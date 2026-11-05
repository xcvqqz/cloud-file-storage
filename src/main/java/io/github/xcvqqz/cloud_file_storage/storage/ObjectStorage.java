package io.github.xcvqqz.cloud_file_storage.storage;


import io.github.xcvqqz.cloud_file_storage.dto.response.resource.FileResponse;
import io.github.xcvqqz.cloud_file_storage.dto.response.resource.ResourceResponse;
import io.minio.errors.*;
import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;

public interface ObjectStorage {



    ResourceResponse getResourceInfo(String path);

    void upload(String resourcePath, MultipartFile multipartFile);

    boolean bucketExist(String bucketName);

    Resource downloadFile(String path);

    void deleteObject(String filePath) throws ServerException, InsufficientDataException, ErrorResponseException, IOException, NoSuchAlgorithmException, InvalidKeyException, InvalidResponseException, XmlParserException, InternalException;

    void deleteDir(String dirPath);

    boolean resourceExists(String resourcePath);

    Resource downloadDirectory(String path);
}
