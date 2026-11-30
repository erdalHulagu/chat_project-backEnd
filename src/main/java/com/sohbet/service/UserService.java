
package com.sohbet.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sohbet.DTO.ImageDTO;
import com.sohbet.DTO.UserDTO;
import com.sohbet.domain.Image;
import com.sohbet.domain.Role;
import com.sohbet.domain.User;
import com.sohbet.enums.RoleType;
import com.sohbet.exception.BadRequestException;
import com.sohbet.exception.ConflictException;
import com.sohbet.exception.ResourceNotFoundException;
import com.sohbet.exception.message.ErrorMessage;
import com.sohbet.mapper.UserMapper;
import com.sohbet.repository.UserRepository;
import com.sohbet.request.RegisterRequest;
import com.sohbet.request.UpdateUserRequest;
import com.sohbet.security.config.SecurityUtils;

@Service
@Transactional(readOnly = true)
public class UserService {

	private final UserRepository userRepository;
	private final ImageService imageService;
	private final UserMapper userMapper;
	private final RoleService roleService;
	private final PasswordEncoder passwordEncoder;

	public UserService(UserRepository userRepository, ImageService imageService, UserMapper userMapper,
			RoleService roleService, PasswordEncoder passwordEncoder) {

		this.userRepository = userRepository;
		this.imageService = imageService;
		this.userMapper = userMapper;
		this.roleService = roleService;
		this.passwordEncoder = passwordEncoder;
	}

	// ---------------- CURRENT USER ----------------

	public User getCurrentUser() {

		String email = SecurityUtils.getCurrentUserLogin()
				.orElseThrow(() -> new ResourceNotFoundException(ErrorMessage.PRINCIPAL_FOUND_MESSAGE));

		return getUserByEmail(email);
	}

	// ---------------- GET USER ----------------

	public UserDTO getUser(Long id) {

		User user = getUserById(id);

		return userMapper.userToUserDto(user);
	}

	public User getUserById(Long id) {

		if (id == null) {
			throw new BadRequestException(ErrorMessage.User_CANNAT_BE_NULL);
		}

		return userRepository.findUserById(id).orElseThrow(
				() -> new ResourceNotFoundException(String.format(ErrorMessage.USER_NOT_FOUND_MESSAGE, id)));
	}

	// ---------------- USER PROFILE ----------------

	public UserDTO findUserProfile() {
		User currentUser = getCurrentUser();

		User userWithFriends = userRepository.findUserWithFriends(currentUser.getId())
				.orElseThrow(() -> new RuntimeException("Kullanıcı bulunamadı"));

		return userMapper.userToUserDto(userWithFriends);
	}

	// ---------------- PAGINATED USERS ----------------

	public Page<UserDTO> getAllByPage(Pageable pageable) {

		Page<User> userPage = userRepository.findAll(pageable);

		if (userPage.isEmpty()) {
			throw new ResourceNotFoundException(ErrorMessage.USER_LIST_IS_EMPTY);
		}

		return userPage.map(userMapper::userToUserDto);
	}

	// ---------------- ALL USERS ----------------

	public Set<UserDTO> getAllUsers() {

		List<User> users = userRepository.findAll();

		if (users.isEmpty()) {
			throw new ResourceNotFoundException(ErrorMessage.USER_LIST_IS_EMPTY);
		}

		Set<User> userSet = users.stream().collect(Collectors.toSet());

		return userMapper.mapUserListToUserDTOList(userSet);
	}

	// ---------------- UPDATE USER ----------------

