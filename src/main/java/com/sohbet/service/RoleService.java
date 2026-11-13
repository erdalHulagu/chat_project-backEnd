
package com.sohbet.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sohbet.domain.Role;
import com.sohbet.enums.RoleType;
import com.sohbet.exception.ResourceNotFoundException;
import com.sohbet.exception.message.ErrorMessage;
import com.sohbet.repository.RoleRepository;

@Service
public class RoleService {

    private final RoleRepository roleRepository;

    public RoleService(RoleRepository roleRepository) {
        this.roleRepository = roleRepository;
    }

    @Transactional(readOnly = true)
    public Role findByType(RoleType roleType) {

        if (roleType == null) {
            throw new IllegalArgumentException(
                    "Role type cannot be null."
            );
        }

        return roleRepository.findByType(roleType)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                String.format(
                                        ErrorMessage.ROLE_NOT_FOUND_MESSAGE,
                                        roleType.name()
                                )
                        )
                );
    }
}
