package com.example.UserManagement;

import jakarta.servlet.*;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.sql.*;

@WebServlet("/LoginServlet")
public class LoginServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    UserManager um = new UserManager();

    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String username = request.getParameter("username");
        String password = request.getParameter("password");

        try {
        	if (!um.validateWindowsUser(username, password)) {
                response.getWriter().println("Invalid User");
                return;
            }

         
            if (um.isWindowsAdmin(username, password)) {
                request.getSession().setAttribute("username", username);
                request.getSession().setAttribute("password", password);
                request.getSession().setAttribute("role", "sysadmin");
                response.sendRedirect(request.getContextPath() + "/jsp/sysadmin_dashboard.jsp");
                return;
            }
            Connection con = DBUtil.getConnection();
            PreparedStatement ps = con.prepareStatement("SELECT username FROM users WHERE username=?");
            ps.setString(1, username);
            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                request.getSession().setAttribute("username", username);
                response.sendRedirect(request.getContextPath() + "/jsp/users_dashboard.jsp");
            } else {
                response.getWriter().println("Non admin user");
            }

            con.close();
        } catch (Exception e) {
            e.printStackTrace();
            response.getWriter().println("Error: " + e.getMessage());
        }

    }
}
