package com.sohbet.service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.sohbet.DTO.ChatDTO;
import com.sohbet.DTO.UserDTO;
import com.sohbet.DTOresponse.Response;
import com.sohbet.domain.Chat;
import com.sohbet.domain.Community;
import com.sohbet.domain.Image;
import com.sohbet.domain.User;
import com.sohbet.enums.RoleType;
import com.sohbet.exception.BadRequestException;
import com.sohbet.exception.ResourceNotFoundException;
import com.sohbet.exception.message.ErrorMessage;
import com.sohbet.mapper.ChatMapper;
import com.sohbet.mapper.UserMapper;
import com.sohbet.repository.ChatRepository;
import com.sohbet.repository.CommunityRepository;
import com.sohbet.repository.UserRepository;
import com.sohbet.request.AdminUserUpdateRequest;
import com.sohbet.request.GroupChatRequest;

import jakarta.transaction.Transactional;
import jakarta.validation.Valid;

@Service
public class ChatService {

	@Autowired
	private ChatRepository chatRepository;

	@Autowired
	private UserService userService;

	@Autowired
	private UserMapper userMapper;

	@Autowired
	private ChatMapper chatMapper;

	@Autowired
	private ImageService imageService;

	@Autowired
	private UserRepository userRepository;
	
	@Autowired
	private CommunityRepository communityRepository;

	public ChatDTO createSingleChat(Long userId) {

		User currentUser = userService.getCurrentUser();
		User user = userService.getUserById(userId);

		Chat isChatExist = chatRepository.findSingleChatByUserIds(currentUser, user);

		if (isChatExist != null) {
			ChatDTO chatDTO = chatMapper.chatToChatDTO(isChatExist);

			return chatDTO;

		}

		Set<User> users = new HashSet<>();
		users.add(user);
		users.add(currentUser);

		Set<User> adminSet = new HashSet<>();
		adminSet.add(currentUser);

		Chat chat = new Chat();
		chat.setCreatedBy(currentUser);
		chat.setAdmins(adminSet);
		chat.getUsers().addAll(users);
		chat.setIsGroup(false);

		Chat newChat = chatRepository.save(chat);
		return chatMapper.chatToChatDTO(newChat);

	}

	// -------------------- create chat with user-----------------

	@Transactional
	public ChatDTO createChat(Long userId) {

		UserDTO currentUserDTO = userService.findUserProfile();
		User currentUser = userMapper.userDTOToUser(currentUserDTO);

		User user = userService.getUserById(userId);

		// Kendisiyle sohbet oluşturulmasını engelle.
		if (currentUser.getId().equals(user.getId())) {
			throw new IllegalArgumentException("You cannot create a chat with yourself.");
		}

		// Mevcut sohbeti kontrol et.
		Chat existingChat = chatRepository.findSingleChatByUserIds(currentUser, user);

		if (existingChat != null) {
			return chatMapper.chatToChatDTO(existingChat);
		}

		// Yeni birebir sohbet oluştur.
		Chat chat = new Chat();

		chat.setCreatedBy(currentUser);
		chat.setIsGroup(false);
		chat.setChatName(currentUser.getFirstName() + "-" + user.getFirstName());

		chat.getUsers().add(currentUser);
		chat.getUsers().add(user);

		chatRepository.save(chat);

		return chatMapper.chatToChatDTO(chat);
	}

	// ----------- find chat by id---------------

	public Chat findChatById(Long id) {
		Chat chat = chatRepository.findById(id).orElseThrow(
				() -> new ResourceNotFoundException(String.format(ErrorMessage.CHAT_NOT_FOUND_MESSAGE, id)));
		return chat;
	}

	public void validateGroupCallAccess(Long chatId, User user) {

    if (chatId == null || user == null || user.getId() == null) {
        throw new BadRequestException(ErrorMessage.NO_PERMISSION_MESSAGE);
    }

    Chat chat = findChatById(chatId);

    if (!Boolean.TRUE.equals(chat.getIsGroup())) {
        throw new BadRequestException("Bu sohbet bir grup değil.");
    }

    boolean isMember = chat.getUsers().stream()
            .anyMatch(member -> member.getId().equals(user.getId()));

    boolean isAdmin = chat.getAdmins().stream()
            .anyMatch(admin -> admin.getId().equals(user.getId()));

    boolean isCreator = chat.getCreatedBy() != null
            && chat.getCreatedBy().getId().equals(user.getId());

    if (!isMember && !isAdmin && !isCreator) {
        throw new BadRequestException(ErrorMessage.NO_PERMISSION_MESSAGE);
    }
}

