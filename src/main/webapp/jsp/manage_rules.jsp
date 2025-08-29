<%@ page import="java.sql.*" %>
<%@ page import="java.util.*" %>
<%@ page session="true" %>
<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<html>
<head>
    <title>Manage Rules</title>
    <script src="<%= request.getContextPath() %>/js/rule_actions.js"></script>
    <style>
        body { font-family: Arial, sans-serif; margin: 20px; }
        table { border-collapse: collapse; width: 100%; margin-bottom: 20px; }
        th, td { border: 1px solid #ddd; padding: 8px; text-align: left; }
        th { background-color: #f2f2f2; }
        .form-container { margin-top: 20px; padding: 15px; border: 1px solid #ccc; }
        .hidden { display: none; }
        .btn { padding: 8px 15px; margin: 5px; cursor: pointer; }
        .btn-primary { background: purple; color: white; border: none; border-radius: 5px; }
        .btn-secondary { background: gray; color: white; border: none; border-radius: 5px; }
    </style>
    <script>
        function toggleAddForm() {
            document.getElementById("addForm").classList.toggle("hidden");
        }

        function addCondition() {
            let container = document.getElementById("conditionsContainer");
            let row = document.createElement("div");
            row.className = "condition-row";
            row.style.marginBottom = "10px";

            row.innerHTML = `
                <select name="conditionType[]" onchange="updateValueDropdown(this)">
                    <option value="action">Action</option>
                    <option value="priority">Priority</option>
                </select>

                <select name="conditionValue[]">
                    <option value="">-- Select Value --</option>
                </select>

                <select name="relation[]">
                    <option value="OR">OR</option>
                    <option value="AND">AND</option>
                </select>
            `;

            container.appendChild(row);
        }

        function updateValueDropdown(select) {
            let valueDropdown = select.nextElementSibling;
            valueDropdown.innerHTML = "";

            if (select.value === "action") {
                <% 
                    Connection con = null;
                    Statement st = null;
                    ResultSet rs = null;
                    List<String> actions = new ArrayList<>();
                    try {
                        con = DriverManager.getConnection("jdbc:mysql://localhost:3306/user_management", "root", "Mathu@27");
                        st = con.createStatement();
                        rs = st.executeQuery("SELECT DISTINCT action_name FROM actions");
                        while (rs.next()) {
                            actions.add(rs.getString("action_name"));
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                %>
                let actions = [<% for(int i=0;i<actions.size();i++){ %>"<%=actions.get(i)%>"<%= i < actions.size()-1 ? "," : "" %><% } %>];
                actions.forEach(val => {
                    let opt = document.createElement("option");
                    opt.value = val;
                    opt.text = val;
                    valueDropdown.appendChild(opt);
                });
            } else if (select.value === "priority") {
                <% 
                    rs = st.executeQuery("SELECT DISTINCT priority_name FROM priorities");
                    List<String> priorities = new ArrayList<>();
                    while (rs.next()) {
                        priorities.add(rs.getString("priority_name"));
                    }
                %>
                let priorities = [<% for(int i=0;i<priorities.size();i++){ %>"<%=priorities.get(i)%>"<%= i < priorities.size()-1 ? "," : "" %><% } %>];
                priorities.forEach(val => {
                    let opt = document.createElement("option");
                    opt.value = val;
                    opt.text = val;
                    valueDropdown.appendChild(opt);
                });
            }
        }
    </script>
</head>
<body>
    <h2>Manage Rules</h2>

<table id="rulesTable" border="1">
    <tr>
        <th>Order_Num</th>
        <th>Rule Name</th>
        <th>Actions</th>
        <th>Relation</th>
        <th>Priorities</th>
        <th>Approval</th>
        <th>Approver1</th>
        <th>Approver2</th>
        <th>Executor</th>
        <th>Action</th>
    </tr>
<%
    try {
        Class.forName("com.mysql.cj.jdbc.Driver");
        Connection con1 = DriverManager.getConnection(
            "jdbc:mysql://localhost:3306/user_management", "root", "Mathu@27");

        String query = "SELECT r.rule_id, r.rule_name, r.relation, r.order_no ,r.approval, " +
                       "u1.username AS approver1_name, " +
                       "u2.username AS approver2_name, " +
                       "u3.username AS executor_name " +
                       "FROM rules r " +
                       "LEFT JOIN users u1 ON r.approver1=u1.user_id " +
                       "LEFT JOIN users u2 ON r.approver2=u2.user_id " +
                       "LEFT JOIN users u3 ON r.executor=u3.user_id " +
                       "ORDER BY r.order_no ASC";

        Statement st1 = con1.createStatement();
        ResultSet rs1 = st1.executeQuery(query);

        while (rs1.next()) {
            int ruleId = rs1.getInt("rule_id");

            PreparedStatement psA = con1.prepareStatement(
                "SELECT a.action_id, a.action_name FROM rule_actions ra " +
                "JOIN actions a ON ra.action_id=a.action_id WHERE ra.rule_id=?");
            psA.setInt(1, ruleId);
            ResultSet rsA = psA.executeQuery();

            List<String> actions1 = new ArrayList<>();
            while (rsA.next()) {
                actions1.add(rsA.getInt("action_id") + ":" + rsA.getString("action_name"));
            }

            PreparedStatement psP = con1.prepareStatement(
                "SELECT p.priority_id, p.priority_name FROM rule_priorities rp " +
                "JOIN priorities p ON rp.priority_id=p.priority_id WHERE rp.rule_id=?");
            psP.setInt(1, ruleId);
            ResultSet rsP = psP.executeQuery();

            List<String> priorities1 = new ArrayList<>();
            while (rsP.next()) {
                priorities1.add(rsP.getInt("priority_id") + ":" + rsP.getString("priority_name"));
            }
            
            Statement stUsers = con1.createStatement();
            ResultSet rsUsers = stUsers.executeQuery("SELECT user_id, username FROM users");
            List<String[]> usersList = new ArrayList<>();
            while (rsUsers.next()) {
                usersList.add(new String[]{rsUsers.getString("user_id"), rsUsers.getString("username")});
            }

%>
    <tr id="ruleRow-<%=ruleId%>">
        <form action="<%= request.getContextPath() %>/RuleServlet" method="post">
            <input type="hidden" name="ruleId" value="<%=ruleId%>">

           <td>
    <span id="orderNo-<%=ruleId%>"><%= rs1.getInt("order_no") %></span>
    <input type="number" name="order_no" id="orderNoInput-<%=ruleId%>" 
           value="<%= rs1.getInt("order_no") %>" 
           style="display:none; width:60px;" min="1">
</td>

  <td><%= rs1.getString("rule_name") %></td>
         <td>
                <div id="actions-<%=ruleId%>">
                <% for (String act : actions1) { 
                       String[] parts = act.split(":"); %>
                    <span class="action-item" data-id="<%=parts[0]%>"><%= parts[1] %></span><br>
                <% } %>
                </div>
                <input type="hidden" name="actions" id="actionsInput-<%=ruleId%>">
            </td>

            
            <td>
                <span id="relation-<%=ruleId%>"><%= rs1.getString("relation") %></span>
                <input type="hidden" name="relation" id="relationInput-<%=ruleId%>" value="<%= rs1.getString("relation") %>">
            </td>

            
            <td>
                <div id="priorities-<%=ruleId%>">
                <% for (String pr : priorities1) { 
                       String[] parts = pr.split(":"); %>
                    <span class="priority-item" data-id="<%=parts[0]%>"><%= parts[1] %></span><br>
                <% } %>
                </div>
                <input type="hidden" name="priorities" id="prioritiesInput-<%=ruleId%>">
            </td>

          <td>
    <span id="approval-<%=ruleId%>"><%= rs1.getString("approval") %></span>
    <select name="approval" id="approvalSelect-<%=ruleId%>" style="display:none;">
        <option value="needed" <%= "needed".equals(rs1.getString("approval")) ? "selected" : "" %>>Needed</option>
        <option value="not needed" <%= "not needed".equals(rs1.getString("approval")) ? "selected" : "" %>>Not Needed</option>
    </select>
</td>
 
     <td> 
    <span id="approver1Name-<%=ruleId%>"><%= rs1.getString("approver1_name") %></span>
    <select name="approver1" id="approver1Select-<%=ruleId%>" style="display:none;">
        <% for (String[] u : usersList) { %>
            <option value="<%=u[0]%>" <%=u[1].equals(rs1.getString("approver1_name"))?"selected":""%>>
                <%=u[1]%>
            </option>
        <% } %>
    </select>
</td>

<td>
    <span id="approver2Name-<%=ruleId%>"><%= rs1.getString("approver2_name") %></span>
    <select name="approver2" id="approver2Select-<%=ruleId%>" style="display:none;">
        <% for (String[] u : usersList) { %>
            <option value="<%=u[0]%>" <%=u[1].equals(rs1.getString("approver2_name"))?"selected":""%>>
                <%=u[1]%>
            </option>
        <% } %>
    </select>
</td>

<td>
    <span id="executorName-<%=ruleId%>"><%= rs1.getString("executor_name") %></span>
    <select name="executor" id="executorSelect-<%=ruleId%>" style="display:none;">
        <% for (String[] u : usersList) { %>
            <option value="<%=u[0]%>" <%=u[1].equals(rs1.getString("executor_name"))?"selected":""%>>
                <%=u[1]%>
            </option>
        <% } %>
    </select>
</td>

   <td>
        <button type="button" onclick="enableEdit(<%=ruleId%>)" id="editBtn-<%=ruleId%>">Edit</button>
         <button type="submit" style="display:none;" id="saveBtn-<%=ruleId%>">Save</button>
  </form>
                <form action="<%= request.getContextPath() %>/DeleteRuleServlet" method="post" style="display:inline;">
                    <input type="hidden" name="ruleId" value="<%=ruleId%>">
                     <button type="submit" onclick="return confirm('Are you sure you want to delete this rule?');">Delete</button>
               </form>
    </td>
        
    </tr>
<%
        }
        con1.close();
    } catch(Exception e) {
        e.printStackTrace();
    }
%>
</table>



<%
    List<String> usernames = new ArrayList<>();
    try {
        Class.forName("com.mysql.cj.jdbc.Driver");
        Connection con2 = DriverManager.getConnection("jdbc:mysql://localhost:3306/user_management", "root", "Mathu@27");
        Statement st2 = con2.createStatement();
        ResultSet rs2 = st2.executeQuery("SELECT username FROM users");

        while (rs2.next()) {
            usernames.add(rs2.getString("username"));
        }
        con2.close();
    } catch (Exception e) {
        e.printStackTrace();
    }
%>
    <button class="btn btn-primary" onclick="toggleAddForm()">Add Rule</button>

    <div id="addForm" class="form-container hidden">
        <form action="<%= request.getContextPath() %>/ManageRulesServlet" method="post">
            <label>Rule Name:</label>
            <input type="text" name="rule_name" required><br><br>

            <div id="conditionsContainer">
                
                <div class="condition-row" style="margin-bottom:10px;">
                    <select name="conditionType[]" onchange="updateValueDropdown(this)">
                        <option value="action">Action</option>
                        <option value="priority">Priority</option>
                    </select>

                    <select name="conditionValue[]">
                        <option value="">-- Select Value --</option>
                    </select>

                    <select name="relation[]">
                        <option value="OR">OR</option>
                        <option value="AND">AND</option>
                    </select>
                </div>
            </div>

            <button type="button" class="btn btn-secondary" onclick="addCondition()">+ Add Condition</button><br><br>
            
            <label for="approval">Approval Required:</label>
<select name="approval" id="approval" required>
    <option value="needed">Needed</option>
    <option value="not needed">Not Needed</option>
</select>
            <br><br>
            
            <label for="orderNo">Order No:</label>
            <input type="number" name="orderNo" id="orderNo" min="1" placeholder="Rule Priority" />
            
            <br><br>
 
            <label>Approver1 Username:</label>
    <select name="approver1">
        <option value="">-- Select Approver1 --</option>
        <%
            for (String uname : usernames) {
        %>
            <option value="<%= uname %>"><%= uname %></option>
        <%
            }
        %>
    </select>
    <br><br>

    <label>Approver2 Username:</label>
    <select name="approver2">
        <option value="">-- Select Approver2 --</option>
        <%
            for (String uname : usernames) {
        %>
            <option value="<%= uname %>"><%= uname %></option>
        <%
            }
        %>
    </select>
    <br><br>

    <label>Executor Username:</label>
    <select name="executor">
        <option value="">-- Select Executor --</option>
        <%
            for (String uname : usernames) {
        %>
            <option value="<%= uname %>"><%= uname %></option>
        <%
            }
        %>
    </select>
    <br><br>


            <button type="submit" class="btn btn-primary">Save Rule</button>
        </form>
    </div>
</body>
</html>
