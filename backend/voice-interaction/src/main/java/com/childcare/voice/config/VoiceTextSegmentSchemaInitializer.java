package com.childcare.voice.config;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class VoiceTextSegmentSchemaInitializer {

    private final JdbcTemplate jdbcTemplate;

    @PostConstruct
    public void init() {
        jdbcTemplate.execute(
                "CREATE TABLE IF NOT EXISTS voice_text_segment (" +
                        "id BIGINT PRIMARY KEY AUTO_INCREMENT," +
                        "user_id BIGINT NULL," +
                        "user_role VARCHAR(20) NOT NULL," +
                        "source_filename VARCHAR(255) NULL," +
                        "text_file_path VARCHAR(500) NOT NULL," +
                        "segment_index INT NOT NULL," +
                        "segment_text LONGTEXT NOT NULL," +
                        "keywords VARCHAR(1000) NULL," +
                        "created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP," +
                        "INDEX idx_voice_user (user_id)," +
                        "INDEX idx_voice_role (user_role)," +
                        "INDEX idx_voice_created (created_at)" +
                        ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4"
        );
        ensureColumnAndIndexCompatibility();
        log.info("voice_text_segment 表已就绪");
    }

    private void ensureColumnAndIndexCompatibility() {
        ensureColumnExists("user_id", "ALTER TABLE voice_text_segment ADD COLUMN user_id BIGINT NULL");
        ensureColumnExists("user_role", "ALTER TABLE voice_text_segment ADD COLUMN user_role VARCHAR(20) NOT NULL DEFAULT 'unknown'");
        ensureColumnExists("source_filename", "ALTER TABLE voice_text_segment ADD COLUMN source_filename VARCHAR(255) NULL");
        ensureColumnExists("text_file_path", "ALTER TABLE voice_text_segment ADD COLUMN text_file_path VARCHAR(500) NOT NULL DEFAULT ''");
        ensureColumnExists("segment_index", "ALTER TABLE voice_text_segment ADD COLUMN segment_index INT NOT NULL DEFAULT 1");
        ensureColumnExists("segment_text", "ALTER TABLE voice_text_segment ADD COLUMN segment_text LONGTEXT NOT NULL");
        ensureColumnExists("keywords", "ALTER TABLE voice_text_segment ADD COLUMN keywords VARCHAR(1000) NULL");
        ensureColumnExists("created_at", "ALTER TABLE voice_text_segment ADD COLUMN created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP");

        jdbcTemplate.execute("UPDATE voice_text_segment SET user_role = 'unknown' WHERE user_role IS NULL OR TRIM(user_role) = ''");
        jdbcTemplate.execute("UPDATE voice_text_segment SET text_file_path = '' WHERE text_file_path IS NULL");
        jdbcTemplate.execute("UPDATE voice_text_segment SET segment_index = 1 WHERE segment_index IS NULL");
        jdbcTemplate.execute("UPDATE voice_text_segment SET segment_text = '' WHERE segment_text IS NULL");
        jdbcTemplate.execute("UPDATE voice_text_segment SET created_at = NOW() WHERE created_at IS NULL");

        jdbcTemplate.execute("ALTER TABLE voice_text_segment MODIFY COLUMN user_role VARCHAR(20) NOT NULL");
        jdbcTemplate.execute("ALTER TABLE voice_text_segment MODIFY COLUMN text_file_path VARCHAR(500) NOT NULL");
        jdbcTemplate.execute("ALTER TABLE voice_text_segment MODIFY COLUMN segment_index INT NOT NULL");
        jdbcTemplate.execute("ALTER TABLE voice_text_segment MODIFY COLUMN segment_text LONGTEXT NOT NULL");
        jdbcTemplate.execute("ALTER TABLE voice_text_segment MODIFY COLUMN keywords VARCHAR(1000) NULL");
        jdbcTemplate.execute("ALTER TABLE voice_text_segment MODIFY COLUMN created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP");

        ensureIndexExists("idx_voice_user", "CREATE INDEX idx_voice_user ON voice_text_segment(user_id)");
        ensureIndexExists("idx_voice_role", "CREATE INDEX idx_voice_role ON voice_text_segment(user_role)");
        ensureIndexExists("idx_voice_created", "CREATE INDEX idx_voice_created ON voice_text_segment(created_at)");
    }

    private void ensureColumnExists(String columnName, String alterSql) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(1) FROM information_schema.COLUMNS " +
                        "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'voice_text_segment' AND COLUMN_NAME = ?",
                Integer.class,
                columnName
        );
        if (count != null && count == 0) {
            jdbcTemplate.execute(alterSql);
            log.info("voice_text_segment 新增列: {}", columnName);
        }
    }

    private void ensureIndexExists(String indexName, String createSql) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(1) FROM information_schema.STATISTICS " +
                        "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'voice_text_segment' AND INDEX_NAME = ?",
                Integer.class,
                indexName
        );
        if (count != null && count == 0) {
            jdbcTemplate.execute(createSql);
            log.info("voice_text_segment 新增索引: {}", indexName);
        }
    }
}
