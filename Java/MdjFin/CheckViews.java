import java.sql.*;

public class CheckViews {
    public static void main(String[] args) throws Exception {
        String user = System.getenv("DB_USER");
        String password = System.getenv("DB_PASSWORD");
        String url = "jdbc:mariadb://localhost:3307/mdjfin?useSSL=false&allowPublicKeyRetrieval=true";
        
        try (Connection conn = DriverManager.getConnection(url, user, password)) {
            checkView(conn, "view_mov");
            checkView(conn, "view_movimento");
            checkView(conn, "vsaldos");
        }
    }
    
    static void checkView(Connection conn, String viewName) throws SQLException {
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SHOW CREATE VIEW " + viewName)) {
            if (rs.next()) {
                System.out.println(viewName + " EXISTS");
            }
        } catch (SQLException e) {
            System.out.println(viewName + " MISSING: " + e.getMessage());
        }
    }
}
