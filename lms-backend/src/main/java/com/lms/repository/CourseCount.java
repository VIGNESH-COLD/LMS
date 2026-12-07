package com.lms.repository;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public interface CourseCount {
    Long getCourseId();
    long getCount();

    static Map<Long, Integer> toIntMap(List<CourseCount> rows) {
        return rows.stream().collect(Collectors.toMap(
                CourseCount::getCourseId,
                row -> Math.toIntExact(row.getCount()),
                Integer::sum
        ));
    }

    static Map<Long, Long> toLongMap(List<CourseCount> rows) {
        return rows.stream().collect(Collectors.toMap(
                CourseCount::getCourseId,
                CourseCount::getCount,
                Long::sum
        ));
    }
}
