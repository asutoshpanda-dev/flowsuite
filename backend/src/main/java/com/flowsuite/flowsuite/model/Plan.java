package com.flowsuite.flowsuite.model;

import jakarta.persistence.*;

@Entity
@Table(name = "plans")
public class Plan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String name;

    @Column(name = "max_members", nullable = false)
    private int maxMembers;

    @Column(name = "max_projects", nullable = false)
    private int maxProjects;

    protected Plan() {
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public int getMaxMembers() { return maxMembers; }
    public int getMaxProjects() { return maxProjects; }
}