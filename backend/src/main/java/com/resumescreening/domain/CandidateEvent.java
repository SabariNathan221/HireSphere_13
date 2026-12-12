package com.resumescreening.domain;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "candidate_events")
public class CandidateEvent {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "screening_id", nullable = false)
    private Long screeningId;
    @Column(nullable = false, length = 20)
    private String type;
    @Column(nullable = false, length = 80)
    private String author;
    @Column(name = "from_value", length = 20)
    private String fromValue;
    @Column(name = "to_value", length = 20)
    private String toValue;
    @Column(length = 2000)
    private String note;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected CandidateEvent() {
    }

    public CandidateEvent(Long screeningId, String type, String author, String from, String to, String note) {
        this.screeningId = screeningId;
        this.type = type;
        this.author = author;
        this.fromValue = from;
        this.toValue = to;
        this.note = note;
    }

    public Long getId() { return id; }
    public Long getScreeningId() { return screeningId; }
    public String getType() { return type; }
    public String getAuthor() { return author; }
    public String getFromValue() { return fromValue; }
    public String getToValue() { return toValue; }
    public String getNote() { return note; }
    public Instant getCreatedAt() { return createdAt; }
}
