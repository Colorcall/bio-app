import java.sql.*;
import java.time.LocalDateTime;

/**
 * 外部数据源连接测试程序
 */
public class TestExternalSync {
    
    // 外部数据库连接信息
    private static final String EXTERNAL_URL = "jdbc:mysql://sjgjzrbhq.meotter.net:3306/water_monitoring?useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true";
    private static final String EXTERNAL_USERNAME = "monitor_user";
    private static final String EXTERNAL_PASSWORD = "monitor_pass";
    
    public static void main(String[] args) {
        System.out.println("=== 外部数据源连接测试 ===");
        
        // 测试外部数据库连接
        testExternalConnection();
        
        // 测试查询外部数据
        testQueryExternalData();
    }
    
    private static void testExternalConnection() {
        System.out.println("\n1. 测试外部数据库连接...");
        
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            Connection conn = DriverManager.getConnection(EXTERNAL_URL, EXTERNAL_USERNAME, EXTERNAL_PASSWORD);
            
            if (conn != null && !conn.isClosed()) {
                System.out.println("✅ 外部数据库连接成功！");
                
                // 获取数据库元信息
                DatabaseMetaData metaData = conn.getMetaData();
                System.out.println("数据库产品: " + metaData.getDatabaseProductName());
                System.out.println("数据库版本: " + metaData.getDatabaseProductVersion());
                
                conn.close();
            }
        } catch (Exception e) {
            System.out.println("❌ 外部数据库连接失败: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    private static void testQueryExternalData() {
        System.out.println("\n2. 测试查询外部数据...");
        
        try {
            Connection conn = DriverManager.getConnection(EXTERNAL_URL, EXTERNAL_USERNAME, EXTERNAL_PASSWORD);
            
            // 查询数据库中的表
            System.out.println("查询数据库表结构...");
            DatabaseMetaData metaData = conn.getMetaData();
            ResultSet tables = metaData.getTables(null, null, "%", new String[]{"TABLE"});
            
            System.out.println("数据库中的表:");
            while (tables.next()) {
                String tableName = tables.getString("TABLE_NAME");
                System.out.println("- " + tableName);
            }
            
            // 尝试查询水质监测数据表
            testQueryTable(conn, "water_quality_data");
            testQueryTable(conn, "hydrology_data");
            testQueryTable(conn, "monitoring_data");
            testQueryTable(conn, "water_monitor");
            
            conn.close();
            
        } catch (Exception e) {
            System.out.println("❌ 查询外部数据失败: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    private static void testQueryTable(Connection conn, String tableName) {
        try {
            String sql = "SELECT COUNT(*) as record_count FROM " + tableName + " LIMIT 1";
            PreparedStatement stmt = conn.prepareStatement(sql);
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                int count = rs.getInt("record_count");
                System.out.println("✅ 表 " + tableName + " 存在，记录数: " + count);
                
                // 查询表结构
                String descSql = "DESCRIBE " + tableName;
                PreparedStatement descStmt = conn.prepareStatement(descSql);
                ResultSet descRs = descStmt.executeQuery();
                
                System.out.println("表 " + tableName + " 的字段:");
                while (descRs.next()) {
                    String field = descRs.getString("Field");
                    String type = descRs.getString("Type");
                    System.out.println("  - " + field + " (" + type + ")");
                }
                
                descRs.close();
                descStmt.close();
            }
            
            rs.close();
            stmt.close();
            
        } catch (SQLException e) {
            System.out.println("⚠️ 表 " + tableName + " 不存在或查询失败: " + e.getMessage());
        }
    }
}
