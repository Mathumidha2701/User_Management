package com.example.UserManagement;

import jakarta.servlet.*;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.sql.*;
import java.util.*;

@WebServlet("/ManageRulesServlet")
public class ManageRulesServlet extends HttpServlet {
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        String ruleName = request.getParameter("rule_name");
        String approver1 = request.getParameter("approver1");
        String approver2 = request.getParameter("approver2");
        String executor = request.getParameter("executor");
        String approval = request.getParameter("approval");
        String orderNoStr = request.getParameter("orderNo");
        Integer orderNo = (orderNoStr == null || orderNoStr.trim().isEmpty()) ? null : Integer.parseInt(orderNoStr);

        String[] conditionTypes = request.getParameterValues("conditionType[]");
        String[] conditionValues = request.getParameterValues("conditionValue[]");
        String[] relations = request.getParameterValues("relation[]");

        List<String> actions = new ArrayList<>();
        List<String> priorities = new ArrayList<>();
        String factorRelation = "OR";
        for (int i = 0; i < conditionTypes.length; i++) {
            if ("action".equals(conditionTypes[i])) {
                actions.add(conditionValues[i]);
            } else if ("priority".equals(conditionTypes[i])) {
                priorities.add(conditionValues[i]);
            }
        }
        for (int i = 0; i < relations.length; i++) {
            if (i + 1 < conditionTypes.length) {
                String current = conditionTypes[i];
                String next = conditionTypes[i + 1];
                if (!current.equals(next)) {
                    factorRelation = relations[i];
                    break;
                }
            }
        }

        Connection con = null;
        PreparedStatement psRule = null;
        PreparedStatement psAction = null;
        PreparedStatement psPriority = null;

