
package com.sohbet.controller;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.sohbet.domain.User;
import com.sohbet.service.LiveKitService;
import com.sohbet.service.UserService;
import com.sohbet.service.ChatService;
import com.sohbet.service.MessageService;

@RestController
@RequestMapping("/livekit")
public class LiveKitController {

    private final LiveKitService liveKitService;
    private final UserService userService;
    private final ChatService chatService;
    private final MessageService messageService;

    public LiveKitController(
        LiveKitService liveKitService,
        UserService userService,
        ChatService chatService,
        MessageService messageService) {

    this.liveKitService = liveKitService;
    this.userService = userService;
    this.chatService = chatService;
    this.messageService = messageService;
}

    @PostMapping("/token")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Map<String, String>> createToken(
            @RequestParam String roomName) {

        if (roomName == null || roomName.isBlank()) {
            throw new IllegalArgumentException("Room name boş olamaz.");
        }

        User currentUser = userService.getCurrentUser();

        String identity = String.valueOf(currentUser.getId());

        String token = liveKitService.createToken(roomName, identity);

        return ResponseEntity.ok(Map.of(
                "token", token,
                "url", liveKitService.getLiveKitUrl(),
                "roomName", roomName
        ));
    }
@PostMapping("/group-token")
@PreAuthorize("isAuthenticated()")
public ResponseEntity<Map<String, String>> createGroupToken(
        @RequestParam Long chatId) {

    User currentUser = userService.getCurrentUser();

    chatService.validateGroupCallAccess(chatId, currentUser);

    String roomName = "chat-" + chatId;
    String identity = String.valueOf(currentUser.getId());

    String token = liveKitService.createToken(roomName, identity);

    return ResponseEntity.ok(Map.of(
            "token", token,
            "url", liveKitService.getLiveKitUrl(),
            "roomName", roomName
    ));
}

@PostMapping("/invite")
@PreAuthorize("isAuthenticated()")
public ResponseEntity<Map<String, String>> inviteGroupCall(
        @RequestParam Long chatId,
        @RequestParam String callType) {

    messageService.sendGroupCallInvitation(chatId, callType);

    return ResponseEntity.ok(Map.of(
            "message", "Grup araması daveti gönderildi."
    ));
}
    
}
