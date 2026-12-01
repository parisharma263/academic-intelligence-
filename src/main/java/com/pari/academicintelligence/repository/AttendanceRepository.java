package com.pari.academicintelligence.repository;

import com.pari.academicintelligence.entity.Attendance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AttendanceRepository extends JpaRepository<Attendance, Long> {
    List<Attendance> findByStudentId(Long studentId);
    List<Attendance> findByStudentIdOrderByIdAsc(Long studentId);
    List<Attendance> findByStudentIdAndSemester(Long studentId, Integer semester);
}
