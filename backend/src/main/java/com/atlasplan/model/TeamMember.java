package com.atlasplan.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "team_members")
public class TeamMember {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;
    private String team;
    private String role;

    /** Available hours per week. */
    private int weeklyCapacityHours;

    protected TeamMember() {
    }

    public TeamMember(String name, String team, String role, int weeklyCapacityHours) {
        this.name = name;
        this.team = team;
        this.role = role;
        this.weeklyCapacityHours = weeklyCapacityHours;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getTeam() { return team; }
    public void setTeam(String team) { this.team = team; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public int getWeeklyCapacityHours() { return weeklyCapacityHours; }
    public void setWeeklyCapacityHours(int weeklyCapacityHours) { this.weeklyCapacityHours = weeklyCapacityHours; }
}
