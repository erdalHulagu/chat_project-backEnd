
package com.sohbet.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.sohbet.DTO.StatusDTO;
import com.sohbet.service.StatusService;

@RestController
@RequestMapping("/statuses")
public class StatusController {

    private final StatusService statusService;

    public StatusController(StatusService statusService) {
        this.statusService = statusService;
    }

    // Yeni status paylaş
    @PostMapping
    public ResponseEntity<StatusDTO> createStatus(
            @RequestParam(required = false) String imageId,
            @RequestParam(required = false) String caption) {

        StatusDTO status = statusService.createStatus(imageId, caption);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(status);
    }

    // Status yeniden paylaş
    @PostMapping("/{id}/reshare")
    public ResponseEntity<StatusDTO> reshareStatus(
            @PathVariable Long id) {

        StatusDTO status = statusService.reshareStatus(id);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(status);
    }

    // Kendi statuslarım
    @GetMapping("/my")
    public ResponseEntity<List<StatusDTO>> getMyStatuses() {

        return ResponseEntity.ok(
                statusService.getMyStatuses()
        );
    }

    // Arkadaşlarımın ve kendi aktif statuslarım
    @GetMapping("/friends")
    public ResponseEntity<List<StatusDTO>> getFriendsStatuses() {

        return ResponseEntity.ok(
                statusService.getFriendsStatuses()
        );
    }

    // Status sil
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteStatus(
            @PathVariable Long id) {

        statusService.deleteStatus(id);

        return ResponseEntity.noContent().build();
    }
}
