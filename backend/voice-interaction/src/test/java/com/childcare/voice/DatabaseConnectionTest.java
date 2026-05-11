package com.childcare.voice;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 数据库连接测试类
 * 验证Spring Boot应用是否能成功连接到MySQL数据库
 */
@SpringBootTest
public class DatabaseConnectionTest {

    @Autowired
    private DataSource dataSource;

    /**
     * 测试数据库连接是否成功
     */
    @Test
    public void testDatabaseConnection() throws Exception {
        assertNotNull(dataSource, "DataSource should not be null");
        
        try (Connection connection = dataSource.getConnection()) {
            assertNotNull(connection, "Connection should not be null");
            assertFalse(connection.isClosed(), "Connection should not be closed");
            
            // 获取数据库元数据
            DatabaseMetaData metaData = connection.getMetaData();
            
            System.out.println("✓ 数据库连接成功！");
            System.out.println("  数据库产品名: " + metaData.getDatabaseProductName());
            System.out.println("  数据库版本: " + metaData.getDatabaseProductVersion());
            System.out.println("  驱动名: " + metaData.getDriverName());
            System.out.println("  驱动版本: " + metaData.getDriverVersion());
            System.out.println("  连接URL: " + metaData.getURL());
            System.out.println("  用户名: " + metaData.getUserName());
        }
    }

    /**
     * 测试是否能查询表
     */
    @Test
    public void testQueryTables() throws Exception {
        try (Connection connection = dataSource.getConnection()) {
            DatabaseMetaData metaData = connection.getMetaData();
            
            // 获取voice_assistant数据库中的所有表
            ResultSet tables = metaData.getTables(
                    connection.getCatalog(),
                    null,
                    "%",
                    new String[]{"TABLE"}
            );
            
            System.out.println("\n✓ 数据库中的表:");
            int tableCount = 0;
            while (tables.next()) {
                String tableName = tables.getString("TABLE_NAME");
                System.out.println("  - " + tableName);
                tableCount++;
            }
            
            assertTrue(tableCount > 0, "Database should contain at least one table");
            System.out.println("  共计: " + tableCount + " 个表");
            
            tables.close();
        }
    }

    /**
     * 测试数据库是否可写入
     */
    @Test
    public void testDatabaseWritable() throws Exception {
        try (Connection connection = dataSource.getConnection()) {
            // 测试基本的SQL操作
            var statement = connection.createStatement();
            
            // 创建测试表
            String createTableSQL = "CREATE TEMPORARY TABLE test_connection (id INT PRIMARY KEY AUTO_INCREMENT, test_data VARCHAR(100))";
            statement.execute(createTableSQL);
            
            // 插入测试数据
            String insertSQL = "INSERT INTO test_connection (test_data) VALUES ('test_data')";
            int insertResult = statement.executeUpdate(insertSQL);
            assertTrue(insertResult > 0, "Should insert at least one record");
            
            // 查询测试数据
            var resultSet = statement.executeQuery("SELECT * FROM test_connection");
            assertTrue(resultSet.next(), "Should have at least one record");
            
            System.out.println("\n✓ 数据库读写测试通过");
            System.out.println("  测试数据: " + resultSet.getString("test_data"));
            
            statement.close();
        }
    }

    /**
     * 测试HikariCP连接池配置
     */
    @Test
    public void testConnectionPoolMetrics() throws Exception {
        System.out.println("\n✓ 连接池信息:");
        System.out.println("  数据源类型: " + dataSource.getClass().getSimpleName());
        
        if (dataSource.getClass().getSimpleName().contains("HikariDataSource")) {
            com.zaxxer.hikari.HikariDataSource hikariDataSource = (com.zaxxer.hikari.HikariDataSource) dataSource;
            System.out.println("  最大连接数: " + hikariDataSource.getMaximumPoolSize());
            System.out.println("  最小闲置连接: " + hikariDataSource.getMinimumIdle());
            System.out.println("  活跃连接数: " + hikariDataSource.getHikariPoolMXBean().getActiveConnections());
            System.out.println("  闲置连接数: " + hikariDataSource.getHikariPoolMXBean().getIdleConnections());
        }
    }
}
