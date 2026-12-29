package com.fittrack.model;

import jakarta.persistence.*;

@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "nama_lengkap", nullable = false, length = 120)
    private String namaLengkap;

    @Column(nullable = false, unique = true, length = 120)
    private String email;

    @Column(name = "no_telepon", length = 30)
    private String noTelepon;

    @Column(nullable = false, length = 255)
    private String password;

    @Column(nullable = false, length = 10)
    private String role = "member";

    @Column(name = "tinggi_badan")
    private Double tinggiBadan = 170.0;

    @Column(name = "berat_badan")
    private Double beratBadan = 70.0;

    private Integer usia = 25;

    @Column(length = 10)
    private String gender = "male";

    @Column(name = "tujuan_latihan", length = 80)
    private String tujuanLatihan = "Build Muscle";

    @Column(name = "satuan_beban", length = 5)
    private String satuanBeban = "kg";

    @Column(name = "rest_timer_detik")
    private Integer restTimerDetik = 90;

    @Column(name = "foto_profil", columnDefinition = "LONGTEXT")
    private String fotoProfil;

    @Column(name = "deleted")
    private Boolean deleted = false;

    public User() {}

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public String getNamaLengkap() { return namaLengkap; }
    public void setNamaLengkap(String namaLengkap) { this.namaLengkap = namaLengkap; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getNoTelepon() { return noTelepon; }
    public void setNoTelepon(String noTelepon) { this.noTelepon = noTelepon; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public Double getTinggiBadan() { return tinggiBadan; }
    public void setTinggiBadan(Double tinggiBadan) { this.tinggiBadan = tinggiBadan; }

    public Double getBeratBadan() { return beratBadan; }
    public void setBeratBadan(Double beratBadan) { this.beratBadan = beratBadan; }

    public Integer getUsia() { return usia; }
    public void setUsia(Integer usia) { this.usia = usia; }

    public String getGender() { return gender; }
    public void setGender(String gender) { this.gender = gender; }

    public String getTujuanLatihan() { return tujuanLatihan; }
    public void setTujuanLatihan(String tujuanLatihan) { this.tujuanLatihan = tujuanLatihan; }

    public String getSatuanBeban() { return satuanBeban; }
    public void setSatuanBeban(String satuanBeban) { this.satuanBeban = satuanBeban; }

    public Integer getRestTimerDetik() { return restTimerDetik; }
    public void setRestTimerDetik(Integer restTimerDetik) { this.restTimerDetik = restTimerDetik; }

    public String getFotoProfil() { return fotoProfil; }
    public void setFotoProfil(String fotoProfil) { this.fotoProfil = fotoProfil; }

    public Boolean getDeleted() { return deleted; }
    public void setDeleted(Boolean deleted) { this.deleted = deleted; }
}
