-- =============================================
-- 1. 创建数据库
-- =============================================
USE master
GO

IF NOT EXISTS (SELECT * FROM sys.databases WHERE name = 'ElectiveCourseDB')
BEGIN
    CREATE DATABASE ElectiveCourseDB;
END
GO

USE ElectiveCourseDB;
GO

-- =============================================
-- 2. 创建基础信息表 (院系、教师、学生)
-- =============================================

-- [院系表]
IF OBJECT_ID('Department', 'U') IS NOT NULL DROP TABLE Department;
CREATE TABLE Department (
    DeptNo INT IDENTITY(1,1),                 -- 序号 (自增)
    DeptID VARCHAR(20) PRIMARY KEY,           -- 院系代码 (主键)
    DeptName NVARCHAR(50) NOT NULL UNIQUE,    -- 院系名称 (如：计算机学院)
    CreateTime DATETIME DEFAULT GETDATE()
);

-- [教师表]
IF OBJECT_ID('Teacher', 'U') IS NOT NULL DROP TABLE Teacher;
CREATE TABLE Teacher (
    TeacherNo INT IDENTITY(1,1),              -- 序号 (自增)
    TeacherId VARCHAR(20) PRIMARY KEY,        -- 教师工号 (主键)
    RealName NVARCHAR(50) NOT NULL,           -- 真实姓名
    PasswordHash VARCHAR(100) NOT NULL DEFAULT '123456', 
    DeptID VARCHAR(20) FOREIGN KEY REFERENCES Department(DeptID), -- 【修正】：改为 VARCHAR，与院系表主键一致
    Title NVARCHAR(20),                       -- 职称 
    Phone VARCHAR(20),
    AccountStatus TINYINT DEFAULT 1           -- 账号状态
);

-- [学生表]
IF OBJECT_ID('Student', 'U') IS NOT NULL DROP TABLE Student;
CREATE TABLE Student (
    StudentNo INT IDENTITY(1,1),              -- 序号 (自增)
    StudentId VARCHAR(20) PRIMARY KEY,        -- 学号 (主键)
    RealName NVARCHAR(50) NOT NULL,           -- 真实姓名
    PasswordHash VARCHAR(100) NOT NULL DEFAULT '123456',
    Gender NCHAR(1) CHECK (Gender IN (N'男', N'女')),
    DeptID VARCHAR(20) FOREIGN KEY REFERENCES Department(DeptID), -- 【修正】：改为 VARCHAR
    Major NVARCHAR(50),                       -- 专业 
    EnrollYear INT,                           -- 入学年份
    AccountStatus TINYINT DEFAULT 1           -- 账号状态 
);

-- [管理员表]
IF OBJECT_ID('Admin', 'U') IS NOT NULL DROP TABLE Admin;
CREATE TABLE Admin (
    AdminNo INT IDENTITY(1,1),
    AdminId VARCHAR(20) PRIMARY KEY,
    RealName NVARCHAR(50) NOT NULL,
    PasswordHash VARCHAR(100) NOT NULL DEFAULT '123456',
    AccountStatus TINYINT DEFAULT 1
);


-- =============================================
-- 3. 创建核心业务表 (课程、开课计划、选课记录)
-- =============================================

-- [课程字典表] 
IF OBJECT_ID('Course', 'U') IS NOT NULL DROP TABLE Course;
CREATE TABLE Course (
    CourseNo INT IDENTITY(1,1),               -- 【补充】：加上序号保持统一
    CourseID VARCHAR(20) PRIMARY KEY,         -- 课程主键
    CourseName NVARCHAR(100) NOT NULL,        -- 课程名称 
    Credits DECIMAL(3,1) NOT NULL,            -- 学分 
    TotalHours INT NOT NULL,                  -- 总学时 
    Description NVARCHAR(MAX)                 -- 课程简介
);

