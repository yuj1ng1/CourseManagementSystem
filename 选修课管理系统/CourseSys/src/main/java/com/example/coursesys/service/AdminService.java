package com.example.coursesys.service;

import org.springframework.web.multipart.MultipartFile;
import java.util.Map;

public interface AdminService {
    Map<String, Object> aggregateDashboard();
    void createEntity(String type, Map<String, String> params);
    void modifyEntity(String type, Map<String, String> params);
    void removeEntity(String type, String id);
    int purgeGraduates(int year);
    int importStudents(MultipartFile file) throws Exception;
    int importTeachers(MultipartFile file) throws Exception;

    // 🌟 新增核心闭环控制接口
    void resetAccountPassword(String role, String userId);
}