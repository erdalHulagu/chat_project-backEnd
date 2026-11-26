
package com.sohbet.DTO;

import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class StatusDTO {

    private Long id;

    private Long userId;

    private String firstName;

    private String lastName;

    private String profileImage;

    private String imageId;

    private String imageType;

    private String caption;

    private LocalDateTime createdAt;

    private LocalDateTime expiresAt;
}
