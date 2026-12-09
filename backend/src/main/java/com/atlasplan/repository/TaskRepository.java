package com.atlasplan.repository;

import com.atlasplan.model.TaskItem;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface TaskRepository extends JpaRepository<TaskItem, Long> {
    List<TaskItem> findByProjectId(Long projectId);
}
