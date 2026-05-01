package com.taskflow.repository;

import com.taskflow.model.Comment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CommentRepository extends JpaRepository<Comment, Long> {
    Page<Comment> findByTaskIdOrderByCreatedAtAsc(Long taskId, Pageable pageable);
    long countByTaskId(Long taskId);
}
