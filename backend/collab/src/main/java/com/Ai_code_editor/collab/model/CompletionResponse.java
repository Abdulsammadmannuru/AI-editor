package com.Ai_code_editor.collab.model;


import lombok.Data;
import java.util.List;

@Data
public class CompletionResponse {
    private List<String> completions;

	public List<String> getCompletions() {
		return completions;
	}

	public void setCompletions(List<String> completions) {
		this.completions = completions;
	}
    
}
	