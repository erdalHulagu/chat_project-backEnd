package com.sohbet.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sohbet.DTO.CommunityDTO;
import com.sohbet.domain.Community;
import com.sohbet.domain.User;
import com.sohbet.repository.CommunityRepository;
import com.sohbet.repository.UserRepository;

@Service
@Transactional
public class CommunityService {

    private final CommunityRepository communityRepository;
    private final UserRepository userRepository;

    public CommunityService(
            CommunityRepository communityRepository,
            UserRepository userRepository
    ) {
        this.communityRepository = communityRepository;
        this.userRepository = userRepository;
    }

    // Community oluşturma
    public CommunityDTO createCommunity(CommunityDTO dto) {

        Community community = new Community();

        community.setCommunityName(dto.getCommunityName());
        community.setDescription(dto.getDescription());
        community.setImage(dto.getImage());

        if (dto.getCreatedById() != null) {
            User user = userRepository.findById(dto.getCreatedById())
                    .orElseThrow(() ->
                            new RuntimeException("User not found"));

            community.setCreatedBy(user);
        }

        Community savedCommunity = communityRepository.save(community);

        return convertToDTO(savedCommunity);
    }

    // Tüm Community kayıtlarını getirme
    @Transactional(readOnly = true)
    public List<CommunityDTO> getAllCommunities() {

        return communityRepository.findAll()
                .stream()
                .map(this::convertToDTO)
                .toList();
    }

    // ID ile Community getirme
    @Transactional(readOnly = true)
    public CommunityDTO getCommunityById(Long id) {

        Community community = communityRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Community not found"));

        return convertToDTO(community);
    }

    // Community güncelleme
    public CommunityDTO updateCommunity(Long id, CommunityDTO dto) {

        Community community = communityRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Community not found"));

        community.setCommunityName(dto.getCommunityName());
        community.setDescription(dto.getDescription());

        if (dto.getImage() != null) {
            community.setImage(dto.getImage());
        }

        Community updatedCommunity = communityRepository.save(community);

        return convertToDTO(updatedCommunity);
    }

    // Community silme
    public void deleteCommunity(Long id) {

        Community community = communityRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Community not found"));

        communityRepository.delete(community);
    }

    // Entity -> DTO dönüşümü
    private CommunityDTO convertToDTO(Community community) {

        Long createdById = null;
        String createdByUsername = null;

        if (community.getCreatedBy() != null) {
            createdById = community.getCreatedBy().getId();
            createdByUsername = community.getCreatedBy().getFirstName();
        }

        return new CommunityDTO(
                community.getId(),
                community.getCommunityName(),
                community.getDescription(),
                community.getImage(),
                createdById,
                createdByUsername,
                community.getCreatedAt()
        );
    }
}
