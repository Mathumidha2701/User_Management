<%@ page import="java.util.*" %>
<%@ page import="com.example.UserManagement.UserManager" %>
<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="java.sql.*" %>
<html>
<head>
    <title>Manage Users</title>
    <style>
        body { font-family: Arial, sans-serif; margin: 20px; }
.action-btn { margin: 10px; padding: 10px 20px; cursor: pointer; }
.user-list { margin-top: 20px; }
.user-item { margin: 8px 0; padding: 8px; border-bottom: 1px solid #ddd; display: flex; justify-content: space-between; align-items: center; width: 300px; }
.form-container { margin-top: 20px; padding: 15px; border: 1px solid #ccc; width: 300px; display: none; }
select, input { margin: 8px 0; padding: 5px; width: 100%; }
button { margin: 8px 0; padding: 5px 10px; width: auto; cursor: pointer; }

    </style>
    <script>
        function toggleSection(sectionId) {
            
            document.getElementById("userListSection").style.display = "none";
            document.getElementById("addUserSection").style.display = "none";
            document.getElementById(sectionId).style.display = "block";
        }
    </script>
</head>
<body>

    <h2>Manage Users</h2>
    <button class="action-btn" onclick="toggleSection('userListSection')">Users List</button>
    <button class="action-btn" onclick="toggleSection('addUserSection')">Add User</button>

   
    <div id="userListSection" class="user-list" style="display:none;">
        <h3>Existing Users</h3>
        <%
    List<String> dbUsers = new ArrayList<>();
    Connection conn = null;
    PreparedStatement ps = null;
    ResultSet rs = null;

    try {
        Class.forName("com.mysql.cj.jdbc.Driver");
        conn = DriverManager.getConnection("jdbc:mysql://localhost:3306/user_management", "root", "Mathu@27");

        ps = conn.prepareStatement("SELECT username FROM users");
        rs = ps.executeQuery();

        while (rs.next()) {
            dbUsers.add(rs.getString("username"));
        }
    } catch (Exception e) {
        e.printStackTrace();
    } finally {
        if (rs != null) try { rs.close(); } catch (Exception e) {}
        if (ps != null) try { ps.close(); } catch (Exception e) {}
        if (conn != null) try { conn.close(); } catch (Exception e) {}
    }

    for(String u : dbUsers) {
%>
        <div>
            <span><%= u %></span>
            <form action="<%= request.getContextPath() %>/ManageUsersServlet" method="post" style="display:inline;">
                <input type="hidden" name="username" value="<%= u %>" />
                <input type="hidden" name="actionType" value="delete" />
                <button type="submit">Delete</button>
            </form>
        </div>
<%
    }
%>

    </div>

    <div id="addUserSection" class="form-container">
        <h3>Add User</h3>
        <form action="<%= request.getContextPath() %>/ManageUsersServlet" method="post">
    <label>Select Local User:</label>
    <select name="username" required>
        <% 
            UserManager um = new UserManager();
            List<String> localUsers = um.listAllUsers(); 
            for(String lu : localUsers) {
        %>
                <option value="<%= lu %>"><%= lu %></option>
        <%
            }
        %>
    </select>
    <br><br>
    <input type="hidden" name="actionType" value="add"/>
    <button type="submit">Submit</button>
</form>

    </div>

</body>
</html>
