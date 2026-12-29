package io.github.xcvqqz.cloud_file_storage.storage.operation;

import io.github.xcvqqz.cloud_file_storage.configuration.minio.MinioConfig;
import io.github.xcvqqz.cloud_file_storage.dto.response.resource.FileResponse;
import io.github.xcvqqz.cloud_file_storage.exception.StorageException;
import io.github.xcvqqz.cloud_file_storage.mapper.ResourceMapper;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.StatObjectArgs;
import io.minio.StatObjectResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;


@Component
public class ObjectUploader extends AbstractMinioOperation {

    public static final String UPLOAD_EXCEPTION_MESSAGE = "Failed to upload file: ";

    public ObjectUploader(MinioConfig minioConfig, ResourceMapper resourceMapper, MinioClient minioClient) {
        super(minioConfig, resourceMapper, minioClient);
    }

    public FileResponse execute(String resourcePath, MultipartFile file) {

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
}