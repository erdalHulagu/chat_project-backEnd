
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
import com.sohbet.domain.Community;
import com.sohbet.domain.Image;
import com.sohbet.domain.User;

@Mapper(componentModel = "spring", uses = MessageMapper.class)
public interface ChatMapper {

    // Chat Entity -> ChatDTO
    @Mapping(target = "createdBy", source = "createdBy.id")
    @Mapping(target = "admins", ignore = true)
    @Mapping(target = "users", source = "users", qualifiedByName = "mapUsersToUserDTOs")
    @Mapping(target = "messages", source = "messages")
    @Mapping(target = "chatImage", source = "chatImage", qualifiedByName = "mapImagesToIds")
    @Mapping(target = "chatProfileImage", source = "chatProfileImage.id")
    @Mapping(target = "communityId", source = "community.id")
    @Mapping(target = "communityName", source = "community.communityName")
    ChatDTO chatToChatDTO(Chat chat);


    // ChatDTO -> Chat Entity
    @Mapping(target = "createdBy", source = "createdBy", qualifiedByName = "mapCreatedByIdToUser")
    @Mapping(target = "admins", ignore = true)
    @Mapping(target = "users", source = "users", qualifiedByName = "mapUserDTOsToUsers")
    @Mapping(target = "messages", ignore = true)
    @Mapping(target = "chatImage", source = "chatImage", qualifiedByName = "mapIdsToImages")
    @Mapping(target = "chatProfileImage", ignore = true)
    @Mapping(target = "community", source = "communityId", qualifiedByName = "mapCommunityIdToCommunity")
    Chat chatDTOToChat(ChatDTO chatDTO);


    // Chat list -> ChatDTO list
    List<ChatDTO> chatListToChatDTOList(List<Chat> chats);


    // User Entity -> UserDTO
    @Named("mapUsersToUserDTOs")
    default Set<UserDTO> mapUsersToUserDTOs(Set<User> users) {

        if (users == null) {
            return new HashSet<>();
        }

        return users.stream()
                .filter(user -> user != null)
                .map(user -> {

                    UserDTO dto = new UserDTO();

                    dto.setId(user.getId());
                    dto.setFirstName(user.getFirstName());
                    dto.setLastName(user.getLastName());
                    dto.setEmail(user.getEmail());
                    dto.setPhone(user.getPhone());

                    Image profileImage = user.getProfileImage();

                    if (profileImage != null) {
                        dto.setProfileImage(profileImage.getId());
                    } else {
                        dto.setProfileImage(null);
                    }

                    return dto;

                })
                .collect(Collectors.toSet());
    }


    // UserDTO -> User Entity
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


    // CreatedBy ID -> User Entity
    @Named("mapCreatedByIdToUser")
    default User mapCreatedByIdToUser(Long userId) {

        if (userId == null) {
            return null;
        }

        User user = new User();
        user.setId(userId);

        return user;
    }


    // Community ID -> Community Entity
    @Named("mapCommunityIdToCommunity")
    default Community mapCommunityIdToCommunity(Long communityId) {

        if (communityId == null) {
            return null;
        }

        Community community = new Community();
        community.setId(communityId);

        return community;
    }


    // Image Entity -> Image ID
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


    // Image ID -> Image Entity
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
