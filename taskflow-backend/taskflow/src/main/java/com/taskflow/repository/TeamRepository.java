package com.taskflow.repository;

import com.taskflow.model.Team;
import com.taskflow.model.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface TeamRepository extends JpaRepository<Team, Long> {
    Optional<Team> findBySlug(String slug);
    boolean existsBySlug(String slug);

    @Query("SELECT t FROM Team t JOIN t.members m WHERE m = :user AND t.active = true")
    Page<Team> findByMember(User user, Pageable pageable);

    @Query("SELECT t FROM Team t WHERE t.owner = :owner AND t.active = true")
    Page<Team> findByOwner(User owner, Pageable pageable);

    @Query("SELECT COUNT(m) > 0 FROM Team t JOIN t.members m WHERE t.id = :teamId AND m.id = :userId")
    boolean isMember(Long teamId, Long userId);
}
