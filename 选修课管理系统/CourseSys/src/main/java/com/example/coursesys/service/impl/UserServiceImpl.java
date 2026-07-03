package com.example.coursesys.service.impl;

import com.example.coursesys.entity.UserProfile;
import com.example.coursesys.repository.SystemRepository;
import com.example.coursesys.service.UserService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import java.util.HashMap;
import java.util.Map;

@Service
public class UserServiceImpl implements UserService {

    private final SystemRepository repo;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public UserServiceImpl(SystemRepository repo) {
        this.repo = repo;
    }

    @Override
    public Map<String, Object> processLogin(String id, String password, String role) {
        String[] meta = getRoleMeta(role); // meta[0] = idCol, meta[1] = tableName
        Map<String, Object> user = repo.findUserByIdAndTable(meta[0], meta[1], id);

        if (user == null || !encoder.matches(password, (String) user.get("PasswordHash"))) {
            throw new RuntimeException("账号或密码不匹配");
        }

        Map<String, Object> result = new HashMap<>();
        String realName = user.get("RealName") != null ? (String) user.get("RealName") : "未知用户";
        result.put("userName", realName);
        result.put("role", role);
        return result;
    }

    @Override
    public UserProfile fetchProfile(String userId, String role) {
        String[] meta = getRoleMeta(role);
        Map<String, Object> user = repo.findUserByIdAndTable(meta[0], meta[1], userId);
        if (user == null) throw new RuntimeException("未找到该用户详情");

        // 🌟 完美适配你的 UserProfile 实体对象
        UserProfile profile = new UserProfile();
        profile.setId(userId);
        profile.setName((String) user.get("RealName"));
        profile.setRole(role);

        if ("student".equals(role)) {
            profile.setMajor((String) user.get("Major"));
            profile.setEnrollYear(user.get("EnrollYear") != null ? Integer.parseInt(user.get("EnrollYear").toString()) : null);
        } else if ("teacher".equals(role)) {
            profile.setTitle((String) user.get("Title"));
        } else if ("admin".equals(role)) {
            profile.setDeptName("教务处");
        }
        return profile;
    }

    @Override
    public void updatePassword(String role, String userId, String oldPwd, String newPwd) {
        String[] meta = getRoleMeta(role);
        Map<String, Object> user = repo.findUserByIdAndTable(meta[0], meta[1], userId);
        if (user == null || !encoder.matches(oldPwd, (String) user.get("PasswordHash"))) {
            throw new RuntimeException("原密码校验失败！");
        }
        String newHash = encoder.encode(newPwd);
        repo.changePassword(meta[1], meta[0], userId, newHash); // 严格对应数据库映射
    }

    // 🌟 超级核心修复点：拨乱反正，彻底理清所有身份在 SQL Server 中的主键列名与真实表名！
    private String[] getRoleMeta(String role) {
        if ("student".equals(role)) {
            // 返回数组说明：第一个是主键列名，第二个是数据库真实表名
            return new String[]{"StudentId", "Student"};
        } else if ("teacher".equals(role)) {
            return new String[]{"TeacherId", "Teacher"};
        } else if ("admin".equals(role)) {
            // ✨ 之前可能写错成了 {"Admin", "AdminId"}。现已精确修正：列名叫 AdminId，表名叫 Admin！
            return new String[]{"AdminId", "Admin"};
        }
        throw new RuntimeException("未知的非法角色身份");
    }
}