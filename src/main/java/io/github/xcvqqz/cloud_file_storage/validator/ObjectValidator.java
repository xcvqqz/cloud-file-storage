package io.github.xcvqqz.cloud_file_storage.validator;


import io.github.xcvqqz.cloud_file_storage.exception.BadRequestException;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Component
public class ObjectValidator {

    private static final String FILE_NULL_MESSAGE =
            "File must not be null";

    private static final String FILE_NAME_NULL_MESSAGE =
            "File name must not be null or blank";


    public void validate(MultipartFile object) {

        if (object == null) {
            throw new BadRequestException(FILE_NULL_MESSAGE);
        }

        if (object.getOriginalFilename() == null ||
                object.getOriginalFilename().isBlank()) {
            throw new BadRequestException(FILE_NAME_NULL_MESSAGE);
        }
    }
}
