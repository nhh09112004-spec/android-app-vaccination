    package com.example.vaccination.model;

    import com.google.firebase.firestore.PropertyName;

    public class ClinicAccount {

        @PropertyName("Account_ID")
        private String accountId;

        @PropertyName("Account_Status")
        private String accountStatus;

        @PropertyName("Clinic_ID")
        private String clinicId;

        @PropertyName("Full_Name")
        private String fullName;


        @PropertyName("Password")
        private String password;

        @PropertyName("Position")
        private String position;

        @PropertyName("Role")
        private String role;

        @PropertyName("User_Name")
        private String userName;


        public ClinicAccount() {
        }


        @PropertyName("Account_ID")
        public String getAccountId() {
            return accountId;
        }
        @PropertyName("Account_ID")
        public void setAccountId(String accountId) {
            this.accountId = accountId;
        }

        @PropertyName("Account_Status")
        public String getAccountStatus() {
            return accountStatus;
        }
        @PropertyName("Account_Status")
        public void setAccountStatus(String accountStatus) {
            this.accountStatus = accountStatus;
        }

        @PropertyName("Clinic_ID")
        public String getClinicId() {
            return clinicId;
        }
        @PropertyName("Clinic_ID")
        public void setClinicId(String clinicId) {
            this.clinicId = clinicId;
        }

        @PropertyName("Full_Name")
        public String getFullName() {
            return fullName;
        }
        @PropertyName("Full_Name")
        public void setFullName(String fullName) {
            this.fullName = fullName;
        }

        @PropertyName("Password")
        public String getPassword() {
            return password;
        }
        @PropertyName("Password")
        public void setPassword(String password) {
            this.password = password;
        }

        @PropertyName("Position")
        public String getPosition() {
            return position;
        }
        @PropertyName("Position")
        public void setPosition(String position) {
            this.position = position;
        }

        @PropertyName("Role")
        public String getRole() {
            return role;
        }
        @PropertyName("Role")
        public void setRole(String role) {
            this.role = role;
        }

        @PropertyName("User_Name")
        public String getUserName() {
            return userName;
        }
        @PropertyName("User_Name")
        public void setUserName(String userName) {
            this.userName = userName;
        }
    }