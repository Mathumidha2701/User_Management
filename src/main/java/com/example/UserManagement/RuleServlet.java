package com.example.UserManagement;

import jakarta.servlet.*;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.*;
import java.sql.*;

@WebServlet("/RuleServlet")
public class RuleServlet extends HttpServlet {
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException {
        int ruleId = Integer.parseInt(req.getParameter("ruleId"));
        String relation = req.getParameter("relation");
        String actions = req.getParameter("actions");       
        String priorities = req.getParameter("priorities"); 
        String approver1 = req.getParameter("approver1");
        String approver2 = req.getParameter("approver2");
        String executor  = req.getParameter("executor");
  
        try (Connection con = DBUtil.getConnection()) {

           
        	PreparedStatement ps1 = con.prepareStatement(
        		    "UPDATE rules SET relation=?, approver1=?, approver2=?, executor=? WHERE rule_id=?");
        		ps1.setString(1, relation);
        		ps1.setString(2, approver1);
        		ps1.setString(3, approver2);
        		ps1.setString(4, executor);
        		ps1.setInt(5, ruleId);
        		ps1.executeUpdate();

        		
        		PreparedStatement reqCheck = con.prepareStatement(
        		    "SELECT request_id, status FROM requests WHERE rule_id=?");
        		reqCheck.setInt(1, ruleId);
        		ResultSet reqRs = reqCheck.executeQuery();

        		while (reqRs.next()) {
        		    int requestId = reqRs.getInt("request_id");
        		    String status = reqRs.getString("status");

        		    if ("PENDING".equalsIgnoreCase(status)) {
        		        PreparedStatement upd = con.prepareStatement(
        		            "UPDATE requests SET approver1_id=?, approver2_id=?, executor_id=? WHERE request_id=?");
        		        upd.setString(1, approver1);
        		        upd.setString(2, approver2);
        		        upd.setString(3, executor);
        		        upd.setInt(4, requestId);
        		        upd.executeUpdate();
        		        upd.close();
        		    } else if ("APPROVER1_APPROVED".equalsIgnoreCase(status)) {
        		        PreparedStatement upd = con.prepareStatement(
        		            "UPDATE requests SET approver2_id=?, executor_id=? WHERE request_id=?");
        		        upd.setString(1, approver2);
        		        upd.setString(2, executor);
        		        upd.setInt(3, requestId);
        		        upd.executeUpdate();
        		        upd.close();
        		    } else if ("APPROVER2_APPROVED".equalsIgnoreCase(status)) {
        		        PreparedStatement upd = con.prepareStatement(
        		            "UPDATE requests SET executor_id=? WHERE request_id=?");
        		        upd.setString(1, executor);
        		        upd.setInt(2, requestId);
        		        upd.executeUpdate();
        		        upd.close();
        		    }
        		}

        		reqRs.close();
        		reqCheck.close();
	
        		
        	
        	
            PreparedStatement ps2 = con.prepareStatement("DELETE FROM rule_actions WHERE rule_id=?");
            ps2.setInt(1, ruleId);
            ps2.executeUpdate();
            if (actions != null && !actions.isEmpty()) {
                for (String actId : actions.split(",")) {
                    PreparedStatement ins = con.prepareStatement("INSERT INTO rule_actions(rule_id, action_id) VALUES (?, ?)");
                    ins.setInt(1, ruleId);
                    ins.setInt(2, Integer.parseInt(actId));
                    ins.executeUpdate();
                }
            }

       
            PreparedStatement ps3 = con.prepareStatement("DELETE FROM rule_priorities WHERE rule_id=?");
            ps3.setInt(1, ruleId);
            ps3.executeUpdate();
            if (priorities != null && !priorities.isEmpty()) {
                for (String prId : priorities.split(",")) {
                    PreparedStatement ins = con.prepareStatement("INSERT INTO rule_priorities(rule_id, priority_id) VALUES (?, ?)");
                    ins.setInt(1, ruleId);
                    ins.setInt(2, Integer.parseInt(prId));
                    ins.executeUpdate();
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        res.sendRedirect(req.getContextPath() + "/jsp/manage_rules.jsp");
    }
}
