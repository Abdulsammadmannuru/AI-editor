package com.Ai_code_editor.collab.service;

public class YjsUpdate {
	private String roomId;
    private byte[] update;  // Yjs update as byte array
    private String userId;
	public String getRoomId() {
		return roomId;
	}
	public void setRoomId(String roomId) {
		this.roomId = roomId;
	}
	public byte[] getUpdate() {
		return update;
	}
	public void setUpdate(byte[] update) {
		this.update = update;
	}
	public String getUserId() {
		return userId;
	}
	public void setUserId(String userId) {
		this.userId = userId;
	}
}
