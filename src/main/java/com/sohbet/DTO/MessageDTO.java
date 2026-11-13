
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
public class MessageDTO {

    private Long id;

    private String content;

    private LocalDateTime createAt;

    private Long userId;

    private Long chatId;
}
