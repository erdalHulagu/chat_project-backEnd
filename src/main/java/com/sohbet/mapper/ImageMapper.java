package com.sohbet.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.sohbet.DTO.ImageDTO;
import com.sohbet.domain.Image;

@Mapper(componentModel = "spring")
public interface ImageMapper {

    @Mapping(source = "filePath", target = "url")
    @Mapping(source = "length", target = "size")
    ImageDTO imageToImageDTO(Image image);

    default String mapFilePathToUrl(String filePath) {
        return filePath != null
                ? filePath
                : "No file path available";
    }
}