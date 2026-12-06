package com.esd.roomswap.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "hostel")
public class Hostel {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false)
    private Integer floor;

    @Column(name = "room_number", nullable = false, length = 20)
    private String roomNumber;

    /** Occupant of this room; null when vacant. */
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", unique = true)
    private Student student;

    public Long getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public Integer getFloor() { return floor; }
    public void setFloor(Integer floor) { this.floor = floor; }
    public String getRoomNumber() { return roomNumber; }
    public void setRoomNumber(String roomNumber) { this.roomNumber = roomNumber; }
    public Student getStudent() { return student; }
    public void setStudent(Student student) { this.student = student; }

    public String getLabel() {
        return name + ", Floor " + floor + ", Room " + roomNumber;
    }
}
