package com.codegym.catalog;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "lesson")
public class Lesson extends CatalogEntity {

    private Long topicId;

    /** Testo della lezione in Markdown. */
    private String content = "";

    public Long getTopicId() { return topicId; }
    public void setTopicId(Long topicId) { this.topicId = topicId; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
}