	@Transactional
	public UserDTO updateUser(UpdateUserRequest request) {

		if (request == null) {
			throw new BadRequestException(ErrorMessage.User_CANNAT_BE_NULL);
		}

		User user = getCurrentUser();

		String newEmail = request.getEmail();

		if (newEmail == null || newEmail.isBlank()) {
			throw new BadRequestException(ErrorMessage.EMAIL_CANNAT_BE_NULL);
		}

		newEmail = newEmail.trim();

		boolean emailChanged = !newEmail.equalsIgnoreCase(user.getEmail());

		if (emailChanged && userRepository.existsByEmail(newEmail)) {
			throw new ConflictException(String.format(ErrorMessage.EMAIL_ALREADY_EXIST_MESSAGE, newEmail));
		}

		user.setFirstName(request.getFirstName());
		user.setLastName(request.getLastName());
		user.setAddress(request.getAddress());
		user.setPhone(request.getPhone());
		user.setPostCode(request.getPostCode());

		if (emailChanged) {
			user.setEmail(newEmail);
		}

		// Profil fotoğrafı gönderilmişse güncelle
		String imageId = request.getImageId();

		if (imageId != null && !imageId.isBlank()) {

			Image image = imageService.getImageById(imageId);

			List<User> imageOwners = userRepository.findUserByImageId(image.getId());

			for (User owner : imageOwners) {
				if (!user.getId().equals(owner.getId())) {
					throw new ConflictException(ErrorMessage.IMAGE_USED_MESSAGE);
				}
			}

			if (user.getMyImages() == null) {
				user.setMyImages(new HashSet<>());
			}

			user.setProfileImage(image);
			user.getMyImages().add(image);
		}

		user.setUpdateAt(LocalDateTime.now());

		User savedUser = userRepository.save(user);

		return userMapper.userToUserDto(savedUser);
	}

	// ---------------- UPDATE PROFILE IMAGE ----------------

	@Transactional
	public Image upDateUserImages(User user, String imageId) {

		User currentUser = getCurrentUser();

		if (user == null || user.getId() == null || !currentUser.getId().equals(user.getId())) {
			throw new BadRequestException("Yalnızca kendi profil fotoğrafınızı değiştirebilirsiniz.");
		}

		if (imageId == null || imageId.isBlank()) {
			throw new BadRequestException("Görsel ID boş olamaz.");
		}

		Image image = imageService.getImageById(imageId);

		List<User> imageOwners = userRepository.findUserByImageId(image.getId());

		for (User owner : imageOwners) {
			if (!currentUser.getId().equals(owner.getId())) {
				throw new ConflictException(ErrorMessage.IMAGE_USED_MESSAGE);
			}
		}

		if (currentUser.getMyImages() == null) {
			currentUser.setMyImages(new HashSet<>());
		}

		currentUser.setProfileImage(image);
		currentUser.getMyImages().add(image);

		userRepository.save(currentUser);

		return image;
	}

	// ---------------- REGISTER USER ----------------

	@Transactional
	public void saveUser(RegisterRequest registerRequest) {

		if (registerRequest == null) {
			throw new BadRequestException("Kayıt bilgileri boş olamaz.");
		}

		String email = registerRequest.getEmail();

		if (email == null || email.isBlank()) {
			throw new BadRequestException("E-posta adresi boş olamaz.");
		}

		email = email.trim();

		if (userRepository.existsByEmail(email)) {
			throw new ConflictException(String.format(ErrorMessage.EMAIL_ALREADY_EXIST_MESSAGE, email));
		}

		if (registerRequest.getPassword() == null || registerRequest.getPassword().isBlank()) {
			throw new BadRequestException("Parola boş olamaz.");
		}

		User user = new User();

		user.setFirstName(registerRequest.getFirstName());
		user.setLastName(registerRequest.getLastName());
		user.setEmail(email);
		user.setPassword(passwordEncoder.encode(registerRequest.getPassword()));
		user.setAddress(registerRequest.getAddress());
		user.setPostCode(registerRequest.getPostCode());
		user.setPhone(registerRequest.getPhone());
		user.setCreateAt(LocalDateTime.now());

		// Kullanıcıdan gelen rol bilgisi dikkate alınmaz.
		Role anonymousRole = roleService.findByType(RoleType.ROLE_ANONYMOUS);

		user.setRoles(new HashSet<>());
		user.getRoles().add(anonymousRole);

		// Profil görseli isteğe bağlıdır.
		String profileImageId = registerRequest.getProfileImage();

		if (profileImageId != null && !profileImageId.isBlank()) {

			Image profileImage = imageService.getImageById(profileImageId);

			user.setProfileImage(profileImage);

			user.setMyImages(new HashSet<>());
			user.getMyImages().add(profileImage);
		} else {
			user.setMyImages(new HashSet<>());
		}

		userRepository.save(user);
	}

