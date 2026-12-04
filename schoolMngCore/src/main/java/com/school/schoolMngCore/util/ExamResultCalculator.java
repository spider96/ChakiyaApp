package com.school.schoolMngCore.util;

import com.school.schoolMngCore.entity.ExamSubject;
import com.school.schoolMngCore.entity.StudentExamMark;
import com.school.schoolMngCore.enums.ExamAttendanceStatus;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Component
public class ExamResultCalculator {

    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final BigDecimal PCT_90 = new BigDecimal("90");
    private static final BigDecimal PCT_80 = new BigDecimal("80");
    private static final BigDecimal PCT_70 = new BigDecimal("70");
    private static final BigDecimal PCT_60 = new BigDecimal("60");
    private static final BigDecimal PCT_50 = new BigDecimal("50");
    private static final BigDecimal PCT_45 = new BigDecimal("45");
    private static final BigDecimal PCT_33 = new BigDecimal("33");

    public boolean isSubjectPassed(ExamSubject subject, StudentExamMark mark) {
        if (mark == null) {
            return false;
        }
        if (mark.getAttendanceStatus() == ExamAttendanceStatus.EXEMPT) {
            return true;
        }
        if (mark.getAttendanceStatus() == ExamAttendanceStatus.ABSENT) {
            return false;
        }
        BigDecimal total = mark.getTotalMarks() != null ? mark.getTotalMarks() : BigDecimal.ZERO;
        if (total.compareTo(subject.getPassingMarks()) < 0) {
            return false;
        }
        if (subject.getTheoryPassingMarks() != null) {
            BigDecimal theory = mark.getTheoryMarks() != null ? mark.getTheoryMarks() : BigDecimal.ZERO;
            if (theory.compareTo(subject.getTheoryPassingMarks()) < 0) {
                return false;
            }
        }
        if (subject.getPracticalPassingMarks() != null) {
            BigDecimal practical = mark.getPracticalMarks() != null ? mark.getPracticalMarks() : BigDecimal.ZERO;
            if (practical.compareTo(subject.getPracticalPassingMarks()) < 0) {
                return false;
            }
        }
        return true;
    }

    public BigDecimal calculatePercentage(BigDecimal obtained, BigDecimal max) {
        if (max == null || max.compareTo(BigDecimal.ZERO) <= 0 || obtained == null) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return obtained.multiply(HUNDRED).divide(max, 2, RoundingMode.HALF_UP);
    }

    public String computeSubjectGrade(ExamSubject subject, StudentExamMark mark, boolean passed) {
        if (mark == null) {
            return "F";
        }
        if (mark.getAttendanceStatus() == ExamAttendanceStatus.EXEMPT) {
            return "EX";
        }
        if (mark.getAttendanceStatus() == ExamAttendanceStatus.ABSENT) {
            return "AB";
        }
        if (!passed) {
            return "F";
        }
        BigDecimal pct = calculatePercentage(mark.getTotalMarks(), subject.getMaxMarks());
        return gradeFromPercentage(pct, true);
    }

    public String gradeFromPercentage(BigDecimal percentage, boolean passed) {
        if (!passed || percentage == null) {
            return "F";
        }
        if (percentage.compareTo(PCT_90) >= 0) return "A+";
        if (percentage.compareTo(PCT_80) >= 0) return "A";
        if (percentage.compareTo(PCT_70) >= 0) return "B+";
        if (percentage.compareTo(PCT_60) >= 0) return "B";
        if (percentage.compareTo(PCT_50) >= 0) return "C";
        if (percentage.compareTo(PCT_33) >= 0) return "D";
        return "F";
    }

    public String computeDivision(BigDecimal percentage, boolean passed) {
        if (!passed || percentage == null) {
            return "Fail";
        }
        if (percentage.compareTo(PCT_60) >= 0) return "1st Division";
        if (percentage.compareTo(PCT_45) >= 0) return "2nd Division";
        if (percentage.compareTo(PCT_33) >= 0) return "3rd Division";
        return "Pass";
    }
}
