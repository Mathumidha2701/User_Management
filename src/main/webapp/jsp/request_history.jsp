<%@ page import="java.sql.*" %>
<%@ page import="com.example.UserManagement.DBUtil" %>
<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="com.example.UserManagement.UserManager" %>
<html>
<head>
    <title>My Request History</title>
    <style>
    body {
        font-family: Arial, sans-serif;
        background: #f8f9fa;
        margin: 20px;
        color: #000;
    }
    h2 {
        text-align: center;
    }
    table {
        border-collapse: collapse;
        width: 100%;
        background: #fff;
        box-shadow: 0 2px 5px rgba(0,0,0,0.1);
    }
    th, td {
        border: 1px solid #000;
        padding: 10px;
        text-align: center;
    }
    th {
        background: #333; 
        color: #fff;      
    }
    tr:nth-child(even) {
        background: #f2f2f2; 
    }
</style>

</head>
<body>
    <h2>My Request History</h2>
    <table>
        <tr>
            <th>Request ID</th>
            <th>Requester</th>
            <th>Target User</th>
            <th>Action</th>
            <th>Priority</th>
            <th>Rule</th>
            <th>Approval</th>
            <th>Approver 1</th>
            <th>Approver 2</th>
            <th>Executor</th>
            <th>Status</th>
            <th>Expiry Time</th>
        </tr>

        <%
            String loggedInUser = (String) session.getAttribute("username");
        String password = (String) session.getAttribute("password");

                Connection con = null;
                PreparedStatement ps = null;
                ResultSet rs = null;

                try {
                    con = DBUtil.getConnection();
                    UserManager um=new UserManager();
                    if (um.isWindowsAdmin(loggedInUser,password)) {
                    	
                        String sql = "SELECT r.request_id, " + "u.username AS requester_name, " + "r.target_user, " + "a.action_name, " +
                                         "p.priority_name, " + "rl.rule_name, " +  "u1.username AS approver1, " +  "u2.username AS approver2, " +
                                         "u3.username AS executor, " +  "r.status, " + "r.approval, " +
                                         "r.expiry_time " +  "FROM requests r " +
                                         "LEFT JOIN users u ON r.requester_id = u.user_id " +
                                         "LEFT JOIN actions a ON r.action_id = a.action_id " +
                                         "LEFT JOIN priorities p ON r.priority_id = p.priority_id " +
                                         "LEFT JOIN rules rl ON r.rule_id = rl.rule_id " +
                                         "LEFT JOIN users u1 ON r.approver1_id = u1.user_id " +
                                         "LEFT JOIN users u2 ON r.approver2_id = u2.user_id " +
                                         "LEFT JOIN users u3 ON r.executor_id = u3.user_id " +
                                         "ORDER BY r.request_id";

                            ps = con.prepareStatement(sql);
                            rs = ps.executeQuery();
                    }
                    else{
                    	int requesterId = -1;
                        PreparedStatement psUser = con.prepareStatement("SELECT user_id FROM users WHERE username = ?");
                        psUser.setString(1, loggedInUser);
                        ResultSet rsUser = psUser.executeQuery();
                        if (rsUser.next()) {
                            requesterId = rsUser.getInt("user_id");
                        }
                        rsUser.close();
                        psUser.close();

                        String sql = "SELECT r.request_id, " + "u.username AS requester_name, " + "r.target_user, " + "a.action_name, " +
                                         "p.priority_name, " + "rl.rule_name, " +  "u1.username AS approver1, " +  "u2.username AS approver2, " +
                                         "u3.username AS executor, " +  "r.status, " + "r.approval, " +
                                         "r.expiry_time " +  "FROM requests r " +
                                         "LEFT JOIN users u ON r.requester_id = u.user_id " +
                                         "LEFT JOIN actions a ON r.action_id = a.action_id " +
                                         "LEFT JOIN priorities p ON r.priority_id = p.priority_id " +
                                         "LEFT JOIN rules rl ON r.rule_id = rl.rule_id " +
                                         "LEFT JOIN users u1 ON r.approver1_id = u1.user_id " +
                                         "LEFT JOIN users u2 ON r.approver2_id = u2.user_id " +
                                         "LEFT JOIN users u3 ON r.executor_id = u3.user_id " +
                                         "WHERE r.requester_id = ? " +
                                         "ORDER BY r.request_id";

                            ps = con.prepareStatement(sql);
                            ps.setInt(1, requesterId);
                            rs = ps.executeQuery();
                    }
                    

                        boolean hasData = false;
                        while (rs.next()) {
                            hasData = true;
        %>
        <tr>
            <td><%= rs.getInt("request_id") %></td>
            <td><%= rs.getString("requester_name") %></td>
            <td><%= rs.getString("target_user") %></td>
            <td><%= rs.getString("action_name") %></td>
            <td><%= rs.getString("priority_name") %></td>
            <td><%= rs.getString("rule_name") %></td>
            <td><%= rs.getString("approval") %></td>
            <td><%= rs.getString("approver1") != null ? rs.getString("approver1") : "-" %></td>
            <td><%= rs.getString("approver2") != null ? rs.getString("approver2") : "-" %></td>
            <td><%= rs.getString("executor") != null ? rs.getString("executor") : "-" %></td>
            <td><%= rs.getString("status") %></td>
            <td><%= rs.getTimestamp("expiry_time") %></td>
        </tr>
        <%
                        }
                        if (!hasData) {
                            out.println("<tr><td colspan='11'>No requests found for you.</td></tr>");
                        }
                    
                } catch (Exception e) {
                    e.printStackTrace();
                    out.println("<tr><td colspan='11'>Error fetching data.</td></tr>");
                } finally {
                    if (rs != null) try { rs.close(); } catch (Exception ignore) {}
                    if (ps != null) try { ps.close(); } catch (Exception ignore) {}
                    if (con != null) try { con.close(); } catch (Exception ignore) {}
                }
            
        %>
    </table>
</body>
</html>
