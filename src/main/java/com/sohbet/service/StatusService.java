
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

    public StatusService(
            StatusRepository statusRepository,
            UserService userService,
            ImageService imageService) {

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
                throw new ResourceNotFoundException(
                        "Status görseli bulunamadı: " + imageId
                );
            }
        }

        if (image == null && (caption == null || caption.isBlank())) {
            throw new IllegalArgumentException(
                    "Status için görsel veya açıklama gereklidir."
            );
        }

        LocalDateTime now = LocalDateTime.now();

        Status status = Status.builder()
                .user(currentUser)
                .image(image)
                .caption(caption)
                .createdAt(now)
                .expiresAt(now.plusHours(24))
                .build();

        Status savedStatus = statusRepository.save(status);

        return convertToDTO(savedStatus);
    }

    // Giriş yapan kullanıcının aktif statusları
    @Transactional(readOnly = true)
    public List<StatusDTO> getMyStatuses() {

        User currentUser = userService.getCurrentUser();

        return statusRepository
                .findByUser_IdAndExpiresAtAfterOrderByCreatedAtDesc(
                        currentUser.getId(),
                        LocalDateTime.now()
                )
                .stream()
                .map(this::convertToDTO)
                .toList();
    }

    // Kullanıcının ve arkadaşlarının aktif statusları
    @Transactional(readOnly = true)
    public List<StatusDTO> getFriendsStatuses() {

        User currentUser = userService.getCurrentUser();

        return statusRepository
                .findActiveStatusesOfUserAndFriends(
                        currentUser.getId(),
                        LocalDateTime.now()
                )
                .stream()
                .map(this::convertToDTO)
                .toList();
    }

    // Status silme
    public void deleteStatus(Long statusId) {

        User currentUser = userService.getCurrentUser();

        Status status = statusRepository.findById(statusId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Status bulunamadı: " + statusId
                ));

        if (!status.getUser().getId().equals(currentUser.getId())) {
            throw new IllegalArgumentException(
                    "Sadece kendi statusunuzu silebilirsiniz."
            );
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

        return new StatusDTO(
                status.getId(),
                user.getId(),
                user.getFirstName(),
                user.getLastName(),
                profileImageId,
                statusImageId,
                imageType,
                status.getCaption(),
                status.getCreatedAt(),
                status.getExpiresAt()
        );
    }
}