	public ChatDTO findById(Long id) {
		Chat chat = findChatById(id);
		ChatDTO chatDTO = chatMapper.chatToChatDTO(chat);
		return chatDTO;
	}

	// ---------------- get all user chats------------
	public List<ChatDTO> findAllUserChats(Long userId) {

		List<Chat> chats = chatRepository.findChatByUserId(userId);
		List<ChatDTO> chatDTOs = chatMapper.chatListToChatDTOList(chats);

		return chatDTOs;
	}

	// ---------------- createGroup chat------------------

	@Transactional
	public ChatDTO createGroup(GroupChatRequest groupChatRequest, User user) {

		if (groupChatRequest == null || user == null) {
			throw new BadRequestException("Group information is required.");
		}

		Chat chat = new Chat();
		chat.setIsGroup(true);
		chat.setCreatedBy(user);

		// Grubu oluşturan kişi otomatik olarak üye ve admin olur.
		chat.getUsers().add(user);
		chat.getAdmins().add(user);

		// Grup adı
		String chatName = groupChatRequest.getChatName();

		// Seçilen arkadaşları ekle
		List<String> groupUsers = new ArrayList<>();

		if (groupChatRequest.getUserIds() != null) {
			for (Long userId : groupChatRequest.getUserIds()) {

				if (userId == null || userId.equals(user.getId())) {
					continue;
				}

				User selectedUser = userService.getUserById(userId);

				// Set olduğu için aynı kullanıcı tekrar eklenmez.
				chat.getUsers().add(selectedUser);
				groupUsers.add(selectedUser.getFirstName());
			}
		}

		// İsim girilmemişse otomatik isim oluştur.
		if (chatName == null || chatName.trim().isEmpty()) {
			if (groupUsers.isEmpty()) {
				chatName = user.getFirstName() + "'in grubu";
			} else {
				chatName = user.getFirstName() + "-(" + String.join("-", groupUsers) + ") groupChat";
			}
		}

		chat.setChatName(chatName.trim());

		// Grup fotoğrafı isteğe bağlı.
		String imageId = groupChatRequest.getChatImage();

		if (imageId != null && !imageId.trim().isEmpty()) {
			Image groupProfileImage = imageService.getImageById(imageId);

			if (groupProfileImage != null) {
				chat.setChatProfileImage(groupProfileImage);
			}
		}

		Chat savedChat = chatRepository.save(chat);

		return chatMapper.chatToChatDTO(savedChat);
	}

	// -----------add user to group-------------------
	public ChatDTO addUserToGroup(Long userId, Long chatId, User user) {
		Chat chat = findChatById(chatId);
		User userAdd = userService.getUserById(userId);
		boolean isAdmin = chat.getAdmins().stream().anyMatch(usr -> usr.getId().equals(user.getId()));
		boolean isUser = chat.getUsers().stream().anyMatch(usr -> usr.getId().equals(userAdd.getId()));

		if (!isAdmin) {
			throw new BadRequestException(String.format(ErrorMessage.NO_PERMISSION_MESSAGE, user.getFirstName()));

		} else if (isUser) {
			throw new BadRequestException(String.format(ErrorMessage.THIS_USER_ALREADY_EXIST, userAdd.getFirstName()));

		}

		chat.getUsers().add(userAdd);

		chatRepository.save(chat);
		ChatDTO chatDTO2 = chatMapper.chatToChatDTO(chat);

		return chatDTO2;

	}

	// -------------- add admin to group ------------------

	public ChatDTO addAdminToGroupChat(Long chatId, Long userId, User user) {
		Chat chat = findChatById(chatId);

		User userAddAdmin = userService.getUserById(userId);

		boolean isAdmin = chat.getAdmins().stream().anyMatch(usr -> usr.getId().equals(user.getId()));
		boolean IsUserAddAdmin = chat.getAdmins().stream().anyMatch(usr -> usr.getId().equals(userAddAdmin.getId()));

		if (!isAdmin) {
			throw new BadRequestException(String.format(ErrorMessage.NO_PERMISSION_MESSAGE, user.getFirstName()));

		} else if (IsUserAddAdmin) {
			throw new BadRequestException(
					String.format(ErrorMessage.THIS_USER_ALREADY_ADMIN, userAddAdmin.getFirstName()));

		} else if (!chat.getAdmins().stream().anyMatch(usr -> usr.getId().equals(userAddAdmin.getId()))) {
			chat.getUsers().add(userAddAdmin);
		}

		// Add the new admin and save the chat
		chat.getAdmins().add(userAddAdmin);
		Chat savedChat = chatRepository.save(chat);
		return chatMapper.chatToChatDTO(savedChat);
	}