-- [开课计划表]
IF OBJECT_ID('CourseOffering', 'U') IS NOT NULL DROP TABLE CourseOffering;
CREATE TABLE CourseOffering (
OfferingID INT IDENTITY(1,1) PRIMARY KEY, -- 开课计划主键
CourseID VARCHAR(20) NOT NULL FOREIGN KEY REFERENCES Course(CourseID), -- 【修正】：改为 VARCHAR
TeacherID VARCHAR(20) NOT NULL FOREIGN KEY REFERENCES Teacher(TeacherID), -- 【修正】：改为 VARCHAR
Semester NVARCHAR(20) NOT NULL, -- 开课学期
Classroom NVARCHAR(50), -- 上课地点
ScheduleInfo NVARCHAR(100), -- 上课时间
Capacity INT NOT NULL, -- 总容量
SelectedCount INT NOT NULL DEFAULT 0, -- 已选人数
OfferingStatus TINYINT DEFAULT 1, -- 状态

-- 核心防线：防止超卖
CONSTRAINT CHK_Capacity CHECK (SelectedCount <= Capacity AND SelectedCount >= 0)
);

-- [选课记录表] 
IF OBJECT_ID('Enrollment', 'U') IS NOT NULL DROP TABLE Enrollment;
CREATE TABLE Enrollment (
    EnrollmentID INT IDENTITY(1,1) PRIMARY KEY, -- 纯关系表，保留INT自增主键即可，不需要业务ID
    StudentID VARCHAR(20) NOT NULL FOREIGN KEY REFERENCES Student(StudentID),   -- 【修正】：改为 VARCHAR
    OfferingID Int NOT NULL FOREIGN KEY REFERENCES CourseOffering(OfferingID), -- 【修正】：改为 VARCHAR
    EnrollTime DATETIME DEFAULT GETDATE(),      -- 选课时间
    Score DECIMAL(5,2),                         -- 成绩 
    EnrollStatus TINYINT DEFAULT 1,             -- 选课状态 

    -- 防重约束：同一个学生，在同一个开课计划中只能有一条记录
    CONSTRAINT UK_Student_Offering UNIQUE (StudentID, OfferingID)
);
GO

-- USE master
-- GO

-- DROP DATABASE ElectiveCourseDB
-- GO



-- -- =============================================
-- -- 清理旧测试数据 (注意顺序：先删子表，后删父表)
-- -- =============================================
-- DELETE FROM Enrollment;
-- DELETE FROM CourseOffering;
-- DELETE FROM Course;
-- DELETE FROM Student;
-- DELETE FROM Teacher;
-- DELETE FROM Department;
-- GO

-- -- 2. 重置所有表的 ID 计数器（让 ID 从 1 开始重新计数）
-- DBCC CHECKIDENT ('Department', RESEED, 1);
-- DBCC CHECKIDENT ('Teacher', RESEED, 1);
-- DBCC CHECKIDENT ('Student', RESEED, 1);
-- DBCC CHECKIDENT ('Course', RESEED, 1);
-- DBCC CHECKIDENT ('CourseOffering', RESEED, 1);
-- DBCC CHECKIDENT ('Enrollment', RESEED, 1);

-- =============================================
-- 1. 插入院系数据 (让 DeptNo 自动生成)
-- =============================================

INSERT INTO Department (DeptID, DeptName)
VALUES 
    ('D001', N'计算机科学与技术学院'),
    ('D002', N'软件学院'),
    ('D003', N'电子信息工程学院'),
    ('D004', N'机械工程学院'),
    ('D005', N'土木工程学院'),
    ('D006', N'经济管理学院'),
    ('D007', N'外国语学院'),
    ('D008', N'艺术设计学院'),
    ('D009', N'数理学院'),
    ('D010', N'医学院');

GO

-- =============================================
-- 2. 插入教师数据 (让 TeacherNo 自动生成)
-- =============================================
INSERT INTO Teacher (TeacherId, RealName, DeptID, Title, Phone)
VALUES 
    ('T2001', N'张建国', 'D001', N'教授', '13800138001'),
    ('T2002', N'李爱华', 'D002', N'副教授', '13800138002'),
    ('T2003', N'王志强', 'D003', N'讲师', '13800138003'),
    ('T2004', N'刘红梅', 'D004', N'教授', '13800138004'),
    ('T2005', N'陈明远', 'D005', N'助教', '13800138005'),
    ('T2006', N'赵雅琴', 'D006', N'副教授', '13800138006'),
    ('T2007', N'周海涛', 'D007', N'讲师', '13800138007'),
    ('T2008', N'吴小燕', 'D008', N'教授', '13800138008'),
    ('T2009', N'孙博文', 'D009', N'副教授', '13800138009'),
    ('T2010', N'马文静', 'D010', N'讲师', '13800138010');

GO


-- =============================================
-- 3. 插入学生数据 (让 StudentNo 自动生成)
-- =============================================
INSERT INTO Student (StudentId, RealName, Gender, DeptID, Major, EnrollYear)
VALUES 
    ('S1001', N'王小明', N'男', 'D001', N'计算机科学', 2023),
    ('S1002', N'赵灵儿', N'女', 'D002', N'软件工程', 2023),
    ('S1003', N'林月如', N'女', 'D001', N'网络安全', 2023),
    ('S1004', N'张子豪', N'男', 'D003', N'电子信息', 2023),
    ('S1005', N'刘思琪', N'女', 'D004', N'机械设计', 2023),
    ('S1006', N'陈宇恒', N'男', 'D005', N'土木工程', 2023),
    ('S1007', N'苏雨桐', N'女', 'D006', N'会计学', 2023),
    ('S1008', N'江致远', N'男', 'D007', N'英语翻译', 2023),
    ('S1009', N'许佳宁', N'女', 'D008', N'视觉传达', 2023),
    ('S1010', N'顾星辰', N'男', 'D009', N'应用数学', 2023);
GO

-- 插入一个超级管理员测试账号
INSERT INTO Admin (AdminId, RealName, PasswordHash)
VALUES ('A8888', N'系统超管', '123456');
GO

-- =============================================
-- 4. 插入课程字典数据 (让 CourseNo 自动生成)
-- =============================================
INSERT INTO Course (CourseID, CourseName, Credits, TotalHours)
VALUES 
    ('C001', N'Java高级程序设计', 3.0, 48),
    ('C002', N'数据库系统概论', 4.0, 64),
    ('C003', N'计算机网络', 3.0, 48),
    ('C004', N'模拟电子技术', 3.5, 56),
    ('C005', N'高等数学', 3.0, 48),
    ('C006', N'大学英语', 4.0, 64),
    ('C007', N'数据结构', 3.0, 48),
    ('C008', N'体育', 3.5, 56),
    ('C009', N'计算机导论', 3.0, 48),
    ('C010', N'艺术鉴赏', 3.5, 56);
GO

-- =============================================
-- 5. 插入开课计划数据 (让 OfferingNo 自动生成)
-- =============================================
INSERT INTO CourseOffering (CourseID, TeacherID, Semester, Classroom, ScheduleInfo, Capacity, SelectedCount)
VALUES 
    ('C001', 'T2001', N'2023-2024秋季', N'一教-201', N'周二 3-4节', 50, 0),
    ('C002', 'T2002', N'2023-2024秋季', N'二教-305', N'周四 5-6节', 50, 0),
    ('C003', 'T2003', N'2023-2024秋季', N'一教-402', N'周一 1-2节', 45, 0),
    ('C004', 'T2004', N'2023-2024秋季', N'机房-103', N'周三 7-8节', 40, 0),
    ('C005', 'T2005', N'2023-2024秋季', N'三教-106', N'周五 3-4节', 50, 0),
    ('C006', 'T2006', N'2023-2024秋季', N'二教-204', N'周二 7-8节', 48, 0),
    ('C007', 'T2007', N'2023-2024秋季', N'主楼-501', N'周一 5-6节', 60, 0),
    ('C008', 'T2008', N'2023-2024秋季', N'经管楼-202', N'周四 1-2节', 45, 0),
    ('C009', 'T2009', N'2023-2024秋季', N'艺术楼-301', N'周三 3-4节', 35, 0),
    ('C010', 'T2010', N'2023-2024秋季', N'机电楼-403', N'周五 1-2节', 42, 0);
GO




-- SELECT OfferingID,Capacity,selectedCount FROM CourseOffering
-- GO

-- select * from Enrollment
-- go