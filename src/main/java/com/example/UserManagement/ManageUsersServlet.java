package com.example.UserManagement;

import jakarta.servlet.*;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.sql.*;

@WebServlet("/ManageUsersServlet")
public class ManageUsersServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    protected void doPost(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {

        String actionType = request.getParameter("actionType");
        
        String localuser = request.getParameter("username");
        String expiryValueStr = request.getParameter("expiryValue");
        String expiryUnit = request.getParameter("expiryUnit");

        Connection con = null;
        PreparedStatement ps = null;

        try {
            con = DBUtil.getConnection();

            if ("add".equals(actionType)) {
            	
            	String sql = "INSERT INTO users (username) VALUES (?)";
                ps = con.prepareStatement(sql);
                ps.setString(1, localuser);
                int rows = ps.executeUpdate();

            } else if ("delete".equals(actionType)) {
                String deleteSql = "DELETE FROM users WHERE username=?";
                ps = con.prepareStatement(deleteSql);
                ps.setString(1, localuser);
                ps.executeUpdate();
            }

            response.sendRedirect(request.getContextPath() + "/jsp/manage_user.jsp");

        } catch (Exception e) {
            e.printStackTrace();
            response.getWriter().println("Error: " + e.getMessage());
        } finally {
            try { if (ps != null) ps.close(); } catch (Exception e) {}
            try { if (con != null) con.close(); } catch (Exception e) {}
        }
    }
}
