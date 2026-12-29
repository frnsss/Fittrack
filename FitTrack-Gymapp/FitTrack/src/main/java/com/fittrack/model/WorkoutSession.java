package com.fittrack.model;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "workout_sessions")
public class WorkoutSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "judul_sesi", nullable = false, length = 120)
    private String judulSesi;

    @Column(name = "tanggal_latihan", nullable = false)
    private LocalDate tanggalLatihan;

    @Column(name = "durasi_menit")
    private Integer durasiMenit = 0;

    @Column(name = "durasi_detik")
    private Integer durasiDetik = 0;

    @Column(name = "total_volume_kg", precision = 10, scale = 2)
    private BigDecimal totalVolumeKg = BigDecimal.ZERO;

    @Column(name = "catatan", columnDefinition = "TEXT")
    private String catatan;

    @Column(name = "client_key", unique = true, length = 80)
    private String clientKey;

    @Column(name = "created_at", insertable = false, updatable = false)
    private LocalDateTime createdAt;

    public WorkoutSession() {}

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public String getJudulSesi() { return judulSesi; }
    public void setJudulSesi(String judulSesi) { this.judulSesi = judulSesi; }

    public LocalDate getTanggalLatihan() { return tanggalLatihan; }
    public void setTanggalLatihan(LocalDate tanggalLatihan) { this.tanggalLatihan = tanggalLatihan; }

    public Integer getDurasiMenit() { return durasiMenit; }
    public void setDurasiMenit(Integer durasiMenit) { this.durasiMenit = durasiMenit; }

    public Integer getDurasiDetik() { return durasiDetik; }
    public void setDurasiDetik(Integer durasiDetik) { this.durasiDetik = durasiDetik; }

    public BigDecimal getTotalVolumeKg() { return totalVolumeKg; }
    public void setTotalVolumeKg(BigDecimal totalVolumeKg) { this.totalVolumeKg = totalVolumeKg; }

    public String getCatatan() { return catatan; }
    public void setCatatan(String catatan) { this.catatan = catatan; }

    public String getClientKey() { return clientKey; }
    public void setClientKey(String clientKey) { this.clientKey = clientKey; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
