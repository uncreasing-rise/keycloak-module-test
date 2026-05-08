package org.example.entityfederation;

import jakarta.persistence.*;

@Entity
@Table(name = "custom_wide_user")
@NamedQueries({
        @NamedQuery(
                name = "getUserByUsername",
                query = "SELECT u FROM CustomUserEntity u WHERE lower(u.username) = lower(:username)"),
        @NamedQuery(
                name = "getUserByEmail",
                query = "SELECT u FROM CustomUserEntity u WHERE lower(u.email) = lower(:email)"),
        @NamedQuery(
                name = "getAllUsers",
                query = "SELECT u FROM CustomUserEntity u")
})
public class CustomUserEntity {

    @Id
    @Column(name = "id")
    private String id;

    @Column(name = "username", nullable = false, unique = true)
    private String username;

    @Column(name = "email")
    private String email;

    @Column(name = "password")
    private String password;

    @Column(name = "first_name")
    private String firstName;

    @Column(name = "last_name")
    private String lastName;

    @Column(name = "department")
    private String department;

        // Standard getters and setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public String getFirstName() { return firstName; }
    public void setFirstName(String firstName) { this.firstName = firstName; }

    public String getLastName() { return lastName; }
    public void setLastName(String lastName) { this.lastName = lastName; }

    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }
}
