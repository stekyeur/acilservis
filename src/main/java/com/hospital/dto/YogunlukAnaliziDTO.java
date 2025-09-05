package com.hospital.dto;

import java.sql.Date;

/**
 * Bu sınıf, yoğunluk analizi raporları için kullanılacak veri transfer nesnesidir.
 * En yoğun ve en sakin saatlere ilişkin bilgileri içerir.
 */
public class YogunlukAnaliziDTO {
    private Date tarih;
    private int peakSaat;
    private int peakHastaSayisi;
    private int sakinSaat;
    private int sakinHastaSayisi;
    private int toplamGunlukHasta;
    private int toplamSure; // Rapor servisi için eklendi
    private double ortalamaSure; // Rapor servisi için eklendi
    private String yogunlukDerecesi; // Rapor servisi için eklendi

    public YogunlukAnaliziDTO(Date tarih, int peakSaat, int peakHastaSayisi,
                              int sakinSaat, int sakinHastaSayisi, int toplamGunlukHasta) {
        this.tarih = tarih;
        this.peakSaat = peakSaat;
        this.peakHastaSayisi = peakHastaSayisi;
        this.sakinSaat = sakinSaat;
        this.sakinHastaSayisi = sakinHastaSayisi;
        this.toplamGunlukHasta = toplamGunlukHasta;
    }

    // Ek alanlar için constructor
    public YogunlukAnaliziDTO(Date tarih, int toplamHasta, int toplamSure, double ortalamaSure, String yogunlukDerecesi) {
        this.tarih = tarih;
        this.toplamGunlukHasta = toplamHasta;
        this.toplamSure = toplamSure;
        this.ortalamaSure = ortalamaSure;
        this.yogunlukDerecesi = yogunlukDerecesi;
    }

    // Getters
    public Date getTarih() { return tarih; }
    public int getPeakSaat() { return peakSaat; }
    public int getPeakHastaSayisi() { return peakHastaSayisi; }
    public int getSakinSaat() { return sakinSaat; }
    public int getSakinHastaSayisi() { return sakinHastaSayisi; }
    public int getToplamGunlukHasta() { return toplamGunlukHasta; }
    public int getToplamSure() { return toplamSure; }
    public double getOrtalamaSure() { return ortalamaSure; }
    public String getYogunlukDerecesi() { return yogunlukDerecesi; }

    public String getPeakSaatText() {
        return String.format("%02d:00 - %02d:59", peakSaat, peakSaat);
    }

    public String getSakinSaatText() {
        return String.format("%02d:00 - %02d:59", sakinSaat, sakinSaat);
    }

    public double getYogunlukOrani() {
        return sakinHastaSayisi > 0 ? (double) peakHastaSayisi / sakinHastaSayisi : 0;
    }
}

