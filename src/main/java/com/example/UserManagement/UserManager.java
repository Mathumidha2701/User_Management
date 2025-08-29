package com.example.UserManagement;

import java.util.List;

public class UserManager {
    static { System.load("C:\\Users\\madhu-inc5582\\eclipse-workspace\\UserManagement\\src\\main\\webapp\\WEB-INF\\lib\\native\\UserManager.dll"); }
    public native boolean createUser(String username, String password);
    public native boolean deleteUser(String username);
    public native boolean updateUser(String username, String newPassword);
    public native boolean validateWindowsUser(String username, String password);
    public native boolean isWindowsAdmin(String username, String password);
    public native List<String> listAllUsers();
}