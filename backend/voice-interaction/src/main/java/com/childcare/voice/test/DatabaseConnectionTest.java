package com.childcare.voice.test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import javax.sql.DataSource;
import java.sql.Connection;

/**
 * 数据库连接测试类
 */
@Component
public class DatabaseConnectionTest {

    @Autowired
    private DataSource dataSource;

    public void testConnection() {
        try {
            Connection connection = dataSource.getConnection();
            if (connection != null && !connection.isClosed()) {
                System.out.println("✓ 数据库连接成功！");
                System.out.println("✓ 连接URL: " + connection.getMetaData().getURL());
                System.out.println("✓ 数据库用户: " + connection.getMetaData().getUserName());
                connection.close();
            }
        } catch (Exception e) {
            System.err.println("✗ 数据库连接失败: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
