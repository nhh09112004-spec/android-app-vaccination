package com.example.vaccination.model;

import com.google.firebase.firestore.PropertyName;
import java.util.Date;
import java.io.Serializable;
import com.google.firebase.firestore.DocumentId;

public class Citizen implements Serializable {
    @DocumentId
    private String documentId;

    @PropertyName("Account_Status")
    private String accountStatus;

    @PropertyName("Address")
    private String address;

    @PropertyName("CitizenID")
    private String citizenId;

    @PropertyName("Date_of_birth")
    private Date dateOfBirth;

    @PropertyName("Email")
    private String email;

    @PropertyName("Gender")
    private String gender;

    @PropertyName("Name")
    private String name;

    @PropertyName("Password")
    private String password;

    @PropertyName("Phone_Number")
    private String phoneNumber;

    @PropertyName("Role")
    private String role;


    public Citizen() {}

    public String getDocumentId() {
        return documentId;
    }

    public void setDocumentId(String documentId) {
        this.documentId = documentId;
    }

    @PropertyName("Account_Status")
    public String getAccountStatus() {
        return accountStatus;
    }

    @PropertyName("Account_Status")
    public void setAccountStatus(String accountStatus) {
        this.accountStatus = accountStatus;
    }

    @PropertyName("Address")
    public String getAddress() {
        return address;
    }

    @PropertyName("Address")
    public void setAddress(String address) {
        this.address = address;
    }

    @PropertyName("CitizenID")
    public String getCitizenId() {
        return citizenId;
    }

    @PropertyName("CitizenID")
    public void setCitizenId(String citizenId) {
        this.citizenId = citizenId;
    }

    @PropertyName("Date_of_birth")
    public Date getDateOfBirth() {
        return dateOfBirth;
    }

    @PropertyName("Date_of_birth")
    public void setDateOfBirth(Date dateOfBirth) {
        this.dateOfBirth = dateOfBirth;
    }

    @PropertyName("Email")
    public String getEmail() {
        return email;
    }

    @PropertyName("Email")
    public void setEmail(String email) {
        this.email = email;
    }

    @PropertyName("Gender")
    public String getGender() {
        return gender;
    }

    @PropertyName("Gender")
    public void setGender(String gender) {
        this.gender = gender;
    }

    @PropertyName("Name")
    public String getName() {
        return name;
    }

    @PropertyName("Name")
    public void setName(String name) {
        this.name = name;
    }

    @PropertyName("Password")
    public String getPassword() {
        return password;
    }

    @PropertyName("Password")
    public void setPassword(String password) {
        this.password = password;
    }

    @PropertyName("Phone_Number")
    public String getPhoneNumber() {
        return phoneNumber;
    }

    @PropertyName("Phone_Number")
    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    @PropertyName("Role")
    public String getRole() {
        return role;
    }

    @PropertyName("Role")
    public void setRole(String role) {
        this.role = role;
    }

    @Override
    public String toString() {
        return "Citizen{" +
                "citizenId='" + citizenId + '\'' +
                ", name='" + name + '\'' +
                ", email='" + email + '\'' +
                ", phoneNumber='" + phoneNumber + '\'' +
                ", address='" + address + '\'' +
                ", gender='" + gender + '\'' +
                ", dateOfBirth=" + dateOfBirth +
                ", accountStatus='" + accountStatus + '\'' +
                ", role='" + role + '\'' +
                '}';
    }
}
