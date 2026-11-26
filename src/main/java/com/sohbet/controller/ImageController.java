package com.sohbet.controller;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import com.sohbet.DTO.ImageDTO;
import com.sohbet.DTOresponse.ImageSavedResponse;
import com.sohbet.DTOresponse.Response;
import com.sohbet.DTOresponse.ResponseMessage;
import com.sohbet.domain.Image;
import com.sohbet.service.ImageService;

import jakarta.transaction.Transactional;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/images")
public class ImageController {

	private final ImageService imageService;

	public ImageController(ImageService imageService) {
		this.imageService = imageService;
	}

	// *********** Upload ********************

	@Transactional
	@PostMapping("/upload")
	public ResponseEntity<ImageSavedResponse> uploadImage(
	        @RequestParam("imageFile") MultipartFile file) throws IOException {

	    if (file == null || file.isEmpty()) {
	        return ResponseEntity.badRequest().build();
	    }

	    // Maximum 50 MB
	    long maxSize = 50L * 1024 * 1024;

	    if (file.getSize() > maxSize) {
	        return ResponseEntity.badRequest().build();
	    }

	    String contentType = file.getContentType();

	    if (contentType == null ||
	            !(contentType.startsWith("image/") ||
	              contentType.equals("video/mp4") ||
	              contentType.equals("video/webm"))) {
	        return ResponseEntity.badRequest().build();
	    }

	    String imageId = imageService.uploadImage(file);

	    ImageSavedResponse response = new ImageSavedResponse(
	            imageId,
	            ResponseMessage.IMAGE_SAVED_RESPONSE_MESSAGE,
	            true
	    );

	    return ResponseEntity.ok(response);
	}
	// ********************* Download***************
	@Transactional
	@GetMapping("/download/{id}")

	public ResponseEntity<byte[]> downloadFile(@PathVariable String id) {

		Image imageFile = imageService.getImageById(id);

		return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION, "attachment;filename=" + imageFile.getName())
				.body(imageFile.getImageData().getData());
	}

	// ***********************Image Display*************************

	@Transactional
	@GetMapping("/display/{id}")
	public ResponseEntity<byte[]> getImage(@PathVariable String id) {

	    Image image = imageService.getImageById(id);

	    if (image == null || image.getImageData() == null) {
	        return ResponseEntity.notFound().build();
	    }

	    MediaType mediaType;

	    try {
	        mediaType = MediaType.parseMediaType(image.getType());
	    } catch (Exception e) {
	        mediaType = MediaType.APPLICATION_OCTET_STREAM;
	    }

	    return ResponseEntity.ok()
	            .contentType(mediaType)
	            .body(image.getImageData().getData());
	}
	

	// *************************GetAllimages*******************
	@GetMapping("/all")
//	@PreAuthorize("hasRole('ADMIN')")
	public ResponseEntity<List<ImageDTO>> getAllImages() {

		List<ImageDTO> allImageDTO = imageService.getAllImages();

		return ResponseEntity.ok(allImageDTO);

	}

	// *****************Delete Images ******************
	@Transactional
	@DeleteMapping("/delete/{id}")
//			@PreAuthorize("hasRole('ADMIN')")
	public ResponseEntity<Response> deleteImageFile(@PathVariable String id) {
		imageService.removeById(id);

		Response response = new Response(ResponseMessage.IMAGE_DELETE_RESPONSE_MESSAGE, true);
		return ResponseEntity.ok(response);
	}

	@Transactional
	@PostMapping("/file")
	public ResponseEntity<String> uploadImageToFIleSystem(@RequestParam("image") MultipartFile file)
			throws IOException {
		String uploadImage = imageService.uploadImageToFileSystem(file);
		new Response(ResponseMessage.IMAGE_SAVED_RESPONSE_MESSAGE, true);
		return ResponseEntity.ok().body(uploadImage);
	}



}