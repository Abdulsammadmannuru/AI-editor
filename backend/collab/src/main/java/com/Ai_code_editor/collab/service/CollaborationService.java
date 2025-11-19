package com.Ai_code_editor.collab.service;

import org.springframework.stereotype.Service;



import java.util.Map;

import java.util.concurrent.ConcurrentHashMap;

 

@Service

public class CollaborationService {

  private final Map<String, String> roomText = new ConcurrentHashMap<>();

 

  public String getText(String roomId) {

    return roomText.getOrDefault(roomId, "");

  }

 

  public void setText(String roomId, String text) {

    roomText.put(roomId, text);

  }

}