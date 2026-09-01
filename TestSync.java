import java.sql.*;

public class TestSync {
    
    private static final String EXTERNAL_URL = "jdbc:mysql://sjgjzrbhq.meotter.net:3306/water_monitoring?useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true";
    private static final String EXTERNAL_USERNAME = "monitor_user";
    private static final String EXTERNAL_PASSWORD = "monitor_pass";
    
    public static void main(String[] args) {
        System.out.println("=== External Database Connection Test ===");
        
        testExternalConnection();
        testQueryExternalData();
    }
    
    private static void testExternalConnection() {
        System.out.println("\n1. Testing external database connection...");
        
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            Connection conn = DriverManager.getConnection(EXTERNAL_URL, EXTERNAL_USERNAME, EXTERNAL_PASSWORD);
            
            if (conn != null && !conn.isClosed()) {
                System.out.println("SUCCESS: External database connected!");
                
                DatabaseMetaData metaData = conn.getMetaData();
                System.out.println("Database Product: " + metaData.getDatabaseProductName());
                System.out.println("Database Version: " + metaData.getDatabaseProductVersion());
                
                conn.close();
            }
        } catch (Exception e) {
            System.out.println("FAILED: External database connection failed: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    private static void testQueryExternalData() {
        System.out.println("\n2. Testing query external data...");
        
        try {
            Connection conn = DriverManager.getConnection(EXTERNAL_URL, EXTERNAL_USERNAME, EXTERNAL_PASSWORD);
            
            System.out.println("Querying database tables...");
            DatabaseMetaData metaData = conn.getMetaData();
            ResultSet tables = metaData.getTables(null, null, "%", new String[]{"TABLE"});
            
            System.out.println("Tables in database:");
            while (tables.next()) {
                String tableName = tables.getString("TABLE_NAME");
                System.out.println("- " + tableName);
            }
            
            testQueryTable(conn, "water_quality_data");
            testQueryTable(conn, "hydrology_data");
            testQueryTable(conn, "monitoring_data");
            testQueryTable(conn, "water_monitor");
            
            conn.close();
            
        } catch (Exception e) {
            System.out.println("FAILED: Query external data failed: " + e.getMessage());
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
                System.out.println("SUCCESS: Table " + tableName + " exists, record count: " + count);
                
                String descSql = "DESCRIBE " + tableName;
                PreparedStatement descStmt = conn.prepareStatement(descSql);
                ResultSet descRs = descStmt.executeQuery();
                
                System.out.println("Fields in table " + tableName + ":");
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
            System.out.println("WARNING: Table " + tableName + " does not exist or query failed: " + e.getMessage());
        }
    }
}
