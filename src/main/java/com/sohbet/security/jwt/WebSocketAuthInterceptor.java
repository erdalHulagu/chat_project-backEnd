
package com.sohbet.security.jwt;

import java.util.List;

import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.stereotype.Component;

@Component
public class WebSocketAuthInterceptor implements ChannelInterceptor {

    private static final String AUTHORIZATION = "Authorization";
    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtUtils jwtUtils;
    private final UserDetailsService userDetailsService;

    public WebSocketAuthInterceptor(
            JwtUtils jwtUtils,
            UserDetailsService userDetailsService) {

        this.jwtUtils = jwtUtils;
        this.userDetailsService = userDetailsService;
    }

    @Override
    public Message<?> preSend(
            Message<?> message,
            MessageChannel channel) {

        StompHeaderAccessor accessor =
                MessageHeaderAccessor.getAccessor(
                        message,
                        StompHeaderAccessor.class
                );

        if (accessor == null) {
            return message;
        }

        if (StompCommand.CONNECT.equals(accessor.getCommand())) {

            List<String> headers =
                    accessor.getNativeHeader(AUTHORIZATION);

            if (headers == null || headers.isEmpty()) {
                throw new BadCredentialsException(
                        "WebSocket Authorization header is missing."
                );
            }

            String header = headers.get(0);

            if (header == null || !header.startsWith(BEARER_PREFIX)) {
                throw new BadCredentialsException(
                        "Invalid WebSocket Authorization header."
                );
            }

            String token = header.substring(BEARER_PREFIX.length()).trim();

            if (token.isEmpty() || !jwtUtils.validateJwtToken(token)) {
                throw new BadCredentialsException(
                        "Invalid WebSocket JWT token."
                );
            }

            try {
                String email = jwtUtils.getEmailFromToken(token);

                UserDetails userDetails =
                        userDetailsService.loadUserByUsername(email);

                UsernamePasswordAuthenticationToken authentication =
                        new UsernamePasswordAuthenticationToken(
                                userDetails,
                                null,
                                userDetails.getAuthorities()
                        );

                accessor.setUser(authentication);

            } catch (RuntimeException exception) {
                throw new BadCredentialsException(
                        "WebSocket authentication failed.",
                        exception
                );
            }
        }

        return message;
    }
}
