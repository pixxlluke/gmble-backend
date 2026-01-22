package com.luke.gambles.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
public class FormEntry {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String field1;
    private String field2;
    private String field3;
    private String field4;

    private int test;

    @ManyToOne
    private User user;

    @ManyToOne
    private User secondUser;

    private LocalDateTime zeit;

    // Getter & Setter
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getField1() { return field1; }
    public void setField1(String field1) { this.field1 = field1; }

    public String getField2() { return field2; }
    public void setField2(String field2) { this.field2 = field2; }

    public String getField3() { return field3; }
    public void setField3(String field3) { this.field3 = field3; }

    public String getField4() { return field4; }
    public void setField4(String field4) { this.field4 = field4; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public User getSecondUser() { return secondUser; }
    public void setSecondUser(User secondUser) { this.secondUser = secondUser; }

    public LocalDateTime getCreatedAt() { return zeit; }
    public void setZeit(LocalDateTime zeit) { this.zeit = zeit; }

    public int getTest() { return test; }
    public void setTest(int test) { this.test = test; }




}
