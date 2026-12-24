package com.tomato.tomato_live.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "riders")
public class Rider {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(nullable = false)
    private Integer capacity = 2;

    @Column(nullable = false)
    private Integer currentLoad = 0;

    @Column(nullable = false)
    private Boolean online = false;

    private Double latitude;

    private Double longitude;

    private LocalDateTime lastLocationAt;
    @PrePersist
    @PreUpdate
    private void validateCapacity() {
        if (capacity == null || capacity <= 0) {
            throw new IllegalStateException("Capacity must be positive");
        }

        if (currentLoad == null || currentLoad < 0 ||
                currentLoad > capacity) {
            throw new IllegalStateException("Invalid rider load");
        }
    }

    @Version
    private Long version;

    public Rider() {
    }

    public UUID getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public Integer getCapacity() {
        return capacity;
    }

    public void setCapacity(Integer capacity) {
        this.capacity = capacity;
    }

    public Integer getCurrentLoad() {
        return currentLoad;
    }

    public void setCurrentLoad(Integer currentLoad) {
        this.currentLoad = currentLoad;
    }

    public Boolean getOnline() {
        return online;
    }

    public void setOnline(Boolean online) {
        this.online = online;
    }

    public Double getLatitude() {
        return latitude;
    }

    public void setLatitude(Double latitude) {
        this.latitude = latitude;
    }

    public Double getLongitude() {
        return longitude;
    }

    public void setLongitude(Double longitude) {
        this.longitude = longitude;
    }

    public LocalDateTime getLastLocationAt() {
        return lastLocationAt;
    }

    public void setLastLocationAt(LocalDateTime lastLocationAt) {
        this.lastLocationAt = lastLocationAt;
    }

    public Long getVersion() {
        return version;
    }
}