package com.taskflow.repository;

import com.taskflow.model.Task;
import com.taskflow.model.Task.TaskStatus;
import com.taskflow.model.Task.Priority;
import com.taskflow.model.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface TaskRepository extends JpaRepository<Task, Long>, JpaSpecificationExecutor<Task> {

    /** Tasks assigned to a specific user */
    Page<Task> findByAssignee(User assignee, Pageable pageable);

    /** Tasks assigned to user filtered by status */
    Page<Task> findByAssigneeAndStatus(User assignee, TaskStatus status, Pageable pageable);

    /** All tasks belonging to a team */
    Page<Task> findByTeamId(Long teamId, Pageable pageable);

    /** Tasks in a team filtered by status */
    Page<Task> findByTeamIdAndStatus(Long teamId, TaskStatus status, Pageable pageable);

    /** Full-text search across title and description */
    @Query("""
        SELECT t FROM Task t
        WHERE (LOWER(t.title) LIKE LOWER(CONCAT('%', :query, '%'))
            OR LOWER(t.description) LIKE LOWER(CONCAT('%', :query, '%')))
          AND (:teamId IS NULL OR t.team.id = :teamId)
          AND (:status IS NULL OR t.status = :status)
        """)
    Page<Task> search(
        @Param("query") String query,
        @Param("teamId") Long teamId,
        @Param("status") TaskStatus status,
        Pageable pageable
    );

    /** Tasks created by a specific user */
    Page<Task> findByCreator(User creator, Pageable pageable);

    /** Overdue tasks (due date passed and not completed) */
    @Query("""
        SELECT t FROM Task t
        WHERE t.dueDate < :today
          AND t.status NOT IN ('COMPLETED', 'CANCELLED')
          AND (:assigneeId IS NULL OR t.assignee.id = :assigneeId)
        """)
    List<Task> findOverdueTasks(
        @Param("today") LocalDate today,
        @Param("assigneeId") Long assigneeId
    );

    /** Count tasks by status for a given team (dashboard stats) */
    @Query("SELECT t.status, COUNT(t) FROM Task t WHERE t.team.id = :teamId GROUP BY t.status")
    List<Object[]> countByStatusForTeam(@Param("teamId") Long teamId);
}
