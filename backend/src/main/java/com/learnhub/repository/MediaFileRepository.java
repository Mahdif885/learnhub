package com.learnhub.repository;

import com.learnhub.domain.MediaFile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface MediaFileRepository extends JpaRepository<MediaFile, Long> {

    Optional<MediaFile> findByObjectKey(String objectKey);
}
