
package com.sohbet.DTO;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.sohbet.domain.Image;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class UserDTO {

    private Long id;

    private String firstName;

    private String lastName;

    private String email;

    private String phone;

    private String address;

    private String postCode;

    private LocalDateTime updateAt;

    private LocalDateTime createAt;

    private Boolean builtIn;

    private String profileImage;

    private List<MessageDTO> messages = new ArrayList<>();

    private Set<String> myImages = new HashSet<>();

    private Set<String> roles = new HashSet<>();

    private List<ChatDTO> chatList = new ArrayList<>();

    private List<ChatDTO> chats = new ArrayList<>();

    private Set<ChatDTO> chatAdmins = new HashSet<>();

    private List<UserDTO> friends = new ArrayList<>();
}
