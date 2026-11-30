package com.sohbet.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.sohbet.DTO.ImageDTO;
import com.sohbet.DTOresponse.Response;
import com.sohbet.DTOresponse.ResponseMessage;
import com.sohbet.domain.Image;
import com.sohbet.domain.ImageData;
import com.sohbet.exception.ResourceNotFoundException;
import com.sohbet.exception.message.ErrorMessage;
import com.sohbet.repository.FileDataRepository;
import com.sohbet.repository.ImageRepository;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class ImageService {

	private ImageRepository imageRepository;

	public ImageService(ImageRepository imageRepository, FileDataRepository fileDataRepository) {
		this.imageRepository = imageRepository;
	}

	private final String folder_path = "C:\\Users\\user\\Pictures\\Saved Pictures";

	public String uploadImage(MultipartFile file) throws IOException {

		if (file == null || file.isEmpty()) {
			throw new IllegalArgumentException("Dosya boş olamaz.");
		}

		String fileName = StringUtils.cleanPath(Objects.requireNonNull(file.getOriginalFilename()));

		String contentType = file.getContentType();

		if (contentType == null) {
			throw new IllegalArgumentException("Dosya türü belirlenemedi.");
		}

		ImageData imageData = new ImageData(file.getBytes());

		Image image = new Image(fileName, contentType, imageData);

		Image savedImage = imageRepository.save(image);

		return savedImage.getId();
	}

//--------------------------------------------------------------------------------------------
//   
//    public byte[] getImage(String id) {
//        Image dbImageData = imageRepository.findImageById(id).orElseThrow(()->new ResourceNotFoundException(String.format(ErrorMessage.RESOURCE_NOT_FOUND_MESSAGE,true)));
//        byte[] images = ImageUtils.decompressImage(dbImageData.getData());
//        return images;
//    }
//--------------------------------------------------------------------------------------------

	@Transactional
	public void removeById(String id) {

		Image image = getImageById(id);

		if (image == null) {
			throw new ResourceNotFoundException("Silinecek fotoğraf bulunamadı.");
		}

		// Dosya sisteminde saklanan görsel varsa fiziksel dosyayı da sil.
		if (image.getFilePath() != null && !image.getFilePath().isBlank()) {
			try {
				Files.deleteIfExists(new File(image.getFilePath()).toPath());
			} catch (IOException e) {
				throw new RuntimeException("Fotoğraf dosyası silinemedi.", e);
			}
		}

		// ImageData ilişkisi CascadeType.ALL olduğu için
		// ilişkili verinin de silinmesi beklenir.
		imageRepository.delete(image);
	}

	// --------------------------------------------------------------------------------------------

	public Image getImageById(String id) {

		return imageRepository.findImageById(id).orElse(null);

	}

//-----------------------------------------------------------------------------------------------

	public String uploadImageToFileSystem(MultipartFile file) throws IOException {
		String filePath = folder_path + file.getOriginalFilename();

		Image image = imageRepository.save(Image.builder().name(file.getOriginalFilename()).type(file.getContentType())
				.filePath(filePath).build());

		file.transferTo(new File(filePath));

		if (image != null) {
			return new Response(ResponseMessage.IMAGE_SAVED_RESPONSE_MESSAGE, true) + filePath;
		}
		return null;
	}

//------------------------------------------------------------------------------------------------
	public byte[] downloadImageFromFileSystem(String id) throws IOException {
		Optional<Image> fileData = imageRepository.findImageById(id);
		String filePath = fileData.get().getFilePath();
		byte[] images = Files.readAllBytes(new File(filePath).toPath());
		return images;
	}
	// *****************************************

	public List<ImageDTO> getAllImages() {

		List<Image> images = imageRepository.findAll();

		return images.stream().map(imFile -> {

			String imageUri = ServletUriComponentsBuilder.fromCurrentContextPath().path("/files/download/")
					.path(imFile.getId()).toUriString();

			return new ImageDTO(imFile.getId(), imFile.getName(), imageUri, imFile.getType(), imFile.getLength());

		}).collect(Collectors.toList());
	}
}
