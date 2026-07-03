package com.example.coursesys.controller;

import com.example.coursesys.service.*;
import com.example.coursesys.service.impl.AdminServiceImpl;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class ApiController {

    private final UserService userService;
    private final CourseService courseService;
    private final TeacherService teacherService;
    private final AdminService adminService;

    public ApiController(UserService us, CourseService cs, TeacherService ts, AdminService as) {
        this.userService = us; this.courseService = cs; this.teacherService = ts; this.adminService = as;
    }

    private Map<String, Object> success(Object data) {
        Map<String, Object> map = new HashMap<>(); map.put("success", true); if (data != null) map.put("data", data); return map;
    }
    private Map<String, Object> successMsg(String msg) {
        Map<String, Object> map = new HashMap<>(); map.put("success", true); map.put("message", msg); return map;
    }
    private Map<String, Object> error(Exception e) {
        e.printStackTrace();
        Map<String, Object> map = new HashMap<>(); map.put("success", false);
        map.put("message", e.getMessage() != null ? e.getMessage() : "内部服务错误异常");
        return map;
    }

    @PostMapping("/login")
    public Map<String, Object> login(@RequestBody Map<String, String> req) {
        try { return success(userService.processLogin(req.get("studentId"), req.get("password"), req.get("role"))); } catch (Exception e) { return error(e); }
    }

    @GetMapping("/user/profile")
    public Map<String, Object> getProfile(@RequestParam String userId, @RequestParam String role) {
        try { return success(userService.fetchProfile(userId, role)); } catch (Exception e) { return error(e); }
    }

    @PostMapping("/changePassword")
    public Map<String, Object> changePassword(@RequestBody Map<String, String> req) {
        try { userService.updatePassword(req.get("role"), req.get("userId"), req.get("oldPassword"), req.get("newPassword")); return successMsg("密码修改成功"); } catch (Exception e) { return error(e); }
    }

    @GetMapping("/courses")
    public Map<String, Object> courses() { return success(courseService.getActiveSelectionPool()); }

    @GetMapping("/student/myCourses")
    public Map<String, Object> myCourses(@RequestParam String studentId) { return success(courseService.getStudentRecords(studentId)); }

    // 🌟 核心拦截：智能检测选课大闸开关状态
    @PostMapping("/enroll")
    public Map<String, Object> enroll(@RequestBody Map<String, Object> req) {
        try {
            if (!AdminServiceImpl.isEnrollmentOpen) throw new RuntimeException("选课通道目前处于关闭状态，拒绝写入流水！");
            courseService.executeEnroll((String) req.get("studentId"), Integer.parseInt(req.get("offeringId").toString()));
            return successMsg("选课彻底成功！");
        } catch (Exception e) { return error(e); }
    }

    @PostMapping("/drop")
    public Map<String, Object> drop(@RequestBody Map<String, Object> req) {
        try {
            if (!AdminServiceImpl.isEnrollmentOpen) throw new RuntimeException("系统提示：选课期间已过，退课通道暂时封闭！");
            courseService.executeDrop((String) req.get("studentId"), Integer.parseInt(req.get("offeringId").toString()));
            return successMsg("退课释放名额成功");
        } catch (Exception e) { return error(e); }
    }

    @GetMapping("/teacher/courses")
    public Map<String, Object> teacherCourses(@RequestParam String teacherId) { return success(teacherService.getTeacherSchedule(teacherId)); }

    @GetMapping("/teacher/course/students")
    public Map<String, Object> courseStudents(@RequestParam int offeringId) { return success(teacherService.getRoster(offeringId)); }

    // 🌟 独立登分接口
    @PostMapping("/teacher/course/grade")
    public Map<String, Object> updateGrade(@RequestBody Map<String, Object> req) {
        Map<String, Object> response = new HashMap<>();
        try {
            teacherService.updateGrade(Integer.parseInt(req.get("offeringId").toString()), req.get("studentId").toString(), Double.parseDouble(req.get("score").toString()));
            response.put("success", true); response.put("message", "成绩录入成功！"); return response;
        } catch (Exception e) { response.put("success", false); response.put("message", "错误：" + e.getMessage()); return response; }
    }

    // --- 管理员全闭环业务大路由 ---
    @GetMapping("/admin/allDataV2") public Map<String, Object> adminData() { try { return success(adminService.aggregateDashboard()); } catch (Exception e) { return error(e); } }
    @PostMapping("/admin/addStudent") public Map<String, Object> addStu(@RequestBody Map<String, String> req) { adminService.createEntity("student", req); return successMsg("录入成功"); }
    @PostMapping("/admin/addTeacher") public Map<String, Object> addTch(@RequestBody Map<String, String> req) { adminService.createEntity("teacher", req); return successMsg("录入成功"); }
    @PostMapping("/admin/addCourse") public Map<String, Object> addCrs(@RequestBody Map<String, String> req) { adminService.createEntity("course", req); return successMsg("录入成功"); }
    @PostMapping("/admin/addOffering") public Map<String, Object> addOff(@RequestBody Map<String, String> req) { adminService.createEntity("offering", req); return successMsg("录入成功"); }
    @PostMapping("/admin/addDept") public Map<String, Object> addDp(@RequestBody Map<String, String> req) { adminService.createEntity("department", req); return successMsg("新建院系字典成功"); }

    @PostMapping("/admin/updateStudent") public Map<String, Object> upStu(@RequestBody Map<String, String> req) { adminService.modifyEntity("student", req); return successMsg("更新成功"); }
    @PostMapping("/admin/updateTeacher") public Map<String, Object> upTch(@RequestBody Map<String, String> req) { adminService.modifyEntity("teacher", req); return successMsg("更新成功"); }
    @PostMapping("/admin/updateCourse") public Map<String, Object> upCrs(@RequestBody Map<String, String> req) { adminService.modifyEntity("course", req); return successMsg("更新成功"); }
    @PostMapping("/admin/updateOffering") public Map<String, Object> upOff(@RequestBody Map<String, String> req) { adminService.modifyEntity("offering", req); return successMsg("更新成功"); }
    @PostMapping("/admin/updateDept") public Map<String, Object> upDp(@RequestBody Map<String, String> req) { adminService.modifyEntity("department", req); return successMsg("更新院系成功"); }

    @PostMapping("/admin/deleteStudent") public Map<String, Object> delStu(@RequestBody Map<String, String> req) { try { adminService.removeEntity("student", req.get("studentId")); return successMsg("删除成功"); } catch (Exception e) { return error(e); } }
    @PostMapping("/admin/deleteTeacher") public Map<String, Object> delTch(@RequestBody Map<String, String> req) { try { adminService.removeEntity("teacher", req.get("teacherId")); return successMsg("删除成功"); } catch (Exception e) { return error(e); } }
    @PostMapping("/admin/deleteCourse") public Map<String, Object> delCrs(@RequestBody Map<String, String> req) { try { adminService.removeEntity("course", req.get("courseId")); return successMsg("删除成功"); } catch (Exception e) { return error(e); } }
    @PostMapping("/admin/deleteOffering") public Map<String, Object> delOff(@RequestBody Map<String, String> req) { try { adminService.removeEntity("offering", req.get("offeringId")); return successMsg("删除成功"); } catch (Exception e) { return error(e); } }
    @PostMapping("/admin/deleteDept") public Map<String, Object> delDp(@RequestBody Map<String, String> req) { try { adminService.removeEntity("department", req.get("deptId")); return successMsg("注销院系字典成功"); } catch (Exception e) { return error(e); } }

    @PostMapping("/admin/batchDeleteStudents") public Map<String, Object> batchDel(@RequestBody Map<String, String> req) { try { int rows = adminService.purgeGraduates(Integer.parseInt(req.get("enrollYear"))); return successMsg("一键清退 " + rows + " 名学生！"); } catch (Exception e) { return error(e); } }
    @PostMapping("/admin/importStudents") public Map<String, Object> impStu(@RequestParam("file") MultipartFile file) { try { return successMsg("导入成功！共计录入 " + adminService.importStudents(file) + " 名学生"); } catch (Exception e) { return error(e); } }
    @PostMapping("/admin/importTeachers") public Map<String, Object> impTch(@RequestParam("file") MultipartFile file) { try { return successMsg("导入成功！共计录入 " + adminService.importTeachers(file) + " 名教师"); } catch (Exception e) { return error(e); } }

    // 🌟 新增：一键强制降维还原初始密码接口
    @PostMapping("/admin/resetPassword")
    public Map<String, Object> resetPassword(@RequestBody Map<String, String> req) {
        try { adminService.resetAccountPassword(req.get("role"), req.get("userId")); return successMsg("账号密码已强行还原初始化为 123456 "); } catch (Exception e) { return error(e); }
    }

    // 🌟 新增：全局大闸开关状态读取与调控接口
    @GetMapping("/admin/enrollment/status")
    public Map<String, Object> getEnrollStatus() { Map<String, Object> m = new HashMap<>(); m.put("open", AdminServiceImpl.isEnrollmentOpen); return success(m); }

    @PostMapping("/admin/enrollment/toggle")
    public Map<String, Object> toggleEnrollStatus() { AdminServiceImpl.isEnrollmentOpen = !AdminServiceImpl.isEnrollmentOpen; return successMsg(AdminServiceImpl.isEnrollmentOpen ? "全校选课通道已全面【开放】" : "全校选课通道已全面【关闭】锁死"); }
}