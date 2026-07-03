package com.example.coursesys.service;

import com.example.coursesys.entity.UserProfile;
import java.util.Map;

public interface UserService {
    Map<String, Object> processLogin(String id, String password, String role);
    UserProfile fetchProfile(String userId, String role);
    void updatePassword(String role, String userId, String oldPwd, String newPwd);
}