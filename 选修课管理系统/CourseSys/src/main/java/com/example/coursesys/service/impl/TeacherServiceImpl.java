package com.example.coursesys.service.impl;

import com.example.coursesys.repository.SystemRepository;
import com.example.coursesys.service.TeacherService;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Map;

@Service
public class TeacherServiceImpl implements TeacherService {
    private final SystemRepository repo;
    public TeacherServiceImpl(SystemRepository repo) { this.repo = repo; }

    @Override
    public List<Map<String, Object>> getTeacherSchedule(String teacherId) { return repo.queryTeacherCourses(teacherId); }

    @Override
    public List<Map<String, Object>> getRoster(int offeringId) { return repo.queryEnrolledStudents(offeringId); }

    @Override
    public void updateGrade(int offeringId, String studentId, double score) {
        int rows = repo.updateStudentScore(offeringId, studentId, score);
        if (rows == 0) throw new RuntimeException("录入失败，未找到该选课流水记录");
    }
}