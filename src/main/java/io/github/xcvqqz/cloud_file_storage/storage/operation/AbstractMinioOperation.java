package io.github.xcvqqz.cloud_file_storage.storage.operation;

import io.github.xcvqqz.cloud_file_storage.configuration.minio.MinioConfig;
import io.github.xcvqqz.cloud_file_storage.mapper.ResourceMapper;
import io.minio.MinioClient;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public abstract class AbstractMinioOperation {

    protected final MinioConfig minioConfig;
    protected final ResourceMapper resourceMapper;
    protected final MinioClient minioClient;

}