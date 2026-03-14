package com.example.vaccination.model;

import com.google.firebase.firestore.PropertyName;

public class AdminData {


    @PropertyName("Account_Status")
    private String accountStatus;

    @PropertyName("Admin_ID")
    private String adminId;

    @PropertyName("Email")
    private String email;

    @PropertyName("Password")
    private String password;

    @PropertyName("Role")
    private String role;

    @PropertyName("phone_number")
    private String Phone_number;


    public AdminData() {
    }



    @PropertyName("Account_Status")
    public String getAccountStatus() {
        return accountStatus;
    }
    @PropertyName("Account_Status")
    public void setAccountStatus(String accountStatus) {
        this.accountStatus = accountStatus;
    }


    @PropertyName("phone_number")
    public String phone_number() {
        return Phone_number;
    }
    @PropertyName("phone_number")
    public void phone_number(String phone_number) {
        this.Phone_number = phone_number;
    }

    @PropertyName("Admin_ID")
    public String getAdminId() {
        return adminId;
    }
    @PropertyName("Admin_ID")
    public void setAdminId(String adminId) {
        this.adminId = adminId;
    }


    @PropertyName("Email")
    public String getEmail() {
        return email;
    }
    @PropertyName("Email")
    public void setEmail(String email) {
        this.email = email;
    }

    @PropertyName("Password")
    public String getPassword() {
        return password;
    }
    @PropertyName("Password")
    public void setPassword(String password) {
        this.password = password;
    }

    @PropertyName("Role")
    public String getRole() {
        return role;
    }
    @PropertyName("Role")
    public void setRole(String role) {
        this.role = role;
    }
}