        try {
            con = DBUtil.getConnection();
            PreparedStatement psUser = con.prepareStatement("SELECT user_id FROM users WHERE username = ?");

            Integer approver1Id = null, approver2Id = null, executorId = null;

            psUser.setString(1, approver1);
            ResultSet rsUser = psUser.executeQuery();
            if (rsUser.next()) { approver1Id = rsUser.getInt("user_id"); }
            rsUser.close();

            psUser.setString(1, approver2);
            rsUser = psUser.executeQuery();
            if (rsUser.next()) { approver2Id = rsUser.getInt("user_id"); }
            rsUser.close();

            psUser.setString(1, executor);
            rsUser = psUser.executeQuery();
            if (rsUser.next()) { executorId = rsUser.getInt("user_id"); }
            rsUser.close();
            psUser.close();

            if (orderNo == null) {
                PreparedStatement psMax = con.prepareStatement("SELECT COALESCE(MAX(order_no),0) + 1 FROM rules");
                ResultSet rsMax = psMax.executeQuery();
                if (rsMax.next()) {
                    orderNo = rsMax.getInt(1);
                }
                rsMax.close();
                psMax.close();
            } else {
                PreparedStatement psShift = con.prepareStatement(
                    "UPDATE rules SET order_no = order_no + 1 WHERE order_no >= ? ORDER BY order_no DESC"
                );
                psShift.setInt(1, orderNo);
                psShift.executeUpdate();
                psShift.close();
            }

            psRule = con.prepareStatement(
                "INSERT INTO rules (rule_name, relation, approval, approver1, approver2, executor, order_no) VALUES (?, ?, ?, ?, ?, ?, ?)",
                Statement.RETURN_GENERATED_KEYS
            );
            psRule.setString(1, ruleName);
            psRule.setString(2, factorRelation);
            psRule.setString(3, approval);
            if (approver1Id != null) psRule.setInt(4, approver1Id);
            else psRule.setNull(4, java.sql.Types.INTEGER);

            if (approver2Id != null) psRule.setInt(5, approver2Id);
            else psRule.setNull(5, java.sql.Types.INTEGER);

            if (executorId != null) psRule.setInt(6, executorId);
            else psRule.setNull(6, java.sql.Types.INTEGER);

            psRule.setInt(7, orderNo);
            psRule.executeUpdate();
            ResultSet rs = psRule.getGeneratedKeys();
            int ruleId = 0;
            if (rs.next()) {
                ruleId = rs.getInt(1);
            }

            psAction = con.prepareStatement("SELECT action_id FROM actions WHERE action_name = ?");
            PreparedStatement psInsertAction = con.prepareStatement("INSERT INTO rule_actions (rule_id, action_id) VALUES (?, ?)");
            for (String action : actions) {
                psAction.setString(1, action);
                ResultSet rsAction = psAction.executeQuery();
                if (rsAction.next()) {
                    int actionId = rsAction.getInt("action_id");
                    psInsertAction.setInt(1, ruleId);
                    psInsertAction.setInt(2, actionId);
                    psInsertAction.executeUpdate();
                }
                rsAction.close();
            }
            psAction.close();
            psInsertAction.close();

            psPriority = con.prepareStatement("SELECT priority_id FROM priorities WHERE priority_name = ?");
            PreparedStatement psInsertPriority = con.prepareStatement("INSERT INTO rule_priorities (rule_id, priority_id) VALUES (?, ?)");
            for (String priority : priorities) {
                psPriority.setString(1, priority);
                ResultSet rsPriority = psPriority.executeQuery();
                if (rsPriority.next()) {
                    int priorityId = rsPriority.getInt("priority_id");
                    psInsertPriority.setInt(1, ruleId);
                    psInsertPriority.setInt(2, priorityId);
                    psInsertPriority.executeUpdate();
                }
                rsPriority.close();
            }
            psPriority.close();
            psInsertPriority.close();

            if (orderNoStr != null && !orderNoStr.trim().isEmpty()) {
                PreparedStatement psReq = con.prepareStatement(
                    "SELECT r.request_id, r.rule_id, r.status, r.action_id, r.priority_id, ru.order_no " +
                    "FROM requests r " +
                    "JOIN rules ru ON r.rule_id = ru.rule_id"
                );
                ResultSet rsReq = psReq.executeQuery();

                Set<Integer> newRuleActions = new HashSet<>();
                PreparedStatement psNewActions = con.prepareStatement("SELECT action_id FROM rule_actions WHERE rule_id=?");
                psNewActions.setInt(1, ruleId);
                ResultSet rsNA = psNewActions.executeQuery();
                while (rsNA.next()) { newRuleActions.add(rsNA.getInt("action_id")); }
                rsNA.close(); psNewActions.close();

                Set<Integer> newRulePriorities = new HashSet<>();
                PreparedStatement psNewPriorities = con.prepareStatement("SELECT priority_id FROM rule_priorities WHERE rule_id=?");
                psNewPriorities.setInt(1, ruleId);
                ResultSet rsNP = psNewPriorities.executeQuery();
                while (rsNP.next()) { newRulePriorities.add(rsNP.getInt("priority_id")); }
                rsNP.close(); psNewPriorities.close();

                while (rsReq.next()) {
                    int reqId = rsReq.getInt("request_id");
                    int currentRuleId = rsReq.getInt("rule_id");
                    int currentOrder = rsReq.getInt("order_no");
                    int reqAction = rsReq.getInt("action_id");
                    int reqPriority = rsReq.getInt("priority_id");
                    String status = rsReq.getString("status");
                    
                    boolean check=false;
                    if(factorRelation.equalsIgnoreCase("AND")) {
                    	if (newRuleActions.contains(reqAction) && newRulePriorities.contains(reqPriority)) {check=true;}
                    }
                    else {
                    	if (newRuleActions.contains(reqAction) || newRulePriorities.contains(reqPriority)) {check=true;}
                    }

                    if (check) {
                        if (currentOrder > orderNo) {
                            if ("PENDING".equalsIgnoreCase(status)) {
                                PreparedStatement upd = con.prepareStatement(
                                    "UPDATE requests SET rule_id=?, approver1_id=?, approver2_id=?, executor_id=? WHERE request_id=?"
                                );
                                upd.setInt(1, ruleId);
                                upd.setObject(2, approver1Id, Types.INTEGER);
                                upd.setObject(3, approver2Id, Types.INTEGER);
                                upd.setObject(4, executorId, Types.INTEGER);
                                upd.setInt(5, reqId);
                                upd.executeUpdate();
                                upd.close();
                            } else if ("APPROVER1_APPROVED".equalsIgnoreCase(status)) {
                                PreparedStatement upd = con.prepareStatement(
                                    "UPDATE requests SET rule_id=?, approver2_id=?, executor_id=? WHERE request_id=?"
                                );
                                upd.setInt(1, ruleId);
                                upd.setObject(2, approver2Id, Types.INTEGER);
                                upd.setObject(3, executorId, Types.INTEGER);
                                upd.setInt(4, reqId);
                                upd.executeUpdate();
                                upd.close();
                            } else if ("APPROVER2_APPROVED".equalsIgnoreCase(status)) {
                                PreparedStatement upd = con.prepareStatement(
                                    "UPDATE requests SET rule_id=?, executor_id=? WHERE request_id=?"
                                );
                                upd.setInt(1, ruleId);
                                upd.setObject(2, executorId, Types.INTEGER);
                                upd.setInt(3, reqId);
                                upd.executeUpdate();
                                upd.close();
                            }
                        }
                    }
                }
                rsReq.close();
                psReq.close();
            }

            response.sendRedirect(request.getContextPath() + "/jsp/manage_rules.jsp");

        } catch (Exception e) {
            e.printStackTrace();
            response.getWriter().println("Error: " + e.getMessage());
        } finally {
            try { if (psRule != null) psRule.close(); } catch (Exception e) {}
            try { if (psAction != null) psAction.close(); } catch (Exception e) {}
            try { if (psPriority != null) psPriority.close(); } catch (Exception e) {}
            try { if (con != null) con.close(); } catch (Exception e) {}
        }
    }
}