	// ---------------- FIND USER BY IMAGE ----------------

	public UserDTO findUserByImageId(String imageId) {

		if (imageId == null || imageId.isBlank()) {
			throw new BadRequestException("Görsel ID boş olamaz.");
		}

		List<User> users = userRepository.findUserByImageId(imageId);

		if (users.isEmpty()) {
			throw new ResourceNotFoundException(ErrorMessage.IMAGE_NOT_FOUND_MESSAGE);
		}

		return userMapper.userToUserDto(users.get(0));
	}

	// ---------------- SEARCH USERS ----------------

	public List<User> searchUserByName(String firstName) {

		if (firstName == null || firstName.isBlank()) {
			throw new BadRequestException("İsim boş olamaz.");
		}

		return userRepository.searchUsersByUserName(firstName.trim());
	}

	// ---------------- DELETE USER ----------------

	@Transactional
	public void deleteUserById(Long id) {

		User currentUser = getCurrentUser();

		if (id == null || !currentUser.getId().equals(id)) {
			throw new BadRequestException("Yalnızca kendi hesabınızı silebilirsiniz.");
		}

		User user = getUserById(id);

		if (Boolean.TRUE.equals(user.getBuiltIn())) {
			throw new BadRequestException("Sistem kullanıcısı silinemez.");
		}

		userRepository.delete(user);
	}

	// ---------------- ADD FRIEND ----------------

	@Transactional
	public void addUserAsFriend(User currentUser, Long friendId) {

		User authenticatedUser = getCurrentUser();

		if (authenticatedUser == null || authenticatedUser.getId() == null) {
			throw new BadRequestException("Oturum açmış kullanıcı bulunamadı.");
		}

		if (currentUser == null || currentUser.getId() == null
				|| !authenticatedUser.getId().equals(currentUser.getId())) {
			throw new BadRequestException("Bu işlem yalnızca oturum açmış kullanıcı için yapılabilir.");
		}

		if (friendId == null || authenticatedUser.getId().equals(friendId)) {
			throw new BadRequestException("Kendinizi arkadaş olarak ekleyemezsiniz.");
		}

		User friend = getUserById(friendId);

		if (authenticatedUser.getFriends() == null) {
			authenticatedUser.setFriends(new ArrayList<>());
		}

		boolean alreadyFriend = authenticatedUser.getFriends().stream()
				.anyMatch(existing -> existing.getId().equals(friend.getId()));

		if (alreadyFriend) {
			throw new ConflictException(ErrorMessage.THIS_USER_ALREADY_EXIST);
		}

		// Oturum açmış kullanıcının arkadaş listesine ekle
		authenticatedUser.getFriends().add(friend);

		// Karşılıklı arkadaşlık isteniyorsa diğer kullanıcıya da ekle
		if (friend.getFriends() == null) {
			friend.setFriends(new ArrayList<>());
		}

		boolean reverseAlreadyExists = friend.getFriends().stream()
				.anyMatch(existing -> existing.getId().equals(authenticatedUser.getId()));

		if (!reverseAlreadyExists) {
			friend.getFriends().add(authenticatedUser);
		}

		// İki kullanıcıyı da kaydet
		userRepository.save(authenticatedUser);
		userRepository.save(friend);
	}

	// ---------------- ADD IMAGE TO USER IMAGES ----------------

	@Transactional
	public void addImageToYourImages(User currentUser, String imageId) {

		User authenticatedUser = getCurrentUser();

		if (currentUser == null || currentUser.getId() == null
				|| !authenticatedUser.getId().equals(currentUser.getId())) {
			throw new BadRequestException("Yalnızca kendi görsel listenizi değiştirebilirsiniz.");
		}

		if (imageId == null || imageId.isBlank()) {
			throw new BadRequestException("Görsel ID boş olamaz.");
		}

		Image image = imageService.getImageById(imageId);

		if (authenticatedUser.getMyImages() == null) {
			authenticatedUser.setMyImages(new HashSet<>());
		}

		authenticatedUser.getMyImages().add(image);

		userRepository.save(authenticatedUser);
	}

