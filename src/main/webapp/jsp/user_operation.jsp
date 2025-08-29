<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="java.sql.*" %>
<%@ page import="java.util.*" %>

<%
    
    List<String[]> actions = new ArrayList<>();
    List<String[]> priorities = new ArrayList<>();

    try {
        Class.forName("com.mysql.cj.jdbc.Driver");
        Connection con = DriverManager.getConnection("jdbc:mysql://localhost:3306/user_management", "root", "Mathu@27");

        Statement st = con.createStatement();

        ResultSet rs1 = st.executeQuery("SELECT action_id, action_name FROM actions");
        while (rs1.next()) {
            actions.add(new String[]{rs1.getString("action_id"), rs1.getString("action_name")});
        }
        rs1.close();

   
        ResultSet rs2 = st.executeQuery("SELECT priority_id, priority_name FROM priorities");
        while (rs2.next()) {
            priorities.add(new String[]{rs2.getString("priority_id"), rs2.getString("priority_name")});
        }
        rs2.close();

        con.close();
    } catch (Exception e) {
        e.printStackTrace();
    }
%>

<!DOCTYPE html>
<html>
<head>
    <title>Local User Operations</title>
    <link rel="stylesheet" href="../css/style.css">
</head>
<body>
    <h2>Request User Operation</h2>

    <form action="<%= request.getContextPath() %>/UserOperationServlet" method="post">
        
        
        <label for="action">Action:</label>
        <select name="action_id" id="action" required>
            <option value="">-- Select Action --</option>
            <% for (String[] action : actions) { %>
                <option value="<%= action[0] %>"><%= action[1] %></option>
            <% } %>
        </select>
        <br><br>

        <label for="priority">Priority:</label>
        <select name="priority_id" id="priority" required>
            <option value="">-- Select Priority --</option>
            <% for (String[] priority : priorities) { %>
                <option value="<%= priority[0] %>"><%= priority[1] %></option>
            <% } %>
        </select>
        <br><br>

        
        <label for="username">Requester Username:</label>
        <input type="text" name="username" 
       value="<%= session.getAttribute("username") %>" 
       readonly />
        <br><br>

        <label for="target_user">Target User:</label>
        <input type="text" name="target_user" id="target_user" required>
        <br><br>

        <label for="fullname">Full Name:</label>
        <input type="text" name="fullname" id="fullname">
        <br><br>

        <label for="password">Password:</label>
        <input type="password" name="password" id="password">
        <br><br>

         <br><br>
       <label>Expiry Time (optional):</label>
       <input type="number" name="expiryValue" min="1" placeholder="Enter number"/>
        <select name="expiryUnit">
          <option value="">--Select Unit--</option>
          <option value="SECOND">Seconds</option>
          <option value="MINUTE">Minutes</option>
          <option value="HOUR">Hours</option>
          <option value="DAY">Days</option>
       </select>
        <br><br>

        <label for="newpassword">New Password:</label>
        <input type="password" name="newpassword" id="newpassword">
        <br><br>

        <button type="submit">Save</button>
        <button type="button" onclick="window.location.reload();">Cancel</button>
    </form>

    <p><a href="login.jsp">Logout</a></p>
</body>
</html>
