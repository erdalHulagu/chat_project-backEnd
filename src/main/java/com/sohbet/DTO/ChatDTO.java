
package com.sohbet.DTO;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.sohbet.domain.Community;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Data
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ChatDTO {

    private Long id;

    private String chatName;

    private Boolean isGroup;

    private Long createdBy;

    private Set<UserDTO> admins = new HashSet<>();

    private Set<UserDTO> users = new HashSet<>();

    private List<MessageDTO> messages = new ArrayList<>();

    private Set<String> chatImage = new HashSet<>();

    private String chatProfileImage;
    
    private Long communityId;
    
    private String communityName;
}
