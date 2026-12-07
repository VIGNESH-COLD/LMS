package com.lms.repository;

import com.lms.model.Event;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.List;

public interface EventRepository extends JpaRepository<Event, Long> {
    @EntityGraph(attributePaths = "createdBy")
    List<Event> findAllByOrderByEventDateAsc();

    @EntityGraph(attributePaths = "createdBy")
    List<Event> findByEventDateAfterOrderByEventDateAsc(LocalDateTime date);

    @EntityGraph(attributePaths = "createdBy")
    List<Event> findTop5ByEventDateAfterOrderByEventDateAsc(LocalDateTime date);

    List<Event> findByType(String type);
}