	// ---------------- FIND USER BY EMAIL ----------------

	public User getUserByEmail(String email) {

		if (email == null || email.isBlank()) {
			throw new ResourceNotFoundException(ErrorMessage.USER_NOT_FOUND_MESSAGE);
		}

		String normalizedEmail = email.trim();

		return userRepository.findByEmail(normalizedEmail).orElseThrow(() -> new ResourceNotFoundException(
				String.format(ErrorMessage.USER_NOT_FOUND_MESSAGE, normalizedEmail)));
	}

	// ---------------- CONVERT ROLES ----------------

	public Set<Role> convertRoles(Set<String> requestedRoles) {

		Set<Role> roles = new HashSet<>();

		Role anonymousRole = roleService.findByType(RoleType.ROLE_ANONYMOUS);

		roles.add(anonymousRole);

		// İstemciden gelen ADMIN veya MANAGER rolü kabul edilmez.
		return roles;
	}

	// ---------------- DELETE USER IMAGE ----------------

	@Transactional
	public void deleteUserImageById(String imageId) {

		if (imageId == null || imageId.isBlank()) {
			throw new BadRequestException("Görsel ID boş olamaz.");
		}

		User user = getCurrentUser();

		if (user.getMyImages() == null) {
			throw new BadRequestException(ErrorMessage.IMAGE_NOT_FOUND_MESSAGE);
		}

		// Fotoğrafın mevcut kullanıcının galerisine ait olduğunu doğrula.
		Image image = user.getMyImages().stream().filter(item -> item != null && imageId.equalsIgnoreCase(item.getId()))
				.findFirst().orElseThrow(() -> new BadRequestException(ErrorMessage.IMAGE_NOT_FOUND_MESSAGE));

		// Galeriden kaldır.
		user.getMyImages().remove(image);

		// Aynı fotoğraf profil fotoğrafıysa profil bağlantısını da kaldır.
		if (user.getProfileImage() != null && imageId.equalsIgnoreCase(user.getProfileImage().getId())) {
			user.setProfileImage(null);
		}

		userRepository.save(user);

		// Fotoğrafı kullanan başka kullanıcı var mı?
		long usageCount = userRepository.countUsersUsingImage(imageId);

		// Başka kullanıcı kullanmıyorsa görseli tamamen sil.
		if (usageCount == 0) {
			imageService.removeById(imageId);
		}
	}

	@Transactional(readOnly = true)
	public UserDTO getMyFriend(Long friendId) {

		UserDTO friend = getUser(friendId);
		User currentUser = getCurrentUser();

		if (currentUser == null || friend == null || currentUser.getFriends() == null) {
			throw new BadRequestException(ErrorMessage.USER_NOT_FOUND_MESSAGE);
		}

		boolean isFriend = currentUser.getFriends().stream().anyMatch(fr -> Objects.equals(fr.getId(), friend.getId()));

		if (!isFriend) {
			throw new BadRequestException(ErrorMessage.USER_NOT_FRIEND);
		}

		return friend;
	}

	@Transactional(readOnly = true)
	public Set<String> getMyFriendImages(Long friendId) {

		UserDTO friend = getUser(friendId);
		User currentUser = getCurrentUser();

		if (currentUser == null || friend == null) {
			throw new BadRequestException(ErrorMessage.USER_NOT_FOUND_MESSAGE);
		}

		if (currentUser.getFriends() == null) {
			return Collections.emptySet();
		}

		boolean isFriend = currentUser.getFriends().stream()
				.anyMatch(user -> Objects.equals(user.getId(), friend.getId()));

		if (!isFriend) {
			throw new BadRequestException(ErrorMessage.USER_NOT_FRIEND);
		}

		// UserDTO içindeki myImages zaten Set<String>
		// Yani fotoğraf ID'leri doğrudan burada mevcut.
		return friend.getMyImages() != null ? friend.getMyImages() : Collections.emptySet();
	}

}
