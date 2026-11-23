
package com.sohbet.controller;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.domain.Sort.Direction;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.sohbet.DTO.UserDTO;
import com.sohbet.DTOresponse.Response;
import com.sohbet.DTOresponse.ResponseMessage;
import com.sohbet.domain.Image;
import com.sohbet.domain.User;
import com.sohbet.mapper.UserMapper;
import com.sohbet.request.UpdateUserRequest;
import com.sohbet.service.ImageService;
import com.sohbet.service.UserService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/users")
public class UserController {

	private final UserService userService;
	private final UserMapper userMapper;
	private final ImageService imageService;

	public UserController(UserService userService, UserMapper userMapper, ImageService imageService) {
		this.userService = userService;
		this.userMapper = userMapper;
		this.imageService = imageService;
	}

	// Kullanıcı bilgisi
	@Transactional(readOnly = true)
	@GetMapping("/{userId}")
	@PreAuthorize("isAuthenticated()")
	public ResponseEntity<UserDTO> getUser(@PathVariable Long userId) {
		User user = userService.getUserById(userId);
		return ResponseEntity.ok(userMapper.userToUserDto(user));
	}

	// Oturum açmış kullanıcının profili
	@Transactional(readOnly = true)
	@GetMapping("/profile")
	@PreAuthorize("isAuthenticated()")
	public ResponseEntity<UserDTO> findUserProfile() {
		return ResponseEntity.ok(userService.findUserProfile());
	}
	// Sayfalı kullanıcı listesi
	@Transactional(readOnly = true)
	@GetMapping
	@PreAuthorize("isAuthenticated()")
	public ResponseEntity<Page<UserDTO>> getAllUser(
	        @RequestParam(defaultValue = "0") int page,
	        @RequestParam(defaultValue = "20") int size,
	        @RequestParam(defaultValue = "ASC") Direction direction) {

	    if (page < 0 || size < 1 || size > 100) {
	        throw new IllegalArgumentException(
	                "Page 0 veya daha büyük, size ise 1-100 arasında olmalıdır."
	        );
	    }

	    // Kullanıcıları ID alanına göre sıralar.
	    Pageable pageable = PageRequest.of(
	            page,
	            size,
	            Sort.by(direction, "id")
	    );

	    return ResponseEntity.ok(userService.getAllByPage(pageable));
	}

	// Yönetici kullanıcı listesi
	@Transactional(readOnly = true)
	@GetMapping("/admin")
	@PreAuthorize("hasRole('ADMIN')")
	public ResponseEntity<Set<UserDTO>> getAllUsers() {
		return ResponseEntity.ok(userService.getAllUsers());
	}

	// Kullanıcı bilgilerini güncelle
	@PutMapping("/update")
	@PreAuthorize("isAuthenticated()")
	public ResponseEntity<UserDTO> updateUser(@Valid @RequestBody UpdateUserRequest updateUserRequest) {

		return ResponseEntity.ok(userService.updateUser(updateUserRequest));
	}

	// Kullanıcı sil
	@DeleteMapping("/{id}")
	@PreAuthorize("isAuthenticated()")
	public ResponseEntity<Response> deleteUser(@PathVariable Long id) {

		userService.deleteUserById(id);

		Response response = new Response();
		response.setMessage(ResponseMessage.USER_DELETED);
		response.setSuccess(true);

		return ResponseEntity.ok(response);
	}

	@PutMapping("/userImages/{imageId}")
	@PreAuthorize("isAuthenticated()")
	public ResponseEntity<Image> updateUserImage(@PathVariable String imageId) {

		User currentUser = userService.getCurrentUser();

		Image updatedImage = userService.upDateUserImages(currentUser, imageId);

		return ResponseEntity.ok(updatedImage);
	}

	// Kullanıcının görselini sil
	@DeleteMapping("/deleteImage/{imageId}")
	@PreAuthorize("isAuthenticated()")
	public ResponseEntity<Response> deleteUsersImage(@PathVariable String imageId) {

		userService.deleteUserImageById(imageId);

		Response response = new Response();
		response.setSuccess(true);
		response.setMessage(ResponseMessage.IMAGE_DELETED);

		return ResponseEntity.ok(response);
	}

	// İsme göre kullanıcı ara
	@Transactional(readOnly = true)
	@GetMapping("/search")
	@PreAuthorize("isAuthenticated()")
	public ResponseEntity<Set<UserDTO>> searchUser(@RequestParam("firstName") String firstName) {

		List<User> users = userService.searchUserByName(firstName);

		UserDTO currentUser = userService.findUserProfile();

		Set<User> userSet = users.stream().filter(user -> !user.getId().equals(currentUser.getId()))
				.collect(Collectors.toSet());

		Set<UserDTO> userDTOs = userMapper.mapUserListToUserDTOList(userSet);

		return ResponseEntity.ok(userDTOs);
	}

	// Görsel ID'sinden kullanıcı bul
	@Transactional(readOnly = true)
	@GetMapping("/userImage/{imageId}")
	@PreAuthorize("isAuthenticated()")
	public ResponseEntity<UserDTO> getUserByImageId(@PathVariable String imageId) {

		return ResponseEntity.ok(userService.findUserByImageId(imageId));
	}

	// Arkadaş ekle
	@PatchMapping("/addFriend/{friendId}")
	@PreAuthorize("isAuthenticated()")
	public ResponseEntity<Response> addUserAsFriend(@PathVariable Long friendId) {

		User currentUser = userService.getCurrentUser();
		userService.addUserAsFriend(currentUser, friendId);

		Response response = new Response();
		response.setMessage(ResponseMessage.FRIEND_ADDED);
		response.setSuccess(true);

		return ResponseEntity.ok(response);
	}

	// Görseli kişisel görsellere ekle
	@PatchMapping("/addImage/{imageId}")
	@PreAuthorize("isAuthenticated()")
	public ResponseEntity<Response> addImageToYourImages(@PathVariable String imageId) {

		User currentUser = userService.getCurrentUser();
		userService.addImageToYourImages(currentUser, imageId);

		Response response = new Response();
		response.setMessage(ResponseMessage.IMAGE_SAVED_RESPONSE_MESSAGE);
		response.setSuccess(true);

		return ResponseEntity.ok(response);
	}
	@Transactional(readOnly = true)
	@GetMapping("/myFriend/{friendId}")
	@PreAuthorize("isAuthenticated()")
	public UserDTO getMyFriend(@PathVariable Long friendId) {
	    return userService.getMyFriend(friendId);
	}
	
	@GetMapping("/myFriendImages/{friendId}")
	@PreAuthorize("isAuthenticated()")
	public Set<String> getMyFriendImages(@PathVariable Long friendId) {
	    return userService.getMyFriendImages(friendId);
	}

	// Oturum açmış kullanıcının görselleri
	@Transactional(readOnly = true)
	@GetMapping("/myImages")
	@PreAuthorize("isAuthenticated()")
	public Set<Image> getUsersImages() {

		User currentUser = userService.getCurrentUser();

		User user = userService.getUserById(currentUser.getId());

		if (user.getMyImages() == null || user.getMyImages().isEmpty()) {
			return new HashSet<>();
		}

		return user.getMyImages().stream().map(image -> imageService.getImageById(image.getId()))
				.collect(Collectors.toSet());
	}
}
