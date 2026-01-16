package com.hospital.dto;

import java.sql.Date;

/**
 * Hemşire İhtiyacı DTO (Data Transfer Object)
 *
 * Acil servis birimlerinin günlük hemşire ihtiyacını temsil eder.
 * Raporlama ve analiz modüllerinde kullanılır.
 *
 * Alanlar:
 * - tarih: İhtiyacın hesaplandığı tarih
 * - gerekliHemsire: O gün için gereken minimum hemşire sayısı
 * - mevcutHemsire: O gün görevde olan hemşire sayısı
 * - hemsireAcigi: Eksik hemşire sayısı (gerekli - mevcut)
 * - durum: İhtiyaç durumu (YETERLI, KRITIK, ACIL vb.)
 */
public class HemsireIhtiyaci {

    private Date tarih;
    private int gerekliHemsire;
    private int mevcutHemsire;
    private int hemsireAcigi;
    private String durum;

    public HemsireIhtiyaci() {}

    public HemsireIhtiyaci(Date tarih, int gerekliHemsire, int mevcutHemsire) {
        this.tarih = tarih;
        this.gerekliHemsire = gerekliHemsire;
        this.mevcutHemsire = mevcutHemsire;
    }

    public Date getTarih() {
        return tarih;
    }

    public void setTarih(Date tarih) {
        this.tarih = tarih;
    }

    public int getGerekliHemsire() {
        return gerekliHemsire;
    }

    public void setGerekliHemsire(int gerekliHemsire) {
        this.gerekliHemsire = gerekliHemsire;
    }

    public int getMevcutHemsire() {
        return mevcutHemsire;
    }

    public void setMevcutHemsire(int mevcutHemsire) {
        this.mevcutHemsire = mevcutHemsire;
    }

    public int getHemsireAcigi() {
        return hemsireAcigi;
    }

    public void setHemsireAcigi(int hemsireAcigi) {
        this.hemsireAcigi = hemsireAcigi;
    }

    public String getDurum() {
        return durum;
    }

    public void setDurum(String durum) {
        this.durum = durum;
    }
}
