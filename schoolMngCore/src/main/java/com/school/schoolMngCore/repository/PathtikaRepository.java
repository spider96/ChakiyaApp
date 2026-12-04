package com.school.schoolMngCore.repository;


import org.springframework.data.jpa.repository.JpaRepository;
import com.school.schoolMngCore.entity.Pathtika;
import java.time.LocalDate;
import java.util.List;

public interface PathtikaRepository extends JpaRepository<Pathtika, Long> {

    List<Pathtika> findByTeacherIdAndTaughtDateBetween(
            Long teacherId, LocalDate start, LocalDate end
    );
}
