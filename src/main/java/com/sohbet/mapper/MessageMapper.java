
package com.sohbet.mapper;

import java.util.List;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.sohbet.DTO.MessageDTO;
import com.sohbet.domain.Message;

@Mapper(componentModel = "spring")
public interface MessageMapper {

    @Mapping(target = "userId", source = "user.id")
    @Mapping(target = "chatId", source = "chat.id")
    MessageDTO messageToMessageDTO(Message message);

    List<MessageDTO> messageToMessageDTOList(List<Message> messages);
}
