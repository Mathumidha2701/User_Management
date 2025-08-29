<%@ page import="java.sql.*" %>
<%@ page import="java.util.*" %>
<%
    String sysadminUsername = (String) session.getAttribute("username");
    if (sysadminUsername == null) {
        response.sendRedirect("login.jsp");
        return;
    }

    Connection con = null;
    PreparedStatement ps = null;
    ResultSet rs = null;

    List<Map<String, String>> requests = new ArrayList<>();

    try {
        Class.forName("com.mysql.cj.jdbc.Driver");
        con = DriverManager.getConnection("jdbc:mysql://localhost:3306/user_management", "root", "Mathu@27");

       
        String query = "SELECT r.request_id, u.username AS requester_name, r.target_user, " +
                       "a.action_name, p.priority_name, " +
                       "u1.username AS approver1_name, u2.username AS approver2_name " +
                       "FROM requests r " +
                       "JOIN users u ON r.requester_id = u.user_id " +
                       "JOIN actions a ON r.action_id = a.action_id " +
                       "JOIN priorities p ON r.priority_id = p.priority_id " +
                       "JOIN users u1 ON r.approver1_id = u1.user_id " +
                       "JOIN users u2 ON r.approver2_id = u2.user_id " +
                       "WHERE r.status='APPROVER2_APPROVED' " +
                       "ORDER BY r.created_at ASC";

        ps = con.prepareStatement(query);
        rs = ps.executeQuery();

        while (rs.next()) {
            Map<String, String> row = new HashMap<>();
            row.put("request_id", rs.getString("request_id"));
            row.put("requester_name", rs.getString("requester_name"));
            row.put("target_user", rs.getString("target_user"));
            row.put("action_name", rs.getString("action_name"));
            row.put("priority_name", rs.getString("priority_name"));
            row.put("approver1_name", rs.getString("approver1_name"));
            row.put("approver2_name", rs.getString("approver2_name"));
            requests.add(row);
        }

    } catch(Exception e) {
        e.printStackTrace();
    } finally {
        if (rs != null) try { rs.close(); } catch(Exception e) {}
        if (ps != null) try { ps.close(); } catch(Exception e) {}
        if (con != null) try { con.close(); } catch(Exception e) {}
    }
%>

<!DOCTYPE html>
<html>
<head>
    <title>SysAdmin Dashboard</title>
    <link rel="stylesheet" href="../css/style.css">
</head>
<body>
    <h2>Welcome, <%= sysadminUsername %> (SysAdmin)</h2>

    <p>
        <a href="manage_user.jsp"><button>Manage Users</button></a>
        <a href="manage_rules.jsp"><button>Manage Rules</button></a>
    </p>

    <h3>Requests Pending Execution</h3>

    <table border="1" cellpadding="8" cellspacing="0">
        <tr>
            <th>Request ID</th>
            <th>Requester</th>
            <th>Target User</th>
            <th>Action</th>
            <th>Priority</th>
            <th>Approver1</th>
            <th>Approver2</th>
            <th>Execute</th>
        </tr>
        <%
            if (requests.size() == 0) {
        %>
            <tr><td colspan="8">No requests ready for execution</td></tr>
        <%
            } else {
                for (Map<String, String> req : requests) {
        %>
            <tr>
                <td><%= req.get("request_id") %></td>
                <td><%= req.get("requester_name") %></td>
                <td><%= req.get("target_user") %></td>
                <td><%= req.get("action_name") %></td>
                <td><%= req.get("priority_name") %></td>
                <td><%= req.get("approver1_name") %></td>
                <td><%= req.get("approver2_name") %></td>
                <td>
                    <form action="<%= request.getContextPath() %>/SysAdminServlet" method="post">
                        <input type="hidden" name="request_id" value="<%= req.get("request_id") %>"/>
                        <input type="hidden" name="target_user" value="<%= req.get("target_user") %>"/>
                        <input type="hidden" name="action_name" value="<%= req.get("action_name") %>"/>
                        <input type="hidden" name="priority_name" value="<%= req.get("priority_name") %>"/>
                        <button type="submit">Execute</button>
                    </form>
                </td>
            </tr>
        <%
                }
            }
        %>
    </table>
    
    <br><br>
    <p><a href="request_history.jsp">Request History</a></p>
</body>
</html>
