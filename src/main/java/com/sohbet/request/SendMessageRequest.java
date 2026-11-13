
package com.sohbet.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class SendMessageRequest {

    @NotNull(message = "Sohbet ID boş olamaz.")
    private Long chatId;

    @NotBlank(message = "Mesaj içeriği boş olamaz.")
    @Size(max = 5000, message = "Mesaj en fazla 5000 karakter olabilir.")
    private String content;
}
