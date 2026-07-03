package com.example.coursesys.service;

import java.util.List;
import java.util.Map;

public interface TeacherService {
    List<Map<String, Object>> getTeacherSchedule(String teacherId);
    List<Map<String, Object>> getRoster(int offeringId);
    void updateGrade(int offeringId, String studentId, double score);
}