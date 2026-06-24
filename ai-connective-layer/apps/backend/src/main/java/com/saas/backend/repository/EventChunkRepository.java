package com.saas.backend.repository;

import com.saas.backend.model.EventChunk;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface EventChunkRepository extends JpaRepository<EventChunk, Long> {
}