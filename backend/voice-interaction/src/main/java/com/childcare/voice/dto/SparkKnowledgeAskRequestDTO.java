package com.childcare.voice.dto;

import java.util.List;

public class SparkKnowledgeAskRequestDTO {
    private String question;
    private List<String> fileIds;

    public String getQuestion() {
        return question;
    }

    public void setQuestion(String question) {
        this.question = question;
    }

    public List<String> getFileIds() {
        return fileIds;
    }

    public void setFileIds(List<String> fileIds) {
        this.fileIds = fileIds;
    }
}
