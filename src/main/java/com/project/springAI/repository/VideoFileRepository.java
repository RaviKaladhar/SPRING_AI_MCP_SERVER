package com.project.springAI.repository;

import com.project.springAI.entity.VideoFile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface VideoFileRepository extends JpaRepository<VideoFile, String> {
    Optional<VideoFile> findByFileName(String fileName);
    long countByStatus(VideoFile.VideoStatus status);
}
