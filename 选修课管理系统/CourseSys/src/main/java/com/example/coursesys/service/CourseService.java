package com.example.coursesys.service;

import java.util.List;
import java.util.Map;

public interface CourseService {
    List<Map<String, Object>> getActiveSelectionPool();
    List<Map<String, Object>> getStudentRecords(String studentId);
    void executeEnroll(String studentId, int offeringId);
    void executeDrop(String studentId, int offeringId);
}