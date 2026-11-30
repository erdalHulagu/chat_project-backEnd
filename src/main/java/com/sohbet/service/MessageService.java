
package com.sohbet.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sohbet.DTO.MessageDTO;
import com.sohbet.domain.Chat;
import com.sohbet.domain.Message;
import com.sohbet.domain.User;
import com.sohbet.exception.BadRequestException;
import com.sohbet.exception.ResourceNotFoundException;
import com.sohbet.exception.message.ErrorMessage;
import com.sohbet.mapper.MessageMapper;
import com.sohbet.repository.MessageRepository;
import com.sohbet.request.SendMessageRequest;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

@Service
@Transactional
public class MessageService {

	private static final int MAX_MESSAGE_LENGTH = 5000;
	private static final int MESSAGE_PAGE_SIZE = 20;

	private final MessageRepository messageRepository;
	private final UserService userService;
	private final ChatService chatService;
	private final MessageMapper messageMapper;
	private final SimpMessagingTemplate messagingTemplate;

	public MessageService(MessageRepository messageRepository, UserService userService, ChatService chatService,
			MessageMapper messageMapper, SimpMessagingTemplate messagingTemplate) {
		super();
		this.messageRepository = messageRepository;
		this.userService = userService;
		this.chatService = chatService;
		this.messageMapper = messageMapper;
		this.messagingTemplate = messagingTemplate;
	}

	// Mesaj gönder

	public Message sendMessage(SendMessageRequest request) {

		validateMessageRequest(request);

		User authenticatedUser = userService.getCurrentUser();

		Chat chat = chatService.findChatById(request.getChatId());

		checkChatMembership(chat, authenticatedUser);

		String content = request.getContent().trim();

		Message message = new Message();

		message.setUser(authenticatedUser);
		message.setChat(chat);
		message.setContent(content);
		message.setCreateAt(LocalDateTime.now());

		Message savedMessage = messageRepository.save(message);

		MessageDTO messageDTO = messageMapper.messageToMessageDTO(savedMessage);

		// Mesaj yalnızca veritabanı işlemi başarıyla tamamlandıktan
		// sonra diğer sohbet üyelerine iletilir.
		TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {

			@Override
			public void afterCommit() {

				if (chat.getUsers() == null) {
					return;
				}

				chat.getUsers().stream().filter(Objects::nonNull)
						.filter(member -> !Objects.equals(member.getId(), authenticatedUser.getId()))
						.map(User::getEmail).filter(Objects::nonNull)
						.forEach(email -> messagingTemplate.convertAndSendToUser(email, "/queue/messages", messageDTO));
			}
		});

		return savedMessage;
	}

	// Grup araması daveti gönder
public void sendGroupCallInvitation(Long chatId, String callType) {

    if (chatId == null || callType == null
            || (!callType.equalsIgnoreCase("audio")
            && !callType.equalsIgnoreCase("video"))) {
        throw new IllegalArgumentException("Geçersiz grup araması bilgisi.");
    }

    User authenticatedUser = userService.getCurrentUser();

    chatService.validateGroupCallAccess(chatId, authenticatedUser);

    Chat chat = chatService.findChatById(chatId);

    Set<User> recipients = new HashSet<>();

    if (chat.getUsers() != null) {
        recipients.addAll(chat.getUsers());
    }

    if (chat.getAdmins() != null) {
        recipients.addAll(chat.getAdmins());
    }

    if (chat.getCreatedBy() != null) {
        recipients.add(chat.getCreatedBy());
    }

    Map<String, Object> invitation = Map.of(
            "type", "CALL_INVITATION",
            "chatId", chatId,
            "roomName", "chat-" + chatId,
            "callType", callType.toLowerCase(),
            "callerId", authenticatedUser.getId()
    );

    List<String> recipientEmails = recipients.stream()
            .filter(Objects::nonNull)
            .filter(member -> !Objects.equals(
                    member.getId(), authenticatedUser.getId()))
            .map(User::getEmail)
            .filter(Objects::nonNull)
            .distinct()
            .toList();

    TransactionSynchronizationManager.registerSynchronization(
            new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    recipientEmails.forEach(email ->
                            messagingTemplate.convertAndSendToUser(
                                    email,
                                    "/queue/messages",
                                    invitation
                            )
                    );
                }
            }
    );
}

	// Sohbet mesajlarını getir
	@Transactional(readOnly = true)
	public List<MessageDTO> getChatMessages(Long chatId) {

		if (chatId == null) {
			throw new IllegalArgumentException("Sohbet ID boş olamaz.");
		}

		User authenticatedUser = userService.getCurrentUser();

		Chat chat = chatService.findChatById(chatId);

		checkChatMembership(chat, authenticatedUser);

		Pageable pageable = PageRequest.of(0, MESSAGE_PAGE_SIZE, Sort.by(Sort.Direction.DESC, "createAt"));

		Page<Message> messages = messageRepository.findByChatId(chat.getId(), pageable);

		return messageMapper.messageToMessageDTOList(messages.getContent());
	}

	// ID ile mesaj getir
	@Transactional(readOnly = true)
	public MessageDTO findMessageById(Long id) {

		User authenticatedUser = userService.getCurrentUser();

		Message message = getMessageById(id);

		checkChatMembership(message.getChat(), authenticatedUser);

		return messageMapper.messageToMessageDTO(message);
	}

	// Mesaj sil
	public void deleteMessage(Long id) {

		User authenticatedUser = userService.getCurrentUser();

		Message message = getMessageById(id);

		if (message.getUser() == null || !Objects.equals(message.getUser().getId(), authenticatedUser.getId())) {

			throw new AccessDeniedException("Yalnızca kendi mesajınızı silebilirsiniz.");
		}

		messageRepository.delete(message);
	}

	// ID ile mesaj bul
	@Transactional(readOnly = true)
	public Message getMessageById(Long id) {

		if (id == null) {
			throw new IllegalArgumentException("Mesaj ID boş olamaz.");
		}

		return messageRepository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException(String.format(ErrorMessage.MESSAGE_NOT_FOUND, id)));
	}

	// Mesaj doğrulama
	private void validateMessageRequest(SendMessageRequest request) {

		if (request == null || request.getChatId() == null) {
			throw new IllegalArgumentException("Geçerli bir sohbet seçilmelidir.");
		}

		if (request.getContent() == null || request.getContent().isBlank()) {

			throw new IllegalArgumentException("Mesaj içeriği boş olamaz.");
		}

		if (request.getContent().trim().length() > MAX_MESSAGE_LENGTH) {
			throw new IllegalArgumentException("Mesaj en fazla 5000 karakter olabilir.");
		}
	}

	// Sohbet üyeliği kontrolü
	private void checkChatMembership(Chat chat, User user) {

		if (chat == null || user == null || user.getId() == null) {
			throw new BadRequestException(ErrorMessage.NO_PERMISSION_MESSAGE);
		}

		boolean isMember = chat.getUsers() != null
				&& chat.getUsers().stream().anyMatch(member -> Objects.equals(member.getId(), user.getId()));

		boolean isAdmin = chat.getAdmins() != null
				&& chat.getAdmins().stream().anyMatch(admin -> Objects.equals(admin.getId(), user.getId()));

		boolean isCreator = chat.getCreatedBy() != null && Objects.equals(chat.getCreatedBy().getId(), user.getId());

		if (!isMember && !isAdmin && !isCreator) {
			throw new BadRequestException(ErrorMessage.NO_PERMISSION_MESSAGE);
		}
	}
}
