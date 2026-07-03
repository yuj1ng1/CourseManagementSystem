package com.example.coursesys.service.impl;

import com.example.coursesys.repository.SystemRepository;
import com.example.coursesys.service.AdminService;
import org.apache.poi.ss.usermodel.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class AdminServiceImpl implements AdminService {

    // 🌟 全局在内存中维护选课通道开关状态，默认开启
    public static boolean isEnrollmentOpen = true;

    private final SystemRepository repo;
    private final BCryptPasswordEncoder ec = new BCryptPasswordEncoder();

    public AdminServiceImpl(SystemRepository repo) { this.repo = repo; }

    @Override
    public Map<String, Object> aggregateDashboard() {
        Map<String, Object> box = new HashMap<>();
        box.put("students", repo.executeAdminQuery("SELECT s.StudentId AS id, s.RealName AS name, d.DeptID AS deptId, d.DeptName AS deptName, s.Major AS major FROM Student s LEFT JOIN Department d ON s.DeptID = d.DeptID"));
        box.put("teachers", repo.executeAdminQuery("SELECT t.TeacherId AS id, t.RealName AS name, d.DeptID AS deptId, d.DeptName AS deptName, t.Title AS title FROM Teacher t LEFT JOIN Department d ON t.DeptID = d.DeptID"));
        box.put("courses", repo.executeAdminQuery("SELECT CourseID AS id, CourseName AS name, Credits AS credits, TotalHours AS hours, Description AS [desc] FROM Course"));
        box.put("departments", repo.executeAdminQuery("SELECT DeptID AS deptId, DeptName AS deptName FROM Department"));

        String oSql = "SELECT o.OfferingID AS id, c.CourseName, t.RealName, o.Classroom, o.ScheduleInfo, o.Capacity, d.DeptID AS deptId, " +
                "(SELECT COUNT(*) FROM Enrollment WHERE OfferingID = o.OfferingID) AS selected " +
                "FROM CourseOffering o JOIN Course c ON o.CourseID = c.CourseID " +
                "JOIN Teacher t ON o.TeacherID = t.TeacherId LEFT JOIN Department d ON t.DeptID = d.DeptID";
        box.put("offerings", repo.executeAdminQuery(oSql));
        return box;
    }

    @Override
    public void createEntity(String type, Map<String, String> params) {
        String defPwd = ec.encode("123456");
        if("student".equals(type)) {
            repo.executeAdminUpdate("INSERT INTO Student (StudentId, RealName, Gender, DeptID, Major, EnrollYear, PasswordHash) VALUES (?,?,?,?,?,?,?)",
                    params.get("studentId"), params.get("realName"), params.get("gender"), params.get("deptId"), params.get("major"), Integer.parseInt(params.get("enrollYear")), defPwd);
        } else if("teacher".equals(type)) {
            repo.executeAdminUpdate("INSERT INTO Teacher (TeacherId, RealName, DeptID, Title, Phone, PasswordHash) VALUES (?,?,?,?,?,?)",
                    params.get("teacherId"), params.get("realName"), params.get("deptId"), params.get("title"), params.get("phone"), defPwd);
        } else if("course".equals(type)) {
            repo.executeAdminUpdate("INSERT INTO Course (CourseID, CourseName, Credits, TotalHours, Description) VALUES (?,?,?,?,?)",
                    params.get("courseId"), params.get("courseName"), Double.parseDouble(params.get("credits")), Integer.parseInt(params.get("totalHours")), params.get("description"));
        } else if("offering".equals(type)) {
            repo.executeAdminUpdate("INSERT INTO CourseOffering (CourseID, TeacherID, Semester, Classroom, ScheduleInfo, Capacity) VALUES (?,?,?,?,?,?)",
                    params.get("courseId"), params.get("teacherId"), "2026秋季", params.get("classroom"), params.get("schedule"), Integer.parseInt(params.get("capacity")));
        } else if("department".equals(type)) {
            // 🌟 核心补全：UI直接支持新增院系字典
            repo.executeAdminUpdate("INSERT INTO Department (DeptID, DeptName) VALUES (?, ?)", params.get("deptId"), params.get("deptName"));
        }
    }

    @Override
    public void modifyEntity(String type, Map<String, String> params) {
        if("student".equals(type)) {
            repo.executeAdminUpdate("UPDATE Student SET RealName=?, DeptID=?, Major=? WHERE StudentId=?", params.get("realName"), params.get("deptId"), params.get("major"), params.get("studentId"));
        } else if("teacher".equals(type)) {
            repo.executeAdminUpdate("UPDATE Teacher SET RealName=?, DeptID=?, Title=? WHERE TeacherId=?", params.get("realName"), params.get("deptId"), params.get("title"), params.get("teacherId"));
        } else if("course".equals(type)) {
            repo.executeAdminUpdate("UPDATE Course SET CourseName=?, Credits=?, TotalHours=?, Description=? WHERE CourseID=?", params.get("courseName"), Double.parseDouble(params.get("credits")), Integer.parseInt(params.get("totalHours")), params.get("description"), params.get("courseId"));
        } else if("offering".equals(type)) {
            repo.executeAdminUpdate("UPDATE CourseOffering SET Classroom=?, ScheduleInfo=?, Capacity=? WHERE OfferingID=?", params.get("classroom"), params.get("schedule"), Integer.parseInt(params.get("capacity")), params.get("offeringId"));
        } else if("department".equals(type)) {
            // 🌟 核心补全：UI直接支持修改院系字典
            repo.executeAdminUpdate("UPDATE Department SET DeptName = ? WHERE DeptID = ?", params.get("deptName"), params.get("deptId"));
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeEntity(String type, String id) {
        if("offering".equals(type)) {
            int offId = Integer.parseInt(id);
            // 🌟 安全级联锁：下架排课计划前，先把底下选了课的学生记录抹掉，防止约束报错
            repo.deleteEnrollmentsByOffering(offId);
            repo.executeAdminUpdate("DELETE FROM CourseOffering WHERE OfferingID = ?", offId);
        } else if("student".equals(type)) {
            repo.executeAdminUpdate("DELETE FROM Enrollment WHERE StudentID = ?", id);
            repo.executeAdminUpdate("DELETE FROM Student WHERE StudentId = ?", id);
        } else if("teacher".equals(type)) {
            repo.executeAdminUpdate("DELETE FROM Teacher WHERE TeacherId = ?", id);
        } else if("course".equals(type)) {
            repo.executeAdminUpdate("DELETE FROM Course WHERE CourseID = ?", id);
        } else if("department".equals(type)) {
            // 🌟 核心补全：UI直接支持剔除院系字典
            repo.executeAdminUpdate("DELETE FROM Department WHERE DeptID = ?", id);
        }
    }

    @Override
    public void resetAccountPassword(String role, String userId) {
        String hash = ec.encode("123456");
        if("student".equals(role)) repo.resetUserPassword("Student", "StudentId", userId, hash);
        else if("teacher".equals(role)) repo.resetUserPassword("Teacher", "TeacherId", userId, hash);
    }

    @Override
    public int purgeGraduates(int year) {
        repo.executeAdminUpdate("DELETE FROM Enrollment WHERE StudentID IN (SELECT StudentId FROM Student WHERE EnrollYear = ?)", year);
        return repo.executeAdminUpdate("DELETE FROM Student WHERE EnrollYear = ?", year);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int importStudents(MultipartFile file) throws Exception {
        int count = 0; String defPwd = ec.encode("123456");
        try (Workbook workbook = WorkbookFactory.create(file.getInputStream())) {
            Sheet sheet = workbook.getSheetAt(0);
            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i); if (row == null) continue;
                for (int j = 0; j <= 5; j++) { if (row.getCell(j) != null) row.getCell(j).setCellType(CellType.STRING); }
                String stuId = row.getCell(0) == null ? "" : row.getCell(0).getStringCellValue().trim(); if (stuId.isEmpty()) continue;
                String name = row.getCell(1) == null ? "" : row.getCell(1).getStringCellValue().trim();
                String gender = row.getCell(2) == null ? "" : row.getCell(2).getStringCellValue().trim();
                String deptId = row.getCell(3) == null ? "" : row.getCell(3).getStringCellValue().trim();
                String major = row.getCell(4) == null ? "" : row.getCell(4).getStringCellValue().trim();
                String yearStr = row.getCell(5) == null ? "" : row.getCell(5).getStringCellValue().trim();
                int year = yearStr.isEmpty() ? 2026 : (int)Double.parseDouble(yearStr);
                repo.executeAdminUpdate("INSERT INTO Student (StudentId, RealName, Gender, DeptID, Major, EnrollYear, PasswordHash) VALUES (?, ?, ?, ?, ?, ?, ?)", stuId, name, gender, deptId, major, year, defPwd);
                count++;
            }
        }
        return count;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int importTeachers(MultipartFile file) throws Exception {
        int count = 0; String defPwd = ec.encode("123456");
        try (Workbook workbook = WorkbookFactory.create(file.getInputStream())) {
            Sheet sheet = workbook.getSheetAt(0);
            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i); if (row == null) continue;
                for (int j = 0; j <= 4; j++) { if (row.getCell(j) != null) row.getCell(j).setCellType(CellType.STRING); }
                String tchId = row.getCell(0) == null ? "" : row.getCell(0).getStringCellValue().trim(); if (tchId.isEmpty()) continue;
                String name = row.getCell(1) == null ? "" : row.getCell(1).getStringCellValue().trim();
                String deptId = row.getCell(2) == null ? "" : row.getCell(2).getStringCellValue().trim();
                String title = row.getCell(3) == null ? "" : row.getCell(3).getStringCellValue().trim();
                String phone = row.getCell(4) == null ? "" : row.getCell(4).getStringCellValue().trim();
                repo.executeAdminUpdate("INSERT INTO Teacher (TeacherId, RealName, DeptID, Title, Phone, PasswordHash) VALUES (?, ?, ?, ?, ?, ?)", tchId, name, deptId, title, phone, defPwd);
                count++;
            }
        }
        return count;
    }
}