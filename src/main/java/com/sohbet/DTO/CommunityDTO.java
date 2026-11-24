package com.sohbet.DTO;

import java.time.LocalDateTime;

public class CommunityDTO {

    private Long id;
    private String communityName;
    private String description;
    private String image;
    private Long createdById;
    private String createdByUsername;
    private LocalDateTime createdAt;

    public CommunityDTO() {
    }

    public CommunityDTO(
            Long id,
            String communityName,
            String description,
            String image,
            Long createdById,
            String createdByUsername,
            LocalDateTime createdAt
    ) {
        this.id = id;
        this.communityName = communityName;
        this.description = description;
        this.image = image;
        this.createdById = createdById;
        this.createdByUsername = createdByUsername;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCommunityName() {
        return communityName;
    }

    public void setCommunityName(String communityName) {
        this.communityName = communityName;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getImage() {
        return image;
    }

    public void setImage(String image) {
        this.image = image;
    }

    public Long getCreatedById() {
        return createdById;
    }

    public void setCreatedById(Long createdById) {
        this.createdById = createdById;
    }

    public String getCreatedByUsername() {
        return createdByUsername;
    }

    public void setCreatedByUsername(String createdByUsername) {
        this.createdByUsername = createdByUsername;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
