#!/usr/bin/env python3
# -*- coding: utf-8 -*-

import sys

try:
    import pymysql
    
    def connect_to_database():
        try:
            connection = pymysql.connect(
                host='127.0.0.1',
                port=3306,
                user='root',
                password='1937002022yY',
                database='voice_assistant'
            )
            
            print(f"✓ 成功连接到MySQL服务器")
            
            with connection.cursor() as cursor:
                cursor.execute("SELECT DATABASE();")
                record = cursor.fetchone()
                print(f"✓ 当前数据库: {record}")
                
                cursor.execute("SHOW TABLES;")
                tables = cursor.fetchall()
                print(f"\n✓ 数据库中的表:")
                for table in tables:
                    print(f"  - {table[0]}")
                
                if not tables:
                    print("  (数据库中暂无表)")
            
            connection.close()
            print("\n✓ 连接已关闭")
            return True
        
        except Exception as e:
            print(f"✗ 连接失败: {e}")
            return False
    
    connect_to_database()

except ImportError:
    print("✗ 未安装pymysql库")
    print("请运行: pip install pymysql")
    sys.exit(1)
