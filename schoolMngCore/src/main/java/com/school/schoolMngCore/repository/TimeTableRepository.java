package com.school.schoolMngCore.repository;

import com.school.schoolMngCore.entity.TimeTable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.DayOfWeek;
import java.util.List;

public interface TimeTableRepository extends JpaRepository<TimeTable, Long> {

    List<TimeTable> findBySchoolClassIdAndDayOfWeek(
            Long classId, DayOfWeek dayOfWeek
    );
}
