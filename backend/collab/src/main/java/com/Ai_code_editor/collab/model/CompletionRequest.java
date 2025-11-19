package com.Ai_code_editor.collab.model;


import lombok.Data;

@Data
public class CompletionRequest {
    private String codeContext;
    private int cursorPosition;
	public String getCodeContext() {
		return codeContext;
	}
	public void setCodeContext(String codeContext) {
		this.codeContext = codeContext;
	}
	public int getCursorPosition() {
		return cursorPosition;
	}
	public void setCursorPosition(int cursorPosition) {
		this.cursorPosition = cursorPosition;
	}
    
}