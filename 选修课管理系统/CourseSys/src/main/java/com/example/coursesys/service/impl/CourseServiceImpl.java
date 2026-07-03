package com.example.coursesys.service.impl;

import com.example.coursesys.repository.SystemRepository;
import com.example.coursesys.service.CourseService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Map;

@Service
public class CourseServiceImpl implements CourseService {
    private final SystemRepository repo;
    public CourseServiceImpl(SystemRepository repo) { this.repo = repo; }

    @Override
    public List<Map<String, Object>> getActiveSelectionPool() { return repo.queryActiveCourses(); }

    @Override
    public List<Map<String, Object>> getStudentRecords(String studentId) { return repo.queryStudentEnrollments(studentId); }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void executeEnroll(String studentId, int offeringId) {
        Map<String, Object> target = repo.findOfferingWithTime(offeringId);
        if (target == null) throw new RuntimeException("排课计划无效");

        String newTime = (String) target.get("ScheduleInfo");
        List<String> userTimes = repo.getStudentSchedules(studentId);
        if (userTimes.contains(newTime)) throw new RuntimeException("上课时间段 [" + newTime + "] 发生冲突，无法选课");

        if (repo.updateSelectedCount(offeringId, 1) == 0) throw new RuntimeException("名额爆满或操作受阻");
        repo.insertEnrollment(studentId, offeringId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void executeDrop(String studentId, int offeringId) {
        if (repo.deleteEnrollment(studentId, offeringId) == 0) throw new RuntimeException("选课流水记录不存在");
        repo.updateSelectedCount(offeringId, -1);
    }
}