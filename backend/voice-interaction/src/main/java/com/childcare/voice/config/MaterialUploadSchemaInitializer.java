package com.childcare.voice.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;

/**
 * 初始化资料上传表结构，兼容 student/parent/teacher 三类上传者
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MaterialUploadSchemaInitializer {

    private final JdbcTemplate jdbcTemplate;

    @PostConstruct
    public void init() {
        if (!tableExists("material_upload")) {
            log.info("material_upload 表不存在，跳过结构初始化");
            return;
        }
        ensureMaterialNoColumn();
        ensureUploaderRoleEnum();
    }

    private void ensureMaterialNoColumn() {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(1) FROM information_schema.COLUMNS " +
                        "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'material_upload' AND COLUMN_NAME = 'material_no'",
                Integer.class
        );

        if (count != null && count == 0) {
            jdbcTemplate.execute("ALTER TABLE material_upload ADD COLUMN material_no VARCHAR(64) NULL COMMENT '资料编号'");
            jdbcTemplate.execute("UPDATE material_upload SET material_no = CONCAT('MAT-LEGACY-', id) WHERE material_no IS NULL");
            jdbcTemplate.execute("ALTER TABLE material_upload MODIFY COLUMN material_no VARCHAR(64) NOT NULL COMMENT '资料编号'");
            log.info("material_upload 新增 material_no 列完成");
        }

        normalizeMaterialNoValues();
        jdbcTemplate.execute("ALTER TABLE material_upload MODIFY COLUMN material_no VARCHAR(64) NOT NULL COMMENT '资料编号'");

        Integer uniqueIndexCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(1) FROM information_schema.STATISTICS " +
                        "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'material_upload' AND INDEX_NAME = 'uk_material_no'",
                Integer.class
        );

        if (uniqueIndexCount != null && uniqueIndexCount == 0) {
            jdbcTemplate.execute("ALTER TABLE material_upload ADD UNIQUE KEY uk_material_no (material_no)");
            log.info("material_upload 新增 uk_material_no 唯一索引完成");
        }
    }

    private void normalizeMaterialNoValues() {
        jdbcTemplate.execute(
                "UPDATE material_upload " +
                        "SET material_no = CONCAT('MAT-LEGACY-', id) " +
                        "WHERE material_no IS NULL OR TRIM(material_no) = ''"
        );

        jdbcTemplate.execute(
                "UPDATE material_upload t " +
                        "JOIN (" +
                        "  SELECT material_no, MIN(id) AS keep_id " +
                        "  FROM material_upload " +
                        "  GROUP BY material_no " +
                        "  HAVING COUNT(1) > 1" +
                        ") d ON d.material_no = t.material_no " +
                        "SET t.material_no = CONCAT(t.material_no, '-', t.id) " +
                        "WHERE t.id <> d.keep_id"
        );
    }

    private void ensureUploaderRoleEnum() {
        String columnType = jdbcTemplate.queryForObject(
                "SELECT COLUMN_TYPE FROM information_schema.COLUMNS " +
                        "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'material_upload' AND COLUMN_NAME = 'uploader_role'",
                String.class
        );

        if (columnType != null && !columnType.contains("'student'")) {
            jdbcTemplate.execute(
                    "ALTER TABLE material_upload " +
                            "MODIFY COLUMN uploader_role ENUM('student','parent','teacher') NOT NULL COMMENT '上传者角色'"
            );
            log.info("material_upload.uploader_role 已扩展为 student/parent/teacher");
        }
    }

    private boolean tableExists(String tableName) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(1) FROM information_schema.TABLES " +
                        "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ?",
                Integer.class,
                tableName
        );
        return count != null && count > 0;
    }
}
