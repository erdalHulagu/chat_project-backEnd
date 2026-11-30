
package com.sohbet.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import io.livekit.server.AccessToken;
import io.livekit.server.RoomJoin;
import io.livekit.server.RoomName;

//bu kod ne yapiyor Görüşme odasının adını alıyor Görüşme odasının adını alıyor Katılımcının kimliğini belirliyor 
//Katılımcıya odaya katılma izni veriyor LiveKit erişim tokeni üretiyor.

@Service
public class LiveKitService {

    @Value("${livekit.api-key}")
    private String apiKey;

    @Value("${livekit.api-secret}")
    private String apiSecret;

    @Value("${livekit.url}")
    private String liveKitUrl;

    public String createToken(String roomName, String participantIdentity) {

        AccessToken token = new AccessToken(apiKey, apiSecret);

        token.setName(participantIdentity);
        token.setIdentity(participantIdentity);

        token.addGrants(
            new RoomJoin(true),
            new RoomName(roomName)
        );

        return token.toJwt();
    }

    public String getLiveKitUrl() {
        return liveKitUrl;
    }
}
