package com.example.UserManagement;

import jakarta.servlet.*;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.sql.*;

@WebServlet("/SysAdminServlet")
public class SysAdminServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    protected void doPost(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {

        int requestId = Integer.parseInt(request.getParameter("request_id"));
        String sysadminUsername = (String) request.getSession().getAttribute("username");

        boolean success = false;

        Connection con = null;
        PreparedStatement ps = null;
        ResultSet rs = null;

        try {
            con = DBUtil.getConnection(); 
            String fetchReq = "SELECT r.target_user, a.action_name, r.password, r.new_password, expiry_value, expiry_unit " +
                              "FROM requests r " +
                              "JOIN actions a ON r.action_id = a.action_id " +
                              "WHERE r.request_id=?";
            ps = con.prepareStatement(fetchReq);
            ps.setInt(1, requestId);
            rs = ps.executeQuery();

            String targetUser = null, actionName = null, password = null, newPassword = null;
            Integer expiryValue=null;
            String expiryUnit=null;

            if (rs.next()) {
                targetUser = rs.getString("target_user");
                actionName = rs.getString("action_name").toLowerCase();
                password = rs.getString("password");
                newPassword = rs.getString("new_password");
                expiryValue = rs.getInt("expiry_value");
                expiryUnit = rs.getString("expiry_unit");
            }
            rs.close();
            ps.close();

           
            UserManager um = new UserManager();
            if ("create".equals(actionName)) {
                success = um.createUser(targetUser, password);
            } else if ("delete".equals(actionName)) {
                success = um.deleteUser(targetUser);
            } else if ("change_password".equals(actionName)) {
                success = um.updateUser(targetUser, newPassword);
            }
           
            String updateSql;
            int updated=0;
            if (actionName.equals("create") && success 
            	    && expiryValue != null && expiryValue > 0 
            	    && expiryUnit != null && !expiryUnit.isEmpty()) {
            	    
            	    String sql = "UPDATE requests SET status=?, expiry_time=DATE_ADD(NOW(), INTERVAL ? " + expiryUnit.toUpperCase() + "), executor_id=(SELECT user_id FROM users WHERE username=?), updated_at=NOW() WHERE request_id=?";
            	    try (PreparedStatement ps1 = con.prepareStatement(sql)) {
            	        ps1.setString(1, "EXECUTED");
            	        ps1.setInt(2, expiryValue);
            	        ps1.setString(3, sysadminUsername);
            	        ps1.setInt(4, requestId);
            	        updated=ps1.executeUpdate();
            	    }
            	} else {
            	    String sql = "UPDATE requests SET status=?, executor_id=(SELECT user_id FROM users WHERE username=?), updated_at=NOW() WHERE request_id=?";
            	    try (PreparedStatement ps1 = con.prepareStatement(sql)) {
            	        ps1.setString(1, success ? "EXECUTED" : "FAILED");
            	        ps1.setString(2, sysadminUsername);
            	        ps1.setInt(3, requestId);
            	        updated=ps1.executeUpdate();
            	    }
            	}
           
            if (updated > 0) {
                response.sendRedirect(request.getContextPath() + "/jsp/sysadmin_dashboard.jsp");
            } else {
                response.getWriter().println("Failed to update request status.");
            }

        } catch (Exception e) {
            e.printStackTrace();
            response.getWriter().println("Error: " + e.getMessage());
        } finally {
            try { if (rs != null) rs.close(); } catch(Exception e) {}
            try { if (ps != null) ps.close(); } catch(Exception e) {}
            try { if (con != null) con.close(); } catch(Exception e) {}
        }
    }
}
