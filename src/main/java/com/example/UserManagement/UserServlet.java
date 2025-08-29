package com.example.UserManagement;

import jakarta.servlet.*;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.*;
import java.sql.*;

@WebServlet("/UserServlet")
public class UserServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        String requestId = request.getParameter("request_id");
        String actionType = request.getParameter("actionType"); 

        Connection con = null;
        PreparedStatement ps = null;
        ResultSet rs = null;

        try {
        	con = DBUtil.getConnection();
            String statusQuery = "SELECT status FROM requests WHERE request_id=?";
            ps = con.prepareStatement(statusQuery);
            ps.setInt(1, Integer.parseInt(requestId));
            rs = ps.executeQuery();

            String currentStatus = null;
            if (rs.next()) {
                currentStatus = rs.getString("status");
            }
            rs.close(); ps.close();

            String newStatus = null;

            if ("ACCEPT".equals(actionType)) {
                if ("PENDING".equals(currentStatus)) {
                    newStatus = "APPROVER1_APPROVED";
                } else if ("APPROVER1_APPROVED".equals(currentStatus)) {
                    newStatus = "APPROVER2_APPROVED";
                }
            } else if ("REJECT".equals(actionType)) {
                newStatus = "FAILED"; 
            }
            if (newStatus != null) {
                ps = con.prepareStatement("UPDATE requests SET status=?, updated_at=NOW() WHERE request_id=?");
                ps.setString(1, newStatus);
                ps.setInt(2, Integer.parseInt(requestId));
                int updated = ps.executeUpdate();
                ps.close();
            }

            response.sendRedirect(request.getContextPath() + "/jsp/users_dashboard.jsp");

        } catch (Exception e) {
            e.printStackTrace();
            response.getWriter().println("Error updating request status");
        } finally {
            if (rs != null) try { rs.close(); } catch(Exception e) {}
            if (ps != null) try { ps.close(); } catch(Exception e) {}
            if (con != null) try { con.close(); } catch(Exception e) {}
        }
    }
}
