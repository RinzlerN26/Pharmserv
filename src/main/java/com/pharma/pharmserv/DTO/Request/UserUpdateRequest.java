package com.pharma.pharmserv.DTO.Request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class UserUpdateRequest {

    @Pattern(regexp = "(?s).*\\S.*", message = "Username cannot be blank")
    private String userName;

    @Email(message = "Invalid email")
    @Size(min = 1, message = "Email cannot be blank")
    private String userEmail;

    private String currentPassword;

    @Size(min = 8, message = "Password must be at least 8 characters")
    private String userPass;

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    public String getUserEmail() {
        return userEmail;
    }

    public void setUserEmail(String userEmail) {
        this.userEmail = userEmail;
    }

    public String getCurrentPassword() {
        return currentPassword;
    }

    public void setCurrentPassword(String currentPassword) {
        this.currentPassword = currentPassword;
    }

    public String getUserPass() {
        return userPass;
    }

    public void setUserPass(String userPass) {
        this.userPass = userPass;
    }
}