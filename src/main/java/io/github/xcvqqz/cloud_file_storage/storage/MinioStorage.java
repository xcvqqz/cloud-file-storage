package io.github.xcvqqz.cloud_file_storage.storage;


import io.github.xcvqqz.cloud_file_storage.configuration.MinioConfig;
import io.github.xcvqqz.cloud_file_storage.dto.response.resource.DirectoryResponse;
import io.github.xcvqqz.cloud_file_storage.dto.response.resource.FileResponse;
import io.github.xcvqqz.cloud_file_storage.dto.response.resource.ResourceResponse;
import io.github.xcvqqz.cloud_file_storage.exception.ResourceNotFoundException;
import io.github.xcvqqz.cloud_file_storage.exception.StorageException;
import io.github.xcvqqz.cloud_file_storage.mapper.ResourceMapper;
import io.minio.*;
import io.minio.errors.*;
import io.minio.messages.Item;
import lombok.Builder;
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

@Slf4j
@RequiredArgsConstructor
@Component
public class MinioStorage implements ObjectStorage {

    private static final String DIRECTORY_NOT_FOUND_MESSAGE =
            "The folder at the specified path was not found." +
                    " Please check that the folder exists or that the path was entered correctly";

    private static final String FILE_NOT_FOUND_MESSAGE = "The file at the specified path was not found. " +
            "Please check that the file exists or that the path was entered correctly";

    private static final String MOVE_FILE_EXCEPTION_MESSAGE = "an error occurred while renaming the file";
    private static final String MOVE_DIRECTORY_EXCEPTION_MESSAGE = "Failed to move directory from %s to %s";
    private static final String UPLOAD_EXCEPTION_MESSAGE = "Failed to upload file: ";
    private static final String RESOURCE_NOT_FOUND_MESSAGE = "Resource not found: ";
    private static final String DOWNLOAD_FAILED_MESSAGE = "Failed to download resource: ";
    private static final String DELETE_DIR_ERROR_MESSAGE = "an error occurred while deleting the folder at path: ";
    private static final String DELETE_OBJECT_ERROR_MESSAGE = "Failed to delete object: ";
    private static final String GET_DIR_INFO_FAILED_MESSAGE = "Failed to get directory info: ";
    private static final String GET_FILE_INFO_FAILED_MESSAGE = "Failed to get file information";
    public static final String RESOURCE_AVAILABILITY_RETRIEVAL_ERROR = "An error occurred while retrieving information about the availability (boolean) of the resource";
    public static final String FILE_EXIST_INFO_RETRIEVAL_FAILED = "Failed to get file exist information";
    public static final String DIRECTORY_CREATION_FAILED = "Failed to create directory: ";
    public static final String NO_RESOURCES_FOUND =
            "No resources were found for your request, please try searching for your resource using a different keyword";
    public static final String RESOURCE_LIST_RETRIEVAL_ERROR_TEMPLATE =
            "An error occurred while retrieving the list of resources for the request - '%s' , please try again";
    public static final String FILE_OR_DIRECTORY_OPERATION_ERROR_TEMPLATE =
            "An error occurred while working with a file or directory%s";

    private final MinioConfig minioConfig;
    private final ResourceMapper resourceMapper;
    private final MinioClient minioClient;


    @Override
    public ResourceResponse getResourceInfo(String path) {

        return path.endsWith("/") ?
                getDirectoryInfo(path) :
                getFileInfo(path);
    }

    @Override
    public FileResponse moveFile(String from, String to) {

        StatObjectResponse response;

        try {
            minioClient.copyObject(
                    CopyObjectArgs.builder()
                            .bucket(minioConfig.getBucket())
                            .object(to)
                            .source(
                                    CopySource.builder()
                                            .bucket(minioConfig.getBucket())
                                            .object(from)
                                            .build()
                            )
                            .build()
            );

            response = minioClient.statObject(
                    StatObjectArgs.builder()
                            .bucket(minioConfig.getBucket())
                            .object(to)
                            .build()
            );

            minioClient.removeObject(
                    RemoveObjectArgs.builder()
                            .bucket(minioConfig.getBucket())
                            .object(from)
                            .build()
            );

        } catch (Exception e) {
            throw new StorageException(MOVE_FILE_EXCEPTION_MESSAGE, e);
        }
        return resourceMapper.toFileResponse(to, response);
    }

