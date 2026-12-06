import java.sql.*;

public class DumpViews {
    public static void main(String[] args) throws Exception {
        String url = "jdbc:mysql://localhost:3306/jfin?serverTimezone=UTC";
        String user = "root";
        String password = System.getenv("DB_PASSWORD");
        
        if (password == null || password.isEmpty()) {
            System.err.println("DB_PASSWORD not set!");
            return;
        }
        
        try (Connection conn = DriverManager.getConnection(url, user, password)) {
            dumpView(conn, "view_mov");
        }
    }
    
    static void dumpView(Connection conn, String viewName) throws SQLException {
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SHOW CREATE VIEW " + viewName)) {
            if (rs.next()) {
                System.out.println("-- " + viewName);
                System.out.println(rs.getString(2) + ";");
                System.out.println();
            }
        }
    }
}
