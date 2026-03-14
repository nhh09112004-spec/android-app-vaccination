package com.example.vaccination.chat.model;
//nguyen huu hiep
import java.io.Serializable;

public class UserLite implements Serializable {
    private String id;
    private String name;
    private String role;
    private String position;

    public UserLite() {}

    public UserLite(String id, String name, String role, String position) {
        this.id = id;
        this.name = name;
        this.role = role;
        this.position = position;
    }

    // Getters and Setters
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getPosition() {
        return position;
    }

    public void setPosition(String position) {
        this.position = position;
    }
}