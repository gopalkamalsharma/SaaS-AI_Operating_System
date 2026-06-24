package com.saas.backend.repository;

import com.saas.backend.model.EventChunk;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface CustomEventChunkRepository extends JpaRepository<EventChunk, Long> {

    @Query(value = "SELECT id, webhook_event_id, chunk_text FROM event_chunks ORDER BY embedding <=> CAST(:queryEmbedding AS vector) LIMIT :limit", nativeQuery = true)
    List<Object[]> findNearestNeighbors(@Param("queryEmbedding") String queryEmbeddingString, @Param("limit") int limit);

    // 🔥 FIX: Added repo_name to the native select array statement!
    @Query(value = "SELECT id, chunk_text, created_at, repo_name FROM event_chunks ORDER BY created_at DESC LIMIT 10", nativeQuery = true)
    List<Object[]> findDashboardSlice();

    @Query("SELECT COUNT(DISTINCT e.repoName) FROM EventChunk e")
    long countDistinctRepoName();

    @Query("SELECT e.repoName, COUNT(e.id) FROM EventChunk e GROUP BY e.repoName")
    List<Object[]> countChunksGroupedByRepo();
}