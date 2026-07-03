package com.example.coursesys;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@SpringBootApplication
public class CourseSysApplication {

    public static void main(String[] args) {
        System.out.println("【真正的 123456 哈希值是】：" + new BCryptPasswordEncoder().encode("123456"));
        SpringApplication.run(CourseSysApplication.class, args);
    }

}
