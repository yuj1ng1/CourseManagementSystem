package com.example.coursesys.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Map;

@Repository
public class SystemRepository {

    private final JdbcTemplate jdbc;
    public SystemRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    // --- 1. 基础认证与基础查询大盘 ---
    public Map<String, Object> findUserByIdAndTable(String idCol, String table, String id) {
        String sql = "SELECT * FROM " + table + " WHERE " + idCol + " = ?";
        List<Map<String, Object>> list = jdbc.queryForList(sql, id);
        return list.isEmpty() ? null : list.get(0);
    }

    public List<Map<String, Object>> queryEnrolledStudents(int offeringId) {
        return jdbc.queryForList("SELECT s.StudentId, s.RealName, s.Gender, s.Major, d.DeptName, e.EnrollTime, e.Score FROM Enrollment e JOIN Student s ON e.StudentID = s.StudentId LEFT JOIN Department d ON s.DeptID = d.DeptID WHERE e.OfferingID = ? ORDER BY e.EnrollTime DESC", offeringId);
    }

    public int updateStudentScore(int offeringId, String studentId, double score) {
        return jdbc.update("UPDATE Enrollment SET Score = ? WHERE OfferingID = ? AND StudentID = ?", score, offeringId, studentId);
    }

    public List<Map<String, Object>> queryStudentEnrollments(String studentId) {
        String sql = "SELECT o.OfferingID, c.CourseName, c.Credits, t.RealName AS TeacherName, o.Classroom, o.ScheduleInfo, e.Score FROM Enrollment e JOIN CourseOffering o ON e.OfferingID = o.OfferingID JOIN Course c ON o.CourseID = c.CourseID JOIN Teacher t ON o.TeacherID = t.TeacherId WHERE e.StudentID = ? AND e.EnrollStatus = 1";
        return jdbc.queryForList(sql, studentId);
    }

    public List<Map<String, Object>> getActiveSelectionPool() {
        String sql = "SELECT o.OfferingID, c.CourseName, t.RealName AS TeacherName, o.Classroom, o.ScheduleInfo, o.Capacity, (SELECT COUNT(*) FROM Enrollment WHERE OfferingID = o.OfferingID AND EnrollStatus = 1) AS SelectedCount FROM CourseOffering o JOIN Course c ON o.CourseID = c.CourseID JOIN Teacher t ON o.TeacherID = t.TeacherId";
        return jdbc.queryForList(sql);
    }

    public List<Map<String, Object>> getTeacherSchedule(String teacherId) {
        String sql = "SELECT o.OfferingID, c.CourseName, o.Classroom, o.ScheduleInfo, o.Capacity, (SELECT COUNT(*) FROM Enrollment WHERE OfferingID = o.OfferingID AND EnrollStatus = 1) AS SelectedCount FROM CourseOffering o JOIN Course c ON o.CourseID = c.CourseID WHERE o.TeacherID = ?";
        return jdbc.queryForList(sql, teacherId);
    }

    // --- 2. 管理员原生高级维护接口 ---
    public int executeAdminUpdate(String sql, Object... args) {
        return jdbc.update(sql, args);
    }

    public List<Map<String, Object>> executeAdminQuery(String sql, Object... args) {
        return jdbc.queryForList(sql, args);
    }

    public void deleteEnrollmentsByOffering(int offeringId) {
        jdbc.update("DELETE FROM Enrollment WHERE OfferingID = ?", offeringId);
    }

    public void resetUserPassword(String table, String idCol, String id, String pwdHash) {
        jdbc.update("UPDATE " + table + " SET PasswordHash = ? WHERE " + idCol + " = ?", pwdHash, id);
    }

    public void changePassword(String table, String idCol, String userId, String encode) {
        resetUserPassword(table, idCol, userId, encode);
    }

    public List<Map<String, Object>> queryTeacherCourses(String teacherId) {
        return getTeacherSchedule(teacherId);
    }

    // --- 3. 🌟 新增：完美适配 CourseServiceImpl 的核心高并发选课逻辑方法 ---

    // 映射选课池大盘查询
    public List<Map<String, Object>> queryActiveCourses() {
        return getActiveSelectionPool();
    }

    // 查询指定开课计划的时间和容纳量
    public Map<String, Object> findOfferingWithTime(int offeringId) {
        String sql = "SELECT OfferingID, ScheduleInfo, Capacity FROM CourseOffering WHERE OfferingID = ?";
        List<Map<String, Object>> list = jdbc.queryForList(sql, offeringId);
        return list.isEmpty() ? null : list.get(0);
    }

    // 获取某个学生目前已经选中的全部课程的上课时间片段，用于做冲突拦截
    public List<String> getStudentSchedules(String studentId) {
        String sql = "SELECT o.ScheduleInfo FROM Enrollment e JOIN CourseOffering o ON e.OfferingID = o.OfferingID WHERE e.StudentID = ? AND e.EnrollStatus = 1";
        return jdbc.queryForList(sql, String.class, studentId);
    }

    // 智能动态判定班级容量是否已经爆满
    public int updateSelectedCount(int offeringId, int amount) {
        if (amount > 0) {
            Integer cap = jdbc.queryForObject("SELECT Capacity FROM CourseOffering WHERE OfferingID = ?", Integer.class, offeringId);
            Integer cur = jdbc.queryForObject("SELECT COUNT(*) FROM Enrollment WHERE OfferingID = ?", Integer.class, offeringId);
            if (cap != null && cur != null && cur >= cap) {
                return 0; // 0 表示名额爆满，通知业务层抛出 RuntimeException
            }
        }
        return 1; // 1 表示通过安全验证，名额未满
    }

    // 真正向学生选课流水表中打入一条数据
    public void insertEnrollment(String studentId, int offeringId) {
        String sql = "INSERT INTO Enrollment (StudentID, OfferingID, EnrollTime, Score, EnrollStatus) VALUES (?, ?, GETDATE(), NULL, 1)";
        jdbc.update(sql, studentId, offeringId);
    }

    // 执行退课抹除
    public int deleteEnrollment(String studentId, int offeringId) {
        String sql = "DELETE FROM Enrollment WHERE StudentID = ? AND OfferingID = ?";
        return jdbc.update(sql, studentId, offeringId);
    }
}