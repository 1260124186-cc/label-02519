-- ============================================
-- 内部知识库系统 - 数据库初始化脚本
-- ============================================

SET NAMES utf8mb4;
SET CHARACTER SET utf8mb4;

CREATE DATABASE IF NOT EXISTS knowledge_base
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_unicode_ci;

USE knowledge_base;

-- 知识分类表
CREATE TABLE IF NOT EXISTS kb_category (
    id          BIGINT       NOT NULL COMMENT '主键',
    name        VARCHAR(100) NOT NULL COMMENT '分类名称',
    parent_id   BIGINT       DEFAULT 0 COMMENT '父分类ID，0为顶级',
    sort_order  INT          DEFAULT 0 COMMENT '排序号',
    description VARCHAR(500) DEFAULT NULL COMMENT '描述',
    create_time DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted     TINYINT      DEFAULT 0 COMMENT '逻辑删除',
    PRIMARY KEY (id),
    INDEX idx_parent_id (parent_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='知识分类';

-- 知识文档表
CREATE TABLE IF NOT EXISTS kb_document (
    id               BIGINT        NOT NULL COMMENT '主键',
    title            VARCHAR(200)  NOT NULL COMMENT '文档标题',
    content          LONGTEXT      NOT NULL COMMENT '文档内容（Markdown）',
    summary          VARCHAR(1000) DEFAULT NULL COMMENT '摘要',
    category_id      BIGINT        NOT NULL COMMENT '所属分类ID',
    status           TINYINT       DEFAULT 0 COMMENT '状态：0草稿 1已发布 2已归档 3索引中 4索引失败',
    permission_level TINYINT       DEFAULT 1 COMMENT '权限级别：0公开 1内部 2机密 3绝密',
    tags             JSON          DEFAULT NULL COMMENT '标签',
    creator_id       BIGINT        NOT NULL COMMENT '创建人ID',
    updater_id       BIGINT        DEFAULT NULL COMMENT '最后修改人ID',
    create_time      DATETIME      DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time      DATETIME      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted          TINYINT       DEFAULT 0 COMMENT '逻辑删除',
    PRIMARY KEY (id),
    INDEX idx_category_id (category_id),
    INDEX idx_status (status),
    INDEX idx_permission_level (permission_level),
    INDEX idx_creator_id (creator_id),
    INDEX idx_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='知识文档';

-- 用户权限表
CREATE TABLE IF NOT EXISTS kb_user_permission (
    id                  BIGINT   NOT NULL COMMENT '主键',
    user_id             BIGINT   NOT NULL COMMENT '用户ID',
    role                TINYINT  DEFAULT 0 COMMENT '角色：0只读 1编辑者 2管理员',
    max_level           TINYINT  DEFAULT 0 COMMENT '最高可访问权限级别',
    allowed_categories  JSON     DEFAULT NULL COMMENT '允许访问的分类ID列表，null表示全部',
    create_time         DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time         DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE INDEX uk_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户权限';

-- ============================================
-- 初始数据
-- ============================================

-- 默认分类
INSERT IGNORE INTO kb_category (id, name, parent_id, sort_order, description) VALUES
(1, '技术文档', 0, 1, '技术相关文档'),
(2, '运维手册', 0, 2, '运维操作手册'),
(3, '规范制度', 0, 3, '公司规范和制度'),
(4, 'Java开发', 1, 1, 'Java技术栈文档'),
(5, '前端开发', 1, 2, '前端技术栈文档'),
(6, '部署运维', 2, 1, '部署和运维文档'),
(7, '监控告警', 2, 2, '监控和告警文档');

-- 默认管理员权限（userId=1 拥有最高权限）
INSERT IGNORE INTO kb_user_permission (id, user_id, role, max_level, allowed_categories) VALUES
(1, 1, 2, 3, NULL);

-- 默认普通用户权限（userId=2 内部级别，编辑者角色）
INSERT IGNORE INTO kb_user_permission (id, user_id, role, max_level, allowed_categories) VALUES
(2, 2, 1, 1, NULL);