	@Transactional
	public ChatDTO removeAdminFromGroup(Long chatId, Long userId, User user) {

	    Chat chat = findChatById(chatId);
	    User adminToRemove = userService.getUserById(userId);

	    boolean isAdmin = chat.getAdmins().stream()
	            .anyMatch(admin -> admin.getId().equals(user.getId()));

	    boolean targetIsAdmin = chat.getAdmins().stream()
	            .anyMatch(admin -> admin.getId().equals(adminToRemove.getId()));

	    if (!isAdmin) {
	        throw new BadRequestException(
	                String.format(ErrorMessage.NO_PERMISSION_MESSAGE, user.getFirstName())
	        );
	    }

	    if (!targetIsAdmin) {
	        throw new BadRequestException(
	                String.format(ErrorMessage.THIS_USER_IS_NOT_ADMIN, adminToRemove.getFirstName())
	        );
	    }

	    if (chat.getAdmins().size() == 1) {
	        throw new BadRequestException("The last admin cannot be removed.");
	    }

	    chat.getAdmins().remove(adminToRemove);

	    Chat savedChat = chatRepository.save(chat);

	    return chatMapper.chatToChatDTO(savedChat);
	}

	// -----------------rename group---------
	@Transactional
	public ChatDTO renameGroup(Long id, String groupName, User user) {

	    Chat chat = findChatById(id);

	    boolean isAdmin = chat.getAdmins().stream()
	            .anyMatch(admin -> admin.getId().equals(user.getId()));

	    if (!isAdmin) {
	        throw new BadRequestException(ErrorMessage.NO_PERMISSION_MESSAGE);
	    }

	    if (groupName == null || groupName.trim().isEmpty()) {
	        throw new BadRequestException("Group name cannot be empty.");
	    }

	    chat.setChatName(groupName.trim());

	    Chat updatedChat = chatRepository.save(chat);

	    return chatMapper.chatToChatDTO(updatedChat);
	}

	// ----------------------remove group chat------------- BURAYA KADAR KONTROL
	// EDILDI
	@Transactional
	public ChatDTO removeUserFromGroup(Long userId, Long chatId, User user) {

	    Chat chat = findChatById(chatId);
	    User userToRemove = userService.getUserById(userId);

	    boolean isAdmin = chat.getAdmins().stream()
	            .anyMatch(admin -> admin.getId().equals(user.getId()));

	    boolean isSelfRemoval = user.getId().equals(userToRemove.getId());

	    if (!isSelfRemoval && !isAdmin) {
	        throw new BadRequestException(
	                String.format(ErrorMessage.NO_PERMISSION_MESSAGE, user.getFirstName())
	        );
	    }

	    if (!isSelfRemoval &&
	            chat.getCreatedBy() != null &&
	            chat.getCreatedBy().getId().equals(userToRemove.getId())) {
	        throw new BadRequestException("Group creator cannot be removed.");
	    }

	    // Son admin gruptan ayrılamaz.
	    if (isSelfRemoval && chat.getAdmins().contains(userToRemove)
	            && chat.getAdmins().size() == 1) {
	        throw new BadRequestException("The last admin cannot leave the group.");
	    }

	    chat.getUsers().remove(userToRemove);
	    chat.getAdmins().remove(userToRemove);

	    Chat updatedChat = chatRepository.save(chat);

	    return chatMapper.chatToChatDTO(updatedChat);
	}

	// ----------- deleteChat-----------------
	@Transactional
	public void deleteChat(Long chatId, Long userId) {

	    Chat chat = findChatById(chatId);
	    User user = userService.getUserById(userId);

	    boolean isMember = chat.getUsers().stream()
	            .anyMatch(member -> member.getId().equals(user.getId()));

	    if (!isMember) {
	        throw new BadRequestException(ErrorMessage.NO_PERMISSION_MESSAGE);
	    }

	    if (Boolean.TRUE.equals(chat.getIsGroup())) {

	        boolean isAdmin = chat.getAdmins().stream()
	                .anyMatch(admin -> admin.getId().equals(user.getId()));

	        boolean isCreator = chat.getCreatedBy() != null &&
	                chat.getCreatedBy().getId().equals(user.getId());

	        if (!isAdmin && !isCreator) {
	            throw new BadRequestException(ErrorMessage.NO_PERMISSION_MESSAGE);
	        }
	    }

	    chatRepository.delete(chat);
	}

