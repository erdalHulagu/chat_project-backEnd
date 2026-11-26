
package com.sohbet.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sohbet.DTO.StatusDTO;
import com.sohbet.domain.Image;
import com.sohbet.domain.Status;
import com.sohbet.domain.User;
import com.sohbet.exception.ResourceNotFoundException;
import com.sohbet.repository.StatusRepository;

@Service
@Transactional
public class StatusService {

	private final StatusRepository statusRepository;
	private final UserService userService;
	private final ImageService imageService;

	public StatusService(StatusRepository statusRepository, UserService userService, ImageService imageService) {

		this.statusRepository = statusRepository;
		this.userService = userService;
		this.imageService = imageService;
	}

	// Status oluşturma
	public StatusDTO createStatus(String imageId, String caption) {

		User currentUser = userService.getCurrentUser();

		Image image = null;

		if (imageId != null && !imageId.isBlank()) {
			image = imageService.getImageById(imageId);

			if (image == null) {
				throw new ResourceNotFoundException("Status görseli bulunamadı: " + imageId);
			}
		}

		if (image == null && (caption == null || caption.isBlank())) {
			throw new IllegalArgumentException("Status için görsel veya açıklama gereklidir.");
		}

		LocalDateTime now = LocalDateTime.now();

		Status status = Status.builder().user(currentUser).image(image).caption(caption).createdAt(now)
				.expiresAt(now.plusHours(24)).build();

		Status savedStatus = statusRepository.save(status);

		return convertToDTO(savedStatus);
	}

	// Giriş yapan kullanıcının aktif statusları
	@Transactional(readOnly = true)
	public List<StatusDTO> getMyStatuses() {

		User currentUser = userService.getCurrentUser();

		return statusRepository
				.findByUser_IdAndExpiresAtAfterOrderByCreatedAtDesc(currentUser.getId(), LocalDateTime.now()).stream()
				.map(this::convertToDTO).toList();
	}

	// Kullanıcının ve arkadaşlarının aktif statusları
	@Transactional(readOnly = true)
	public List<StatusDTO> getFriendsStatuses() {

		User currentUser = userService.getCurrentUser();

		return statusRepository.findActiveStatusesOfUserAndFriends(currentUser.getId(), LocalDateTime.now()).stream()
				.map(this::convertToDTO).toList();
	}

	// Status yeniden paylaşma
	public StatusDTO reshareStatus(Long statusId) {

		User currentUser = userService.getCurrentUser();

		LocalDateTime now = LocalDateTime.now();

		Status sharedStatus = statusRepository.findActiveStatusById(statusId, now)
				.orElseThrow(() -> new ResourceNotFoundException("Paylaşılacak aktif status bulunamadı: " + statusId));

		// Kendi statusunu yeniden paylaşmasını engelle
		if (sharedStatus.getUser().getId().equals(currentUser.getId())) {
			throw new IllegalArgumentException("Kendi statusunuzu yeniden paylaşamazsınız.");
		}

		// Yalnızca arkadaşlarının statuslarını paylaşabilsin
		boolean isFriend = currentUser.getFriends().stream()
				.anyMatch(friend -> friend.getId().equals(sharedStatus.getUser().getId()));

		if (!isFriend) {
			throw new IllegalArgumentException("Sadece arkadaşlarınızın statuslarını paylaşabilirsiniz.");
		}

		// Daha önce yeniden paylaşılmışsa orijinal statusu bul
		Status originalStatus = sharedStatus.getOriginalStatus() != null ? sharedStatus.getOriginalStatus()
				: sharedStatus;

		// Orijinal statusun sahibi kullanıcıysa paylaşımı engelle
		if (originalStatus.getUser().getId().equals(currentUser.getId())) {
			throw new IllegalArgumentException("Kendi içeriğinizi yeniden paylaşamazsınız.");
		}

		// Aynı orijinal statusu ikinci kez paylaşmasını engelle
		boolean alreadyShared = statusRepository
				.findByUser_IdAndExpiresAtAfterOrderByCreatedAtDesc(currentUser.getId(), now).stream()
				.anyMatch(status -> status.getOriginalStatus() != null
						&& status.getOriginalStatus().getId().equals(originalStatus.getId()));

		if (alreadyShared) {
			throw new IllegalArgumentException("Bu statusu zaten yeniden paylaştınız.");
		}

		Status newStatus = Status.builder().user(currentUser).image(originalStatus.getImage())
				.caption(originalStatus.getCaption()).originalStatus(originalStatus).createdAt(now)
				.expiresAt(now.plusHours(24)).build();

		Status savedStatus = statusRepository.save(newStatus);

		return convertToDTO(savedStatus);
	}

	// Status silme
	public void deleteStatus(Long statusId) {

		User currentUser = userService.getCurrentUser();

		Status status = statusRepository.findById(statusId)
				.orElseThrow(() -> new ResourceNotFoundException("Status bulunamadı: " + statusId));

		if (!status.getUser().getId().equals(currentUser.getId())) {
			throw new IllegalArgumentException("Sadece kendi statusunuzu silebilirsiniz.");
		}

		statusRepository.delete(status);
	}

	// Entity -> DTO

	private StatusDTO convertToDTO(Status status) {

		User user = status.getUser();

		String profileImageId = null;

		if (user.getProfileImage() != null) {
			profileImageId = user.getProfileImage().getId();
		}

		String statusImageId = null;
		String imageType = null;

		if (status.getImage() != null) {
			statusImageId = status.getImage().getId();
			imageType = status.getImage().getType();
		}

		Long originalStatusId = null;
		Long originalUserId = null;
		String originalFirstName = null;
		String originalLastName = null;
		String originalProfileImage = null;

		if (status.getOriginalStatus() != null) {

			Status original = status.getOriginalStatus();
			User originalUser = original.getUser();

			originalStatusId = original.getId();
			originalUserId = originalUser.getId();
			originalFirstName = originalUser.getFirstName();
			originalLastName = originalUser.getLastName();

			if (originalUser.getProfileImage() != null) {
				originalProfileImage = originalUser.getProfileImage().getId();
			}
		}

		return new StatusDTO(status.getId(), user.getId(), user.getFirstName(), user.getLastName(), profileImageId,
				statusImageId, imageType, status.getCaption(), status.getCreatedAt(), status.getExpiresAt(),
				originalStatusId, originalUserId, originalFirstName, originalLastName, originalProfileImage);
	}

}
