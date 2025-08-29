<%@ page import="java.sql.*" %>
<%@ page import="java.util.*" %>
<%
    String loggedInUser = (String) session.getAttribute("username");
    if (loggedInUser == null) {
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

      
        ps = con.prepareStatement("SELECT user_id FROM users WHERE username=?");
        ps.setString(1, loggedInUser);
        rs = ps.executeQuery();

        int loggedInUserId = -1;
        if (rs.next()) {
            loggedInUserId = rs.getInt("user_id");
        }
        rs.close(); ps.close();

        if (loggedInUserId != -1) {
            
            String query = 
                "SELECT r.request_id, u.username AS requester_name, r.target_user, " +
                "a.action_name, p.priority_name, r.status " +
                "FROM requests r " +
                "JOIN users u ON r.requester_id = u.user_id " +
                "JOIN actions a ON r.action_id = a.action_id " +
                "JOIN priorities p ON r.priority_id = p.priority_id " +
                "WHERE (r.approver1_id=? AND r.status='PENDING') " +
                "   OR (r.approver2_id=? AND r.status='APPROVER1_APPROVED')";

            ps = con.prepareStatement(query);
            ps.setInt(1, loggedInUserId);
            ps.setInt(2, loggedInUserId);
            rs = ps.executeQuery();

            while (rs.next()) {
                Map<String, String> row = new HashMap<>();
                row.put("request_id", rs.getString("request_id"));
                row.put("requester_name", rs.getString("requester_name"));
                row.put("target_user", rs.getString("target_user"));
                row.put("action_name", rs.getString("action_name"));
                row.put("priority_name", rs.getString("priority_name"));
                row.put("status", rs.getString("status"));
                requests.add(row);
            }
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
    <title>User Dashboard</title>
    <link rel="stylesheet" href="../css/style.css">
</head>
<body>
    <h2>Welcome, <%= loggedInUser %>!</h2>
    <p><a href="user_operation.jsp">Create New Request</a></p>
    <h3>Your Approval Requests</h3>

    <table border="1" cellpadding="8" cellspacing="0">
        <tr>
            <th>Request ID</th>
            <th>Requester</th>
            <th>Target User</th>
            <th>Action</th>
            <th>Priority</th>
            <th>Status</th>
            <th>Action</th>
        </tr>
        <%
            if (requests.size() == 0) {
        %>
            <tr><td colspan="7">No pending requests for you</td></tr>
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
                <td><%= req.get("status") %></td>
                <td>
                   <form action="<%= request.getContextPath() %>/UserServlet" method="post">
                        <input type="hidden" name="request_id" value="<%= req.get("request_id") %>"/>
                        <input type="hidden" name="actionType" value="ACCEPT"/>
                        <button type="submit">Accept</button>
                    </form>
                    <form action="<%= request.getContextPath() %>/UserServlet" method="post">
                        <input type="hidden" name="request_id" value="<%= req.get("request_id") %>"/>
                        <input type="hidden" name="actionType" value="REJECT"/>
                        <button type="submit">Reject</button>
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
