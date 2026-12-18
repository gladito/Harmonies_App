package com.example.demo.Dtos.Posts;

import com.example.demo.Models.Comment;

import java.time.LocalDateTime;
import java.util.List;

public class PostDetailDto {

    private Long id;
    private Long authorId;
    private String title;
    private String description;
    private String audioUrl;
    private Integer durationInSeconds;
    private String authorUsername;
    private String authorAvatarUrl;
    private Long bandId;
    private String bandName;
    private String bandAvatarUrl;
    private List<String> tags = List.of();
    private LocalDateTime createdAt;
    private List<Comment> comments;

    public Long getBandId() {
        return bandId;
    }

    public void setBandId(Long bandId) {
        this.bandId = bandId;
    }

    public String getBandName() {
        return bandName;
    }

    public void setBandName(String bandName) {
        this.bandName = bandName;
    }

    public String getBandAvatarUrl() {
        return bandAvatarUrl;
    }

    public void setBandAvatarUrl(String bandAvatarUrl) {
        this.bandAvatarUrl = bandAvatarUrl;
    }

    public List<String> getTags() {
        return tags;
    }

    public void setTags(List<String> tags) {
        this.tags = tags;
    }

    public String getAuthorAvatarUrl() {
        return authorAvatarUrl;
    }

    public void setAuthorAvatarUrl(String authorAvatarUrl) {
        this.authorAvatarUrl = authorAvatarUrl;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getAuthorId() {
        return authorId;
    }

    public void setAuthorId(Long authorId) {
        this.authorId = authorId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getAudioUrl() {
        return audioUrl;
    }

    public void setAudioUrl(String audioUrl) {
        this.audioUrl = audioUrl;
    }

    public boolean isHasMedia() {
        return com.example.demo.Models.MediaEmbedHelper.resolve(audioUrl).hasMedia();
    }

    public String getMediaKind() {
        return com.example.demo.Models.MediaEmbedHelper.resolve(audioUrl).kind();
    }

    public String getEmbedUrl() {
        return com.example.demo.Models.MediaEmbedHelper.resolve(audioUrl).embedUrl();
    }

    public Integer getDurationInSeconds() {
        return durationInSeconds;
    }

    public void setDurationInSeconds(Integer durationInSeconds) {
        this.durationInSeconds = durationInSeconds;
    }

    public String getAuthorUsername() {
        return authorUsername;
    }

    public void setAuthorUsername(String authorUsername) {
        this.authorUsername = authorUsername;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public List<Comment> getComments() {
        return comments;
    }

    public void setComments(List<Comment> comments) {
        this.comments = comments;
    }
}

