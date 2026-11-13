
package com.sohbet.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sohbet.DTO.MessageDTO;
import com.sohbet.DTOresponse.ChatResponse;
import com.sohbet.DTOresponse.ResponseMessage;
import com.sohbet.domain.Message;
import com.sohbet.mapper.MessageMapper;
import com.sohbet.request.SendMessageRequest;
import com.sohbet.service.MessageService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/messages")
public class MessageController {

    private final MessageService messageService;
    private final MessageMapper messageMapper;

    public MessageController(
            MessageService messageService,
            MessageMapper messageMapper) {

        this.messageService = messageService;
        this.messageMapper = messageMapper;
    }

    // Mesaj gönder
    @PostMapping("/create")
    public ResponseEntity<MessageDTO> sendMessage(
            @Valid @RequestBody SendMessageRequest request) {

        Message message = messageService.sendMessage(request);

        MessageDTO messageDTO =
                messageMapper.messageToMessageDTO(message);

        return ResponseEntity.ok(messageDTO);
    }

    // Sohbet mesajlarını getir
    @GetMapping("/chat/{chatId}")
    public ResponseEntity<List<MessageDTO>> getChatMessages(
            @PathVariable Long chatId) {

        List<MessageDTO> messageDTOs =
                messageService.getChatMessages(chatId);

        return ResponseEntity.ok(messageDTOs);
    }

    // Mesaj sil
    @DeleteMapping("/{id}")
    public ResponseEntity<ChatResponse> deleteMessage(
            @PathVariable Long id) {

        messageService.deleteMessage(id);

        ChatResponse response = new ChatResponse(
                ResponseMessage.MESSAGE_DELETED_MESSAGE,
                true
        );

        return ResponseEntity.ok(response);
    }

    // ID ile mesaj getir
    @GetMapping("/{id}")
    public ResponseEntity<MessageDTO> getMessage(
            @PathVariable Long id) {

        MessageDTO messageDTO =
                messageService.findMessageById(id);

        return ResponseEntity.ok(messageDTO);
    }
}
