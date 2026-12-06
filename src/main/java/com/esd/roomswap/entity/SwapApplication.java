package com.esd.roomswap.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "swap_application")
public class SwapApplication {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "applicant_id", nullable = false)
    private Student applicant;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recipient_id", nullable = false)
    private Student recipient;

    /** Room the applicant held when the request was made. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "applicant_room_id", nullable = false)
    private Hostel applicantRoom;

    /** Room the recipient held when the request was made. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recipient_room_id", nullable = false)
    private Hostel recipientRoom;

    @Column(name = "applicant_message", length = 500)
    private String applicantMessage;

    @Column(name = "recipient_message", length = 500)
    private String recipientMessage;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SwapStatus status = SwapStatus.PENDING;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Student getApplicant() { return applicant; }
    public void setApplicant(Student applicant) { this.applicant = applicant; }
    public Student getRecipient() { return recipient; }
    public void setRecipient(Student recipient) { this.recipient = recipient; }
    public Hostel getApplicantRoom() { return applicantRoom; }
    public void setApplicantRoom(Hostel applicantRoom) { this.applicantRoom = applicantRoom; }
    public Hostel getRecipientRoom() { return recipientRoom; }
    public void setRecipientRoom(Hostel recipientRoom) { this.recipientRoom = recipientRoom; }
    public String getApplicantMessage() { return applicantMessage; }
    public void setApplicantMessage(String applicantMessage) { this.applicantMessage = applicantMessage; }
    public String getRecipientMessage() { return recipientMessage; }
    public void setRecipientMessage(String recipientMessage) { this.recipientMessage = recipientMessage; }
    public SwapStatus getStatus() { return status; }
    public void setStatus(SwapStatus status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
