package com.techblog.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.domain.Persistable;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import java.time.Instant;

@Table("course_schedule")
public class CourseSchedule implements Persistable<Long> {
    @Id
    @Column("user_id")
    private Long userId;
    @Column("payload_json")
    private String payloadJson;
    @Column("updated_at")
    private Instant updatedAt;
    @Transient
    private boolean newEntity = true;

    @Override
    public Long getId() {
        return userId;
    }

    @Override
    public boolean isNew() {
        return newEntity;
    }

    public void markNew(boolean value) {
        this.newEntity = value;
    }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getPayloadJson() { return payloadJson; }
    public void setPayloadJson(String payloadJson) { this.payloadJson = payloadJson; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