	// ----------- get user by chat id-----------------
	public Set<UserDTO> getChatUsersByChatId(Long chatId) {

	    Chat chat = findChatById(chatId);

	    return chat.getUsers()
	            .stream()
	            .map(userMapper::userToUserDto)
	            .collect(Collectors.toSet());
	}

	// ---------- CLASS METHODS BELOWE------------------------

	// ---------------------stringToImage---------------------
	public Set<Image> stringToImageMap(Set<String> imageUrls) {
		Set<Image> images = new HashSet<>();
		for (String imageUrl : imageUrls) {
			Image image = new Image();
			image.setId(imageUrl);

			images.add(image);
		}
		return images;
	}

	// ------------ get image by string id ------------------ extra
	public Image getImage(String id) {
		Image imageFile = imageService.getImageById(id);
		return imageFile;
	}

	public Set<Image> mapStringToImage(Set<String> ids) {
		Set<Image> images = new HashSet<>();
		for (String id : ids) {
			Image image = new Image();
			image.setId(id);
			images.add(image);
		}
		return images;
	}

    // ---------------- ADD GROUP TO COMMUNITY ----------------

    @Transactional
    public ChatDTO addGroupToCommunity(
            Long chatId,
            Long communityId,
            User user
    ) {

        Chat chat = findChatById(chatId);

        if (!Boolean.TRUE.equals(chat.getIsGroup())) {
            throw new BadRequestException(
                    "Only group chats can be added to a community."
            );
        }

        boolean isGroupAdmin = chat.getAdmins().stream()
                .anyMatch(admin -> admin.getId().equals(user.getId()));

        boolean isGroupCreator = chat.getCreatedBy() != null
                && chat.getCreatedBy().getId().equals(user.getId());

        if (!isGroupAdmin && !isGroupCreator) {
            throw new BadRequestException(
                    "Only group admins or the group creator can add this group to a community."
            );
        }

        Community community = communityRepository.findById(communityId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Community not found: " + communityId
                        )
                );

        if (chat.getCommunity() != null) {

            if (chat.getCommunity().getId().equals(communityId)) {
                return chatMapper.chatToChatDTO(chat);
            }

            throw new BadRequestException(
                    "This group already belongs to another community."
            );
        }

        chat.setCommunity(community);

        Chat savedChat = chatRepository.save(chat);

        return chatMapper.chatToChatDTO(savedChat);
    }


    // ---------------- REMOVE GROUP FROM COMMUNITY ----------------

    @Transactional
    public ChatDTO removeGroupFromCommunity(
            Long chatId,
            User user
    ) {

        Chat chat = findChatById(chatId);

        if (!Boolean.TRUE.equals(chat.getIsGroup())) {
            throw new BadRequestException(
                    "This chat is not a group."
            );
        }

        Community community = chat.getCommunity();

        if (community == null) {
            throw new BadRequestException(
                    "This group does not belong to a community."
            );
        }

        boolean isCommunityCreator = community.getCreatedBy() != null
                && community.getCreatedBy().getId().equals(user.getId());

        boolean isGroupAdmin = chat.getAdmins().stream()
                .anyMatch(admin -> admin.getId().equals(user.getId()));

        boolean isGroupCreator = chat.getCreatedBy() != null
                && chat.getCreatedBy().getId().equals(user.getId());

        if (!isCommunityCreator && !isGroupAdmin && !isGroupCreator) {
            throw new BadRequestException(
                    "You do not have permission to remove this group from the community."
            );
        }

        chat.setCommunity(null);

        Chat savedChat = chatRepository.save(chat);

        return chatMapper.chatToChatDTO(savedChat);
    }


    // ---------------- GET COMMUNITY GROUPS ----------------

    public List<ChatDTO> getCommunityGroups(Long communityId) {

        communityRepository.findById(communityId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Community not found: " + communityId
                        )
                );

        List<Chat> groups = chatRepository.findByCommunity_Id(communityId);

        return chatMapper.chatListToChatDTOList(groups);
    }


}