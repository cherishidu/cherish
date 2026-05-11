package com.childcare.voice.dto;

public class SparkKnowledgeAskResponseDTO {
    private String answer;

    public SparkKnowledgeAskResponseDTO() {
    }

    public SparkKnowledgeAskResponseDTO(String answer) {
        this.answer = answer;
    }

    public String getAnswer() {
        return answer;
    }

    public void setAnswer(String answer) {
        this.answer = answer;
    }
}
