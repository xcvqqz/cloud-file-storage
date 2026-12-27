package io.github.xcvqqz.cloud_file_storage.storage;


import io.github.xcvqqz.cloud_file_storage.configuration.MinioConfig;
import io.github.xcvqqz.cloud_file_storage.dto.response.resource.DirectoryResponse;
import io.github.xcvqqz.cloud_file_storage.dto.response.resource.FileResponse;
import io.github.xcvqqz.cloud_file_storage.dto.response.resource.ResourceResponse;
import io.github.xcvqqz.cloud_file_storage.exception.ResourceNotFoundException;
import io.github.xcvqqz.cloud_file_storage.exception.StorageException;
import io.github.xcvqqz.cloud_file_storage.mapper.ResourceMapper;
import io.github.xcvqqz.cloud_file_storage.storage.operation.*;
import io.minio.*;
import io.minio.errors.*;
import io.minio.messages.Item;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
import org.springframework.security.core.parameters.P;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.util.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static io.github.xcvqqz.cloud_file_storage.entity.ResourceType.DIRECTORY;
import static io.github.xcvqqz.cloud_file_storage.entity.ResourceType.FILE;


@Component
@RequiredArgsConstructor
public class MinioStorage implements ObjectStorage {

    private final ResourceInfoProvider resourceInfoProvider;
    private final ObjectUploader objectUploader;
    private final DirectoryCreator directoryCreator;
    private final DirectoryContentProvider directoryContentProvider;
    private final ResourceSearcher resourceSearcher;
    private final DirectoryMover directoryMover;
    private final FileMover fileMover;
    private final ObjectDeleter objectDeleter;
    private final DirectoryDeleter directoryDeleter;
    private final ResourceExistenceChecker resourceExistenceChecker;
    private final DirectoryDownloader directoryDownloader;
    private final ObjectDownloader objectDownloader;

    @Override
    public ResourceResponse getResourceInfo(String path) {
        return resourceInfoProvider.execute(path);
    }

    @Override
    public FileResponse upload(String resourcePath, MultipartFile multipartFile) {
        return objectUploader.execute(resourcePath, multipartFile);
    }

    @Override
    public DirectoryResponse createDirectory(String path) {
        return directoryCreator.execute(path);
    }

    @Override
    public Resource downloadFile(String path) {
        return objectDownloader.execute(path);
    }

    @Override
    public Resource downloadDirectory(String path) {
        return directoryDownloader.execute(path);
    }

    @Override
    public List<ResourceResponse> getContentByDirectory(String path) {
        return directoryContentProvider.execute(path);
    }

    @Override
    public List<ResourceResponse> searchResources(String query, String userRoot) {
        return resourceSearcher.execute(query, userRoot);
    }

    @Override
    public DirectoryResponse moveDirectory(String from, String to) {
        return directoryMover.execute(from, to);
    }

    @Override
    public FileResponse moveFile(String from, String to) {
        return fileMover.execute(from, to);
    }

    @Override
    public void deleteObject(String filePath) {
        objectDeleter.execute(filePath);
    }

    @Override
    public void deleteDir(String dirPath) {
        directoryDeleter.execute(dirPath);
    }

    @Override
    public boolean resourceExists(String resourcePath) {
        return resourceExistenceChecker.execute(resourcePath);
    }

}