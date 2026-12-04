package com.school.schoolMngCore.repository;

import com.school.schoolMngCore.entity.Notice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface NoticeRepository extends JpaRepository<Notice, Long> {

    @Query("SELECT n FROM Notice n WHERE n.school.schoolId = :schoolId " +
            "AND (n.validTill IS NULL OR n.validTill >= :today) " +
            "ORDER BY n.createdAt DESC, n.id DESC")
    List<Notice> findActiveNoticesBySchoolId(
            @Param("schoolId") Long schoolId,
            @Param("today") LocalDate today
    );

    List<Notice> findBySchool_SchoolIdOrderByCreatedAtDescIdDesc(Long schoolId);

    Optional<Notice> findByIdAndSchool_SchoolId(Long id, Long schoolId);
}