    @Override
    public DirectoryResponse moveDirectory(String from, String to) {

        try {
            Iterable<Result<Item>> results = minioClient.listObjects(
                    ListObjectsArgs.builder()
                            .bucket(minioConfig.getBucket())
                            .prefix(from)
                            .recursive(true)
                            .build()
            );

            for (Result<Item> result : results) {

                Item item = result.get();
                String sourceObject = item.objectName();
                String relativePath =
                        sourceObject.substring(from.length());

                String targetObject =
                        to + relativePath;

                minioClient.copyObject(
                        CopyObjectArgs.builder()
                                .bucket(minioConfig.getBucket())
                                .object(targetObject)
                                .source(
                                        CopySource.builder()
                                                .bucket(minioConfig.getBucket())
                                                .object(sourceObject)
                                                .build()
                                )
                                .build()
                );
            }


            results = minioClient.listObjects(
                    ListObjectsArgs.builder()
                            .bucket(minioConfig.getBucket())
                            .prefix(from)
                            .recursive(true)
                            .build()
            );

            for (Result<Item> result : results) {

                String objectName = result.get().objectName();

                minioClient.removeObject(
                        RemoveObjectArgs.builder()
                                .bucket(minioConfig.getBucket())
                                .object(objectName)
                                .build()
                );
            }

        } catch (Exception e) {
            throw new StorageException(
                    String.format(MOVE_DIRECTORY_EXCEPTION_MESSAGE, from, to),
                    e
            );
        }

        return resourceMapper.toDirectoryResponse(to);
    }


    @Override
    public FileResponse upload(String resourcePath, MultipartFile file) {

        try {
            minioClient.putObject(PutObjectArgs
                    .builder()
                    .bucket(minioConfig.getBucket())
                    .object(resourcePath)
                    .stream(
                            file.getInputStream(),
                            file.getSize(),
                            -1
                    )
                    .contentType(file.getContentType())
                    .build());

            StatObjectResponse response = minioClient.statObject(
                    StatObjectArgs.builder()
                            .bucket(minioConfig.getBucket())
                            .object(resourcePath)
                            .build());

            return resourceMapper.toFileResponse(resourcePath, response);


        } catch (Exception e) {
            throw new StorageException(UPLOAD_EXCEPTION_MESSAGE + file.getOriginalFilename(), e);
        }
    }

    @Override
    public Resource downloadFile(String path) {
        try {
            InputStream inputStream = minioClient.getObject(
                    GetObjectArgs.builder()
                            .bucket(minioConfig.getBucket())
                            .object(path)
                            .build()
            );
            return new InputStreamResource(inputStream);
        } catch (ErrorResponseException e) {
            if ("NoSuchKey".equals(e.errorResponse().code())) {
                throw new ResourceNotFoundException(RESOURCE_NOT_FOUND_MESSAGE + path);
            }
            throw new StorageException(DOWNLOAD_FAILED_MESSAGE + path, e);

        } catch (Exception e) {
            throw new StorageException(DOWNLOAD_FAILED_MESSAGE + path, e);
        }
    }

    @Override
    public void deleteDir(String dirPath) {

        try {
            Iterable<Result<Item>> results = minioClient.listObjects(
                    ListObjectsArgs.builder()
                            .bucket(minioConfig.getBucket())
                            .prefix(dirPath)
                            .recursive(true)
                            .build()
            );

            for (Result<Item> result : results) {
                Item item = result.get();
                deleteObject(item.objectName());
            }
            deleteObject(dirPath);

        } catch (Exception e) {
            throw new StorageException(DELETE_DIR_ERROR_MESSAGE + dirPath, e);
        }
    }

    @Override
    public void deleteObject(String objectPath) {

        try {
            minioClient.removeObject(
                    RemoveObjectArgs.builder()
                            .bucket(minioConfig.getBucket())
                            .object(objectPath)
                            .build()
            );
        } catch (Exception e) {
            throw new StorageException(DELETE_OBJECT_ERROR_MESSAGE + objectPath, e);
        }
    }

    @Override
    public Resource downloadDirectory(String path) {

        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();

        try {

            Iterable<Result<Item>> results = minioClient.listObjects(
                    ListObjectsArgs.builder()
                            .bucket(minioConfig.getBucket())
                            .prefix(path)
                            .recursive(true)
                            .build()
            );

            if (!results.iterator().hasNext()) {
                throw new ResourceNotFoundException(
                        DIRECTORY_NOT_FOUND_MESSAGE
                );
            }

            try (ZipOutputStream zipOutputStream = new ZipOutputStream(byteArrayOutputStream)) {

                for (Result<Item> result : results) {
                    Item item = result.get();
                    String objectName = item.objectName();

                    String relativePath = objectName.substring(path.length());

                    ZipEntry zipEntry = new ZipEntry(relativePath);

                    zipOutputStream.putNextEntry(zipEntry);

                    try (InputStream inputStream = downloadFile(objectName).getInputStream()) {
                        inputStream.transferTo(zipOutputStream);
                    }
                    zipOutputStream.closeEntry();
                }
            }
        } catch (ResourceNotFoundException e) {
            throw e;
        } catch (Exception e) {
            throw new StorageException(DOWNLOAD_FAILED_MESSAGE + path, e);
        }
        return new ByteArrayResource(byteArrayOutputStream.toByteArray());
    }


    private DirectoryResponse getDirectoryInfo(String path) {

        try {
            Iterable<Result<Item>> results = minioClient.listObjects(
                    ListObjectsArgs.builder()
                            .bucket(minioConfig.getBucket())
                            .prefix(path)
                            .recursive(false)
                            .maxKeys(1)
                            .build()
            );

            Iterator<Result<Item>> iterator = results.iterator();

            if (!iterator.hasNext()) {
                throw new ResourceNotFoundException(
                        DIRECTORY_NOT_FOUND_MESSAGE
                );
            }
            iterator.next().get();

            return resourceMapper.toDirectoryResponse(path);

        } catch (ResourceNotFoundException e) {
            throw e;
        } catch (Exception e) {
            throw new StorageException(GET_DIR_INFO_FAILED_MESSAGE, e);
        }
    }

    @Override
    public List<ResourceResponse> getContentByDirectory(String path) {

        List<ResourceResponse> resources = new ArrayList<>();

        try {
            Iterable<Result<Item>> results = minioClient.listObjects(
                    ListObjectsArgs.builder()
                            .bucket(minioConfig.getBucket())
                            .prefix(path)
                            .recursive(false)
                            .build()
            );

            for (Result<Item> result : results) {

                Item item = result.get();
                String absolutePath = item.objectName();

                if (absolutePath.equals(path)) {
                    continue;
                }

                int rootSeparator = absolutePath.indexOf("/") + 1;
                String relativePath = absolutePath.substring(rootSeparator);

                if (item.isDir()) {

                    String directoryPath = relativePath.substring(
                            0, relativePath.length() - 1
                    );

                    int lastSeparator = directoryPath.lastIndexOf("/");
                    String directoryName = directoryPath.substring(lastSeparator + 1);

                    String parentPath = lastSeparator >= 0
                            ? directoryPath.substring(0, lastSeparator + 1)
                            : "";

                    resources.add(
                            DirectoryResponse.builder()
                                    .name(directoryName)
                                    .path(parentPath)
                                    .type(DIRECTORY)
                                    .build()
                    );

                } else {

                    int lastSeparator = relativePath.lastIndexOf("/");

                    String fileName = relativePath.substring(lastSeparator + 1);

                    String parentPath = lastSeparator >= 0
                            ? relativePath.substring(0, lastSeparator + 1)
                            : "";

                    resources.add(
                            FileResponse.builder()
                                    .name(fileName)
                                    .path(parentPath)
                                    .size(item.size())
                                    .type(FILE)
                                    .build()
                    );
                }
            }

        } catch (Exception e) {
            throw new StorageException(GET_DIR_INFO_FAILED_MESSAGE, e);
        }

        return resources;
    }


    private FileResponse getFileInfo(String path) {

        try {
            StatObjectResponse response = minioClient.statObject(
                    StatObjectArgs.builder()
                            .bucket(minioConfig.getBucket())
                            .object(path)
                            .build()
            );

            return resourceMapper.toFileResponse(path, response);

        } catch (ErrorResponseException e) {
            if ("NoSuchKey".equals(e.errorResponse().code())) {
                throw new ResourceNotFoundException(FILE_NOT_FOUND_MESSAGE);
            }
            throw new StorageException(GET_FILE_INFO_FAILED_MESSAGE);

        } catch (Exception e) {
            throw new StorageException(GET_FILE_INFO_FAILED_MESSAGE, e);
        }
    }

    @Override
    public boolean resourceExists(String resourcePath) {
        if (resourcePath.endsWith("/")) {
            return directoryExists(resourcePath);
        } else {
            return fileExists(resourcePath);
        }
    }

    private boolean fileExists(String filePath) {
        try {
            minioClient.statObject(
                    StatObjectArgs.builder()
                            .bucket(minioConfig.getBucket())
                            .object(filePath)
                            .build()
            );
            return true;
        } catch (ErrorResponseException e) {
            if ("NoSuchKey".equals(e.errorResponse().code())) {
                return false;
            }
            throw new StorageException(FILE_EXIST_INFO_RETRIEVAL_FAILED, e);
        } catch (Exception e) {
            throw new StorageException(FILE_EXIST_INFO_RETRIEVAL_FAILED, e);
        }
    }

    @Override
    public DirectoryResponse createDirectory(String path) {

        try {
            minioClient.putObject(
                    PutObjectArgs.builder()
                            .bucket(minioConfig.getBucket())
                            .object(path)
                            .stream(
                                    new ByteArrayInputStream(new byte[0]),
                                    0,
                                    -1
                            )
                            .build());

            return resourceMapper.toDirectoryResponse(path);

        } catch (Exception e) {
            throw new StorageException(
                    DIRECTORY_CREATION_FAILED + path,
                    e
            );
        }
    }

    @Override
    public List<ResourceResponse> searchResources(String query, String userRoot) {

        try {
            Iterable<Result<Item>> results = minioClient.listObjects(
                    ListObjectsArgs.builder()
                            .bucket(minioConfig.getBucket())
                            .prefix(userRoot)
                            .recursive(true)
                            .build()
            );

            List<ResourceResponse> foundResources = new ArrayList<>();

            String normalizedQuery = query.toLowerCase();

            for (Result<Item> result : results) {

                Item item = result.get();

                String absolutePath = item.objectName();

                String relativePath = absolutePath.substring(userRoot.length());

                // Обрабатываем директории.
                if (relativePath.endsWith("/")) {

                    String directoryName = relativePath.substring(
                            relativePath.substring(0, relativePath.length() - 1)
                                    .lastIndexOf("/") + 1,
                            relativePath.length() - 1
                    );

                    boolean hasContent = false;

                    for (Result<Item> child : minioClient.listObjects(
                            ListObjectsArgs.builder()
                                    .bucket(minioConfig.getBucket())
                                    .prefix(absolutePath)
                                    .recursive(true)
                                    .build()
                    )) {
                        Item childItem = child.get();

                        if (!childItem.objectName().equals(absolutePath)) {
                            hasContent = true;
                            break;
                        }
                    }

                    if (!hasContent) {
                        continue;
                    }

                    if (directoryName.toLowerCase().contains(normalizedQuery)) {

                        int lastSeparator = relativePath.lastIndexOf(
                                "/", relativePath.length() - 2
                        );

                        String parentPath = lastSeparator >= 0
                                ? relativePath.substring(0, lastSeparator + 1)
                                : "";

                        foundResources.add(
                                DirectoryResponse.builder()
                                        .name(directoryName)
                                        .path(parentPath)
                                        .type(DIRECTORY)
                                        .build()
                        );
                    }

                    continue;
                }

                int lastSeparator = relativePath.lastIndexOf("/");

                String fileName = relativePath.substring(lastSeparator + 1);

                String parentPath = lastSeparator >= 0
                        ? relativePath.substring(0, lastSeparator + 1)
                        : "";

                if (fileName.toLowerCase().contains(normalizedQuery)) {

                    foundResources.add(
                            FileResponse.builder()
                                    .path(parentPath)
                                    .name(fileName)
                                    .size(item.size())
                                    .type(FILE)
                                    .build()
                    );
                }
            }

            if (foundResources.isEmpty()) {
                throw new ResourceNotFoundException(NO_RESOURCES_FOUND);
            }

            return foundResources;

        } catch (ResourceNotFoundException e) {
            throw e;
        } catch (Exception e) {
            throw new StorageException(
                    String.format(RESOURCE_LIST_RETRIEVAL_ERROR_TEMPLATE, query),
                    e
            );
        }
    }

    private boolean directoryExists(String directoryPath) {

        try {
            Iterable<Result<Item>> results = minioClient.listObjects(
                    ListObjectsArgs.builder()
                            .bucket(minioConfig.getBucket())
                            .prefix(directoryPath)
                            .recursive(false)
                            .maxKeys(1)
                            .build()
            );

            Iterator<Result<Item>> iterator = results.iterator();
            if (!iterator.hasNext()) {
                log.debug("Directory does not exist: {}", directoryPath);
                return false;
            }

            iterator.next().get();
            return true;
        } catch (ErrorResponseException e) {
            String code = e.errorResponse().code();
            if ("NoSuchKey".equals(code) || "NoSuchBucket".equals(code)) {
                return false;
            }
            throw new StorageException(FILE_EXIST_INFO_RETRIEVAL_FAILED, e);
        } catch (Exception e) {
            throw new StorageException(FILE_EXIST_INFO_RETRIEVAL_FAILED, e);
        }
    }
}