package io.github.xcvqqz.cloud_file_storage.mapper;


import java.util.*;

import io.github.xcvqqz.cloud_file_storage.dto.response.resource.DirectoryResponse;
import io.github.xcvqqz.cloud_file_storage.dto.response.resource.FileResponse;
import io.minio.StatObjectResponse;
import io.minio.messages.Item;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

@Mapper(componentModel = "spring")
public interface ResourceMapper {

    @Mapping(target = "name", source = "path", qualifiedByName = "fileName")
    @Mapping(target = "path", source = "path", qualifiedByName = "parentPath")
    @Mapping(target = "size", expression = "java(response.size())")
    @Mapping(target = "type", constant = "FILE")
    FileResponse toFileResponse(String path, StatObjectResponse response);

    @Mapping(target = "name", source = "path", qualifiedByName = "fileName")
    @Mapping(target = "path", source = "path", qualifiedByName = "parentPath")
    @Mapping(target = "type", constant = "DIRECTORY")
    DirectoryResponse toDirectoryResponse(String path);

    @Named("fileName")
    default String getFileName(String path) {
        String normalizedPath = path.endsWith("/")
                ? path.substring(0, path.length() - 1)
                : path;

        int lastSlash = normalizedPath.lastIndexOf('/');

        return normalizedPath.substring(lastSlash + 1);
    }

    @Named("parentPath")
    default String getParentPath(String path) {
        String normalizedPath = path.endsWith("/")
                ? path.substring(0, path.length() - 1)
                : path;

        String userRoot = normalizedPath.substring(
                0, normalizedPath.indexOf('/') + 1
        );

        int lastSlash = normalizedPath.lastIndexOf('/');

        return lastSlash < 0
                ? ""
                : normalizedPath.substring(userRoot.length(), lastSlash + 1);

    }
}
