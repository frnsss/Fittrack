package com.fittrack.model;

import jakarta.persistence.*;

import java.math.BigDecimal;

@Entity
@Table(name = "workout_logs")
public class WorkoutLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "session_id", nullable = false)
    private WorkoutSession session;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "exercise_id", nullable = false)
    private Exercise exercise;

    @Column(name = "set_ke", nullable = false)
    private Integer setKe;

    @Column(name = "beban_kg", nullable = false, precision = 6, scale = 2)
    private BigDecimal bebanKg = BigDecimal.ZERO;

    @Column(name = "repetisi", nullable = false)
    private Integer repetisi = 0;

    @Column(name = "rpe", precision = 3, scale = 1)
    private BigDecimal rpe;

    @Column(name = "tipe_set", nullable = false, columnDefinition = "ENUM('Normal','Warm-up','Failure','Drop Set') DEFAULT 'Normal'")
    private String tipeSet = "Normal";

    @Column(name = "catatan", length = 255)
    private String catatan;

    @Column(name = "selesai", columnDefinition = "BOOLEAN DEFAULT TRUE")
    private Boolean selesai = Boolean.TRUE;

    public WorkoutLog() {}

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public WorkoutSession getSession() { return session; }
    public void setSession(WorkoutSession session) { this.session = session; }

    public Exercise getExercise() { return exercise; }
    public void setExercise(Exercise exercise) { this.exercise = exercise; }

    public Integer getSetKe() { return setKe; }
    public void setSetKe(Integer setKe) { this.setKe = setKe; }

    public BigDecimal getBebanKg() { return bebanKg; }
    public void setBebanKg(BigDecimal bebanKg) { this.bebanKg = bebanKg; }

    public Integer getRepetisi() { return repetisi; }
    public void setRepetisi(Integer repetisi) { this.repetisi = repetisi; }

    public BigDecimal getRpe() { return rpe; }
    public void setRpe(BigDecimal rpe) { this.rpe = rpe; }

    public String getTipeSet() { return tipeSet; }
    public void setTipeSet(String tipeSet) { this.tipeSet = tipeSet; }

    public String getCatatan() { return catatan; }
    public void setCatatan(String catatan) { this.catatan = catatan; }

    public Boolean getSelesai() { return selesai; }
    public void setSelesai(Boolean selesai) { this.selesai = selesai; }
}

