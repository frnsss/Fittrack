package com.fittrack.model;

import jakarta.persistence.*;

@Entity
@Table(name = "exercises")
public class Exercise {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "nama_gerakan", nullable = false, length = 100)
    private String namaGerakan;

    @Column(name = "kategori_otot", nullable = false, length = 50)
    private String kategoriOtot;

    @Column(name = "peralatan", nullable = false, length = 50)
    private String peralatan = "Custom";

    @Column(name = "deskripsi", columnDefinition = "TEXT")
    private String deskripsi;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_user_id")
    private User ownerUser;

    @Column(name = "client_key", unique = true, length = 80)
    private String clientKey;

    public Exercise() {}

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public String getNamaGerakan() { return namaGerakan; }
    public void setNamaGerakan(String namaGerakan) { this.namaGerakan = namaGerakan; }

    public String getKategoriOtot() { return kategoriOtot; }
    public void setKategoriOtot(String kategoriOtot) { this.kategoriOtot = kategoriOtot; }

    public String getPeralatan() { return peralatan; }
    public void setPeralatan(String peralatan) { this.peralatan = peralatan; }

    public String getDeskripsi() { return deskripsi; }
    public void setDeskripsi(String deskripsi) { this.deskripsi = deskripsi; }

    public User getOwnerUser() { return ownerUser; }
    public void setOwnerUser(User ownerUser) { this.ownerUser = ownerUser; }

    public String getClientKey() { return clientKey; }
    public void setClientKey(String clientKey) { this.clientKey = clientKey; }
}
