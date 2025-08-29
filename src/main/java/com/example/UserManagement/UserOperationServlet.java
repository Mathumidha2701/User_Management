package com.example.UserManagement;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.*;

@WebServlet("/UserOperationServlet")
public class UserOperationServlet extends HttpServlet {

	protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
	    response.setContentType("text/html;charset=UTF-8");

	    String targetUser = request.getParameter("target_user");
	    String fullname = request.getParameter("fullname");
	    String password = request.getParameter("password");
	    String newPassword = request.getParameter("newPassword");
	    int actionId = Integer.parseInt(request.getParameter("action_id"));
	    int priorityId = Integer.parseInt(request.getParameter("priority_id"));
	    String username = request.getParameter("username");
	    String expiryValueStr = request.getParameter("expiryValue");
        String expiryUnit = null;
        expiryUnit=request.getParameter("expiryUnit");

        Integer expiryValue = null;
        if (expiryValueStr != null && !expiryValueStr.isEmpty()) {
            expiryValue = Integer.parseInt(expiryValueStr);
        }
	    int requesterId = -1;
	    try (Connection con = DBUtil.getConnection()) {

	        PreparedStatement ps = con.prepareStatement("SELECT user_id FROM users WHERE username = ?");
	        ps.setString(1, username);
	        ResultSet rs = ps.executeQuery();

	        if (rs.next()) {
	            requesterId = rs.getInt("user_id");
	        } else {
	            response.sendRedirect("login.jsp");
	            return;
	        }

	    } catch (Exception e) {
	        e.printStackTrace();
	        throw new ServletException(e);
	    }

	    try (PrintWriter out = response.getWriter()) {
	        try (Connection con = DriverManager.getConnection(
	                "jdbc:mysql://localhost:3306/user_management", "root", "Mathu@27")) {
	            String sql = "SELECT r.rule_id, r.relation, r.approver1, r.approver2, r.executor, r.approval " +
	                         "FROM rules r " +
	                         "LEFT JOIN rule_actions ra ON r.rule_id = ra.rule_id " +
	                         "LEFT JOIN rule_priorities rp ON r.rule_id = rp.rule_id " +
	                         "WHERE ( (r.relation='AND' AND ra.action_id=? AND rp.priority_id=?) " +
	                         "     OR (r.relation='OR' AND (ra.action_id=? OR rp.priority_id=?)) ) " +
	                         "ORDER BY r.order_no ASC LIMIT 1";

	            String approval = "needed"; 
	            int ruleId = 1;
	            Integer approver1 = null, approver2 = null, executor = null;

	            try (PreparedStatement ps = con.prepareStatement(sql)) {
	                ps.setInt(1, actionId);
	                ps.setInt(2, priorityId);
	                ps.setInt(3, actionId);
	                ps.setInt(4, priorityId);

	                ResultSet rs = ps.executeQuery();
	                if (rs.next()) {
	                    ruleId = rs.getInt("rule_id");
	                    approver1 = (rs.getObject("approver1") != null) ? rs.getInt("approver1") : null;
	                    approver2 = (rs.getObject("approver2") != null) ? rs.getInt("approver2") : null;
	                    executor  = (rs.getObject("executor")  != null) ? rs.getInt("executor")  : null;
	                    approval  = rs.getString("approval");
	                }  
	            }
	            if (ruleId == 1) {
	                String overrideSql = "SELECT approver1, approver2, executor FROM rules WHERE rule_id = 1";
	                try (PreparedStatement ps2 = con.prepareStatement(overrideSql);
	                     ResultSet rs2 = ps2.executeQuery()) {
	                    if (rs2.next()) {
	                        approver1 = (rs2.getObject("approver1") != null) ? rs2.getInt("approver1") : null;
	                        approver2 = (rs2.getObject("approver2") != null) ? rs2.getInt("approver2") : null;
	                        executor  = (rs2.getObject("executor")  != null) ? rs2.getInt("executor")  : null;
	                    }
	                }
	            }
	            
	            String status = "PENDING";
	            boolean success = false;
	            if ("not needed".equalsIgnoreCase(approval)) {
	                UserManager um = new UserManager();
	             
	                if (actionId == 1) {
	                    success = um.createUser(targetUser, password);
	                } else if (actionId == 2) {
	                    success = um.deleteUser(targetUser);
	                } else if (actionId == 3) {
	                    success = um.updateUser(targetUser, newPassword);
	                }
	                status = success ? "EXECUTED" : "FAILED";
	                approver1 = approver2 = executor = null;
	            }

	            String insertSql = "INSERT INTO requests " +
	                    "(requester_id, target_user, fullname, password, new_password, " +
	                    " action_id, priority_id, rule_id, approval, approver1_id, approver2_id, executor_id, status, expiry_value, expiry_unit) " +
	                    "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?,?)";

	            try (PreparedStatement psInsert = con.prepareStatement(insertSql)) {
	                psInsert.setInt(1, requesterId);
	                psInsert.setString(2, targetUser);
	                psInsert.setString(3, fullname);
	                psInsert.setString(4, password);
	                psInsert.setString(5, newPassword);
	                psInsert.setInt(6, actionId);
	                psInsert.setInt(7, priorityId);
	                psInsert.setInt(8, ruleId);
	                psInsert.setString(9, approval);

	                if (approver1 != null) psInsert.setInt(10, approver1); else psInsert.setNull(10, Types.INTEGER);
	                if (approver2 != null) psInsert.setInt(11, approver2); else psInsert.setNull(11, Types.INTEGER);
	                if (executor  != null) psInsert.setInt(12, executor);  else psInsert.setNull(12, Types.INTEGER);

	                psInsert.setString(13, status);
	                if (expiryValue != null) psInsert.setInt(14, expiryValue); 
	            	else psInsert.setNull(14, java.sql.Types.INTEGER);
	                psInsert.setString(15, expiryUnit);
	                        
	                int rows = psInsert.executeUpdate();
	                if (rows > 0) {
	                	if("PENDING".equalsIgnoreCase(status)) {
	                		out.println("<h4>Request sent successfully!</h4>");
	                	}else {
	                		out.println("<h4>Request executed immediately!</h4>");
	                	}
	                } else {
	                    out.println("<h4>Failed to insert request.</h4>");
	                }
	                
	            }
	        }
	    } catch (Exception e) {
	        e.printStackTrace();
	        throw new ServletException("Error in UserOperationServlet", e);
	    }
	}

}
