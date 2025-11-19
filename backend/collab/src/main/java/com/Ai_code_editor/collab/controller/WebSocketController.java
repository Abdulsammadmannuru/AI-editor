package com.Ai_code_editor.collab.controller;


import com.Ai_code_editor.collab.model.*;
import com.Ai_code_editor.collab.service.YjsUpdate;

import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.stereotype.Controller;

@Controller
public class WebSocketController {

    @MessageMapping("/room/{roomId}/update")
    @SendTo("/topic/room/{roomId}")
    public YjsUpdate handleYjsUpdate(
            @DestinationVariable String roomId,
            YjsUpdate update) {
        // Broadcast the Yjs update to all clients in the room
        return update;
    }

    @MessageMapping("/room/{roomId}/awareness")
    @SendTo("/topic/room/{roomId}/awareness")
    public String handleAwareness(
            @DestinationVariable String roomId,
            String awareness) {
        // Broadcast awareness updates (cursors, selections)
        return awareness;
    }
}