package com.example.UserManagement;

import java.sql.*;
import java.util.concurrent.*;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

@WebListener
public class ExpiryScheduler implements ServletContextListener {

    private static ScheduledExecutorService scheduler;

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        scheduler = Executors.newSingleThreadScheduledExecutor();
        scheduler.scheduleAtFixedRate(() -> {
            try (Connection con = DBUtil.getConnection();
                 PreparedStatement ps = con.prepareStatement(
                     "SELECT request_id, target_user FROM requests " +
                     "WHERE status='EXECUTED' AND expiry_time <= NOW()"
                 );
                 ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    int requestId = rs.getInt("request_id");
                    String username = rs.getString("target_user");

                    UserManager um = new UserManager();
                    boolean deleted = um.deleteUser(username);

                    if (deleted) {
                        try (PreparedStatement ps2 = con.prepareStatement(
                                "UPDATE requests SET status='EXPIRED' WHERE request_id=?")) {
                            ps2.setInt(1, requestId);
                            ps2.executeUpdate();
                        }
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }, 0, 1, TimeUnit.MINUTES);

        System.out.println("✅ ExpiryScheduler started.");
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        if (scheduler != null && !scheduler.isShutdown()) {
            scheduler.shutdown();
            System.out.println("🛑 ExpiryScheduler stopped.");
        }
    }
}
