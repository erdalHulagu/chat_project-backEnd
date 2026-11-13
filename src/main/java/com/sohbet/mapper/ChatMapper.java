
package com.sohbet.mapper;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

import com.sohbet.DTO.ChatDTO;
import com.sohbet.DTO.UserDTO;
import com.sohbet.domain.Chat;
import com.sohbet.domain.Image;
import com.sohbet.domain.User;

@Mapper(
    componentModel = "spring",
    uses = MessageMapper.class
)
public interface ChatMapper {

    // Chat entity -> ChatDTO
    @Mapping(target = "createdBy", source = "createdBy.id")
    @Mapping(target = "admins", ignore = true)
    @Mapping(target = "users", ignore = true)
    @Mapping(target = "messages", source = "messages")
    @Mapping(
        target = "chatImage",
        source = "chatImage",
        qualifiedByName = "mapImagesToIds"
    )
    @Mapping(target = "chatProfileImage", source = "chatProfileImage.id")
    ChatDTO chatToChatDTO(Chat chat);

    // ChatDTO -> Chat entity
    @Mapping(
        target = "createdBy",
        source = "createdBy",
        qualifiedByName = "mapCreatedByIdToUser"
    )
    @Mapping(
        target = "admins",
        source = "admins",
        qualifiedByName = "mapUserDTOsToUsers"
    )
    @Mapping(
        target = "users",
        source = "users",
        qualifiedByName = "mapUserDTOsToUsers"
    )
    @Mapping(target = "messages", ignore = true)
    @Mapping(
        target = "chatImage",
        source = "chatImage",
        qualifiedByName = "mapIdsToImages"
    )
    @Mapping(target = "chatProfileImage", ignore = true)
    Chat chatDTOToChat(ChatDTO chatDTO);

    List<ChatDTO> chatListToChatDTOList(List<Chat> chats);

    // Kullanıcı ID -> User referansı
    @Named("mapCreatedByIdToUser")
    default User mapCreatedByIdToUser(Long userId) {

        if (userId == null) {
            return null;
        }

        User user = new User();
        user.setId(userId);

        return user;
    }

    // UserDTO set -> User set
    @Named("mapUserDTOsToUsers")
    default Set<User> mapUserDTOsToUsers(Set<UserDTO> userDTOs) {

        if (userDTOs == null) {
            return new HashSet<>();
        }

        return userDTOs.stream()
                .filter(dto -> dto != null && dto.getId() != null)
                .map(dto -> {
                    User user = new User();
                    user.setId(dto.getId());
                    return user;
                })
                .collect(Collectors.toSet());
    }

    // Image set -> ID set
    @Named("mapImagesToIds")
    default Set<String> mapImagesToIds(Set<Image> images) {

        if (images == null) {
            return new HashSet<>();
        }

        return images.stream()
                .filter(image -> image != null && image.getId() != null)
                .map(Image::getId)
                .collect(Collectors.toSet());
    }

    // ID set -> Image set
    @Named("mapIdsToImages")
    default Set<Image> mapIdsToImages(Set<String> imageIds) {

        if (imageIds == null) {
            return new HashSet<>();
        }

        return imageIds.stream()
                .filter(id -> id != null && !id.isBlank())
                .map(id -> {
                    Image image = new Image();
                    image.setId(id);
                    return image;
                })
                .collect(Collectors.toSet());
    }
}
