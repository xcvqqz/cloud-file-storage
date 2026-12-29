package io.github.xcvqqz.cloud_file_storage.storage.operation;

import io.github.xcvqqz.cloud_file_storage.configuration.minio.MinioConfig;
import io.github.xcvqqz.cloud_file_storage.exception.ResourceNotFoundException;
import io.github.xcvqqz.cloud_file_storage.exception.StorageException;
import io.github.xcvqqz.cloud_file_storage.mapper.ResourceMapper;
import io.minio.ListObjectsArgs;
import io.minio.MinioClient;
import io.minio.Result;
import io.minio.messages.Item;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@Component
public class DirectoryDownloader extends AbstractMinioOperation {

    public static final String DIRECTORY_NOT_FOUND_MESSAGE =
            "The folder at the specified path was not found." +
                    " Please check that the folder exists or that the path was entered correctly";
    public static final String DOWNLOAD_FAILED_MESSAGE = "Failed to download resource: ";

    private final ObjectDownloader objectDownloader;

    public DirectoryDownloader(MinioConfig minioConfig, ResourceMapper resourceMapper, MinioClient minioClient, ObjectDownloader objectDownloader) {
        super(minioConfig, resourceMapper, minioClient);
        this.objectDownloader = objectDownloader;
    }

    public Resource execute(String path) {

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

                    try (InputStream inputStream = objectDownloader.execute(objectName).getInputStream()) {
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
}
