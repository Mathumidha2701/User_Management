package com.example.UserManagement;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.*;

@WebServlet("/DeleteRuleServlet")
public class DeleteRuleServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String ruleIdStr = request.getParameter("ruleId");
        int ruleId = Integer.parseInt(ruleIdStr);
        Connection con = null;
        PreparedStatement ps1 = null, ps2 = null, ps3 = null, ps4=null;

        try {
            con = DBUtil.getConnection();

            PreparedStatement defaultRuleStmt = con.prepareStatement(
                "SELECT approver1, approver2, executor FROM rules WHERE rule_id=1"
            );
            ResultSet defaultRuleRs = defaultRuleStmt.executeQuery();

            int defaultApprover1 = 0, defaultApprover2 = 0, defaultExecutor = 0;
            if (defaultRuleRs.next()) {
                defaultApprover1 = defaultRuleRs.getInt("approver1");
                defaultApprover2 = defaultRuleRs.getInt("approver2");
                defaultExecutor = defaultRuleRs.getInt("executor");
                
            }
            defaultRuleRs.close();
            defaultRuleStmt.close();

            PreparedStatement reqCheck = con.prepareStatement(
        		    "SELECT request_id, status FROM requests WHERE rule_id=?");
        		reqCheck.setInt(1, ruleId);
        		ResultSet reqRs = reqCheck.executeQuery();

        		while (reqRs.next()) {
        		    int requestId = reqRs.getInt("request_id");
        		    String status = reqRs.getString("status");

        		    if ("PENDING".equalsIgnoreCase(status)) {
        		        PreparedStatement upd = con.prepareStatement(
        		            "UPDATE requests SET rule_id=1,approver1_id=?, approver2_id=?, executor_id=? WHERE request_id=?");
        		        upd.setInt(1, defaultApprover1);
        		        upd.setInt(2, defaultApprover2);
        		        upd.setInt(3, defaultExecutor);
        		        upd.setInt(4, requestId);
        		        upd.executeUpdate();
        		        upd.close();
        		    } else if ("APPROVER1_APPROVED".equalsIgnoreCase(status)) {
        		        PreparedStatement upd = con.prepareStatement(
        		            "UPDATE requests SET rule_id=1,approver2_id=?, executor_id=? WHERE request_id=?");
        		        upd.setInt(1, defaultApprover2);
        		        upd.setInt(2, defaultExecutor);
        		        upd.setInt(3, requestId);
        		        upd.executeUpdate();
        		        upd.close();
        		    } else if ("APPROVER2_APPROVED".equalsIgnoreCase(status)) {
        		        PreparedStatement upd = con.prepareStatement(
        		            "UPDATE requests SET rule_id=1,executor_id=? WHERE request_id=?");
        		        upd.setInt(1, defaultExecutor);
        		        upd.setInt(2, requestId);
        		        upd.executeUpdate();
        		        upd.close();
        		    }
        		}

        		reqRs.close();
        		reqCheck.close();
        		
        		int order_no=0;
                ps3 = con.prepareStatement("select order_no from rules WHERE rule_id=?");
                ps3.setInt(1, ruleId);
                ResultSet ps3_res = ps3.executeQuery();
                if(ps3_res.next()) {
                	order_no=ps3_res.getInt("order_no");
                }
                
            ps1 = con.prepareStatement("DELETE FROM rule_actions WHERE rule_id=?");
            ps1.setInt(1, ruleId);
            ps1.executeUpdate();

            ps2 = con.prepareStatement("DELETE FROM rule_priorities WHERE rule_id=?");
            ps2.setInt(1, ruleId);
            ps2.executeUpdate();
            
            
            ps4 = con.prepareStatement("DELETE FROM rules WHERE rule_id=?");
            ps4.setInt(1, ruleId);
            ps4.executeUpdate();

            PreparedStatement psShift = con.prepareStatement(
                    "UPDATE rules SET order_no = order_no - 1 WHERE order_no > ?"
                );
                psShift.setInt(1, order_no);
                psShift.executeUpdate();
                psShift.close();
            
            response.sendRedirect(request.getContextPath() + "/jsp/manage_rules.jsp");

        } catch (Exception e) {
            e.printStackTrace();
            response.getWriter().println("Error: " + e.getMessage());
        } finally {
            try { if (ps1 != null) ps1.close(); } catch (Exception e) {}
            try { if (ps2 != null) ps2.close(); } catch (Exception e) {}
            try { if (ps3 != null) ps3.close(); } catch (Exception e) {}
            try { if (con != null) con.close(); } catch (Exception e) {}
        }
    }
}
