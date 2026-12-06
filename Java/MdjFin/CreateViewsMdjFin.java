import java.sql.*;
import java.io.*;

public class CreateViewsMdjFin {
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
            
            // Split by semicolon and execute each statement
            String[] statements = sql.split(";");
            for (String stmt : statements) {
                stmt = stmt.trim();
                if (!stmt.isEmpty() && !stmt.startsWith("--")) {
                    try (Statement st = conn.createStatement()) {
                        st.execute(stmt);
                        System.out.println("OK: " + stmt.substring(0, Math.min(60, stmt.length())) + "...");
                    } catch (SQLException e) {
                        System.err.println("ERROR: " + e.getMessage());
                        System.err.println("Statement: " + stmt.substring(0, Math.min(100, stmt.length())));
                    }
                }
            }
            System.out.println("Done!");
        }
    }
}