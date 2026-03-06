-- Fast Java Coding Database Schema
-- Database: fjc_generator

CREATE DATABASE IF NOT EXISTS fjc_generator
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_unicode_ci;

USE fjc_generator;

-- 用户表
CREATE TABLE IF NOT EXISTS fjc_user (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '用户ID',
    username VARCHAR(64) NOT NULL COMMENT '用户名',
    password VARCHAR(128) NOT NULL COMMENT '密码',
    nickname VARCHAR(64) DEFAULT '' COMMENT '昵称',
    email VARCHAR(128) DEFAULT '' COMMENT '邮箱',
    mobile VARCHAR(32) DEFAULT '' COMMENT '手机号',
    avatar VARCHAR(512) DEFAULT '' COMMENT '头像',
    status TINYINT NOT NULL DEFAULT '1' COMMENT '状态 0-禁用 1-正常',
    creator VARCHAR(64) DEFAULT '' COMMENT '创建者',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updater VARCHAR(64) DEFAULT '' COMMENT '更新者',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted BIT(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
    tenant_id BIGINT NOT NULL DEFAULT '0' COMMENT '租户ID',
    PRIMARY KEY (id),
    UNIQUE KEY uk_username (username),
    KEY idx_tenant_id (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- 项目表
CREATE TABLE IF NOT EXISTS fjc_project (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '项目ID',
    user_id BIGINT DEFAULT NULL COMMENT '用户ID',
    name VARCHAR(128) NOT NULL COMMENT '项目名称',
    description VARCHAR(512) DEFAULT '' COMMENT '项目描述',
    requirement TEXT COMMENT '需求描述',
    status VARCHAR(32) NOT NULL DEFAULT 'DRAFT' COMMENT '状态 DRAFT-草稿 ANALYZING-分析中 GENERATING-生成中 COMPLETED-已完成 FAILED-失败',
    progress INT NOT NULL DEFAULT '0' COMMENT '进度 0-100',
    error_msg VARCHAR(1024) DEFAULT '' COMMENT '错误信息',
    creator VARCHAR(64) DEFAULT '' COMMENT '创建者',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updater VARCHAR(64) DEFAULT '' COMMENT '更新者',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted BIT(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
    tenant_id BIGINT NOT NULL DEFAULT '0' COMMENT '租户ID',
    PRIMARY KEY (id),
    KEY idx_user_id (user_id),
    KEY idx_status (status),
    KEY idx_tenant_id (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='项目表';

-- 项目文件表
CREATE TABLE IF NOT EXISTS fjc_project_file (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '文件ID',
    project_id BIGINT NOT NULL COMMENT '项目ID',
    file_type VARCHAR(32) NOT NULL COMMENT '文件类型 SQL_SCHEMA-SQL BACKEND_JAVA-后端Java BACKEND_RESOURCE-后端资源 FRONTEND_VUE-前端Vue FRONTEND_ASSET-前端资源 README-README',
    file_path VARCHAR(512) NOT NULL COMMENT '文件路径',
    file_name VARCHAR(128) NOT NULL COMMENT '文件名',
    language VARCHAR(32) DEFAULT '' COMMENT '语言',
    content LONGTEXT COMMENT '文件内容',
    file_size BIGINT DEFAULT '0' COMMENT '文件大小',
    creator VARCHAR(64) DEFAULT '' COMMENT '创建者',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updater VARCHAR(64) DEFAULT '' COMMENT '更新者',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted BIT(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
    tenant_id BIGINT NOT NULL DEFAULT '0' COMMENT '租户ID',
    PRIMARY KEY (id),
    KEY idx_project_id (project_id),
    KEY idx_file_type (file_type),
    KEY idx_tenant_id (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='项目文件表';

-- 初始化测试数据
INSERT INTO fjc_user (id, username, password, nickname, email, status, creator, updater, tenant_id)
VALUES (1, 'admin', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt.RNxu', '管理员', 'admin@example.com', 1, 'system', 'system', 1);

INSERT INTO fjc_project (id, user_id, name, description, requirement, status, progress, creator, updater, tenant_id)
VALUES (1, 1, '用户管理系统', '一个简单的用户管理增删改查系统', '需要实现用户的增删改查功能，包括用户列表、新增用户、编辑用户、删除用户', 'COMPLETED', 100, 'system', 'system', 1);
