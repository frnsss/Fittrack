package com.fittrack.model;

import jakarta.persistence.*;

@Entity
@Table(name = "membership_plans")
public class MembershipPlan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "nama_paket", nullable = false, length = 50)
    private String namaPaket;

    @Column(nullable = false)
    private Integer harga;

    @Column(name = "durasi_hari", nullable = false)
    private Integer durasiHari;

    @Column(name = "warna_tema", nullable = false, length = 30)
    private String warnaTema;

    @Column(name = "deskripsi_benefit", nullable = false, columnDefinition = "TEXT")
    private String deskripsiBenefit;

    public MembershipPlan() {}

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public String getNamaPaket() { return namaPaket; }
    public void setNamaPaket(String namaPaket) { this.namaPaket = namaPaket; }

    public Integer getHarga() { return harga; }
    public void setHarga(Integer harga) { this.harga = harga; }

    public Integer getDurasiHari() { return durasiHari; }
    public void setDurasiHari(Integer durasiHari) { this.durasiHari = durasiHari; }

    public String getWarnaTema() { return warnaTema; }
    public void setWarnaTema(String warnaTema) { this.warnaTema = warnaTema; }

    public String getDeskripsiBenefit() { return deskripsiBenefit; }
    public void setDeskripsiBenefit(String deskripsiBenefit) { this.deskripsiBenefit = deskripsiBenefit; }
}
