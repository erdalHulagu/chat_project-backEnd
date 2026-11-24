package com.sohbet.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.sohbet.DTO.CommunityDTO;
import com.sohbet.service.CommunityService;

@RestController
@RequestMapping("/communities")
@CrossOrigin
public class CommunityController {

    private final CommunityService communityService;

    public CommunityController(CommunityService communityService) {
        this.communityService = communityService;
    }

    // Community oluşturma
    @PostMapping
    public ResponseEntity<CommunityDTO> createCommunity(
            @RequestBody CommunityDTO communityDTO
    ) {
        CommunityDTO createdCommunity =
                communityService.createCommunity(communityDTO);

        return new ResponseEntity<>(
                createdCommunity,
                HttpStatus.CREATED
        );
    }

    // Tüm Community kayıtlarını getirme
    @GetMapping
    public ResponseEntity<List<CommunityDTO>> getAllCommunities() {

        return ResponseEntity.ok(
                communityService.getAllCommunities()
        );
    }

    // ID ile Community getirme
    @GetMapping("/{id}")
    public ResponseEntity<CommunityDTO> getCommunityById(
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(
                communityService.getCommunityById(id)
        );
    }

    // Community güncelleme
    @PutMapping("/{id}")
    public ResponseEntity<CommunityDTO> updateCommunity(
            @PathVariable Long id,
            @RequestBody CommunityDTO communityDTO
    ) {
        return ResponseEntity.ok(
                communityService.updateCommunity(id, communityDTO)
        );
    }

    // Community silme
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteCommunity(
            @PathVariable Long id
    ) {
        communityService.deleteCommunity(id);

        return ResponseEntity.noContent().build();
    }
}
