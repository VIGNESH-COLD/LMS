package com.lms.repository;

import com.lms.model.Announcement;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AnnouncementRepository extends JpaRepository<Announcement, Long> {
    @EntityGraph(attributePaths = "createdBy")
    List<Announcement> findAllByOrderByCreatedAtDesc();

    @EntityGraph(attributePaths = "createdBy")
    List<Announcement> findByTargetRoleOrTargetRoleOrderByCreatedAtDesc(String role1, String role2);
}
