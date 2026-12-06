import java.sql.*;
import java.io.*;

public class CreateVsaldos {
    public static void main(String[] args) throws Exception {
        String user = System.getenv("DB_USER");
        String password = System.getenv("DB_PASSWORD");
        
        if (user == null || password == null) {
            System.err.println("DB_USER or DB_PASSWORD not set!");
            return;
        }
        
        String url = "jdbc:mariadb://localhost:3307/mdjfin?useSSL=false&allowPublicKeyRetrieval=true";
        
        try (Connection conn = DriverManager.getConnection(url, user, password)) {
            String sql = new String(java.nio.file.Files.readAllBytes(
                java.nio.file.Paths.get("create_views.sql")));
            
            // Find the vsaldos statement (starts with CREATE ALGORITHM=UNDEFINED ... VIEW `vsaldos`)
            int start = sql.indexOf("VIEW `vsaldos`");
            if (start == -1) {
                start = sql.indexOf("VIEW `vsaldos`");
            }
            if (start == -1) {
                start = sql.indexOf("vsaldos");
            }
            // Find the CREATE before it
            int createStart = sql.lastIndexOf("CREATE ALGORITHM", start);
            if (createStart == -1) {
                createStart = sql.lastIndexOf("CREATE", start);
            }
            // Find the ending semicolon
            int end = sql.indexOf(";", start);
            if (end == -1) end = sql.length();
            
            String vsaldosSql = sql.substring(createStart, end + 1).trim();
            System.out.println("Executing vsaldos view creation...");
            System.out.println("Length: " + vsaldosSql.length());
            
            try (Statement st = conn.createStatement()) {
                st.execute(vsaldosSql);
                System.out.println("vsaldos created successfully!");
            } catch (SQLException e) {
                System.err.println("ERROR creating vsaldos: " + e.getMessage());
                e.printStackTrace();
            }
        }
    }
}