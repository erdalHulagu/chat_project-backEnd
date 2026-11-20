package com.sohbet.mapper;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

import com.sohbet.DTO.UserDTO;
import com.sohbet.domain.Image;
import com.sohbet.domain.Role;
import com.sohbet.domain.User;

@Mapper(componentModel = "spring", uses = { ChatMapper.class, MessageMapper.class })
public interface UserMapper {

    @Mapping(target = "profileImage", source = "profileImage", qualifiedByName = "profileImage")
    @Mapping(target = "myImages", source = "myImages", qualifiedByName = "mapImages")
    @Mapping(target = "roles", source = "roles", qualifiedByName = "mapRolesToSetString")
    @Mapping(target = "friends", source = "friends", qualifiedByName = "mapFriends")
    UserDTO userToUserDto(User user);

    @Mapping(target = "password", ignore = true)
    @Mapping(target = "roles", ignore = true)
    @Mapping(target = "chatList", ignore = true)
    @Mapping(target = "messages", ignore = true)
    @Mapping(target = "myImages", ignore = true)
    @Mapping(target = "chats", ignore = true)
    @Mapping(target = "chatAdmins", ignore = true)
    @Mapping(target = "friends", ignore = true)
    @Mapping(target = "profileImage.id", source = "profileImage")
    User userDTOToUser(UserDTO userDTO);

    Set<UserDTO> mapUserListToUserDTOList(Set<User> userList);

    @Named("mapFriends")
    default Set<UserDTO> mapFriends(Set<User> friends) {
        if (friends == null) {
            return new HashSet<>();
        }

        return friends.stream()
                .filter(friend -> friend != null)
                .map(this::userToUserDto)
                .collect(Collectors.toSet());
    }

    @Named("mapRolesToSetString")
    default Set<String> mapRolesToSetString(Set<Role> roles) {
        if (roles == null) {
            return new HashSet<>();
        }

        return roles.stream()
                .filter(role -> role != null && role.getType() != null)
                .map(role -> role.getType().getName())
                .collect(Collectors.toSet());
    }

    @Named("mapImages")
    default Set<String> mapImages(Set<Image> images) {
        if (images == null) {
            return new HashSet<>();
        }

        return images.stream()
                .filter(image -> image != null && image.getId() != null)
                .map(Image::getId)
                .collect(Collectors.toSet());
    }

    @Named("profileImage")
    default String profileImage(Image image) {
        return image != null ? image.getId() : null;
    }
    
    @Named("mapFriends")
    default List<UserDTO> mapFriends(List<User> friends) {
        if (friends == null) {
            return new ArrayList<>();
        }

        return friends.stream()
                .filter(friend -> friend != null)
                .map(friend -> {
                    UserDTO dto = new UserDTO();
                    dto.setId(friend.getId());
                    dto.setFirstName(friend.getFirstName());
                    dto.setLastName(friend.getLastName());
                    dto.setProfileImage(
                        friend.getProfileImage() != null
                            ? friend.getProfileImage().getId()
                            : null
                    );
                    return dto;
                })
                .collect(Collectors.toList());
    }
}