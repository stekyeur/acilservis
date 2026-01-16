package com.hospital.service;

import com.hospital.dao.BirimDAO;
import com.hospital.dao.KayitIslemDAO;
import com.hospital.dto.HemsireIhtiyaci;
import com.hospital.model.Birim;
import com.hospital.model.KayitIslem;

import java.sql.Date;
import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Hemşire ihtiyacını çeşitli faktörlere göre hesaplayan gelişmiş servis sınıfı.
 * Bu sınıf hasta yoğunluğu, işlem karmaşıklığı, vardiya dağılımı ve deneyim seviyelerini
 * dikkate alarak gerçekçi hemşire ihtiyacı hesaplar.
 */
public class HemsireIhtiyaciHesaplamaService {

    private KayitIslemDAO kayitIslemDAO;
    private BirimDAO birimDAO;

    // Sabitler - Bu değerler hastane politikalarına göre ayarlanabilir
    private static final int STANDART_VARDIYA_SAATI = 8; // 8 saatlik vardiya
    private static final int GUNLUK_CALISMA_SAATI = 24; // 7/24 hizmet
    private static final int DAKIKA_PER_SAAT = 60;

    // Hasta/Hemşire oranları (acil servis standartları)
    private static final double KRITIK_HASTA_HEMSIRE_ORANI = 1.0; // 1 hemşire : 1 kritik hasta
    private static final double YUKSEK_ONCELIK_HEMSIRE_ORANI = 2.0; // 1 hemşire : 2 yüksek öncelikli hasta
    private static final double ORTA_ONCELIK_HEMSIRE_ORANI = 4.0; // 1 hemşire : 4 orta öncelikli hasta
    private static final double DUSUK_ONCELIK_HEMSIRE_ORANI = 6.0; // 1 hemşire : 6 düşük öncelikli hasta

    // Vardiya katsayıları (gece vardiyası daha az personel çalışabilir)
    private static final double GUNDUZ_VARDIYA_KATSAYISI = 1.0; // 08:00-16:00
    private static final double AKSAM_VARDIYA_KATSAYISI = 0.9; // 16:00-24:00
    private static final double GECE_VARDIYA_KATSAYISI = 0.7; // 00:00-08:00

    // Hafta sonu katsayısı
    private static final double HAFTASONU_KATSAYISI = 0.8;

    public HemsireIhtiyaciHesaplamaService() {
        this.kayitIslemDAO = new KayitIslemDAO();
        this.birimDAO = new BirimDAO();
    }

    /**
     * Belirtilen tarih aralığı için günlük hemşire ihtiyacını hesaplar.
     * Bu metot çoklu faktörleri dikkate alarak gerçekçi hesaplamalar yapar.
     *
     * @param baslangic Hesaplama başlangıç tarihi
     * @param bitis Hesaplama bitiş tarihi
     * @return Günlük hemşire ihtiyaç listesi
     * @throws SQLException Veritabanı hatası durumunda
     */
    public List<HemsireIhtiyaci> hesaplaDetayliHemsireIhtiyaci(LocalDateTime baslangic, LocalDateTime bitis)
            throws SQLException {

        if (baslangic == null || bitis == null) {
            throw new IllegalArgumentException("Başlangıç ve bitiş tarihleri boş olamaz");
        }

        if (baslangic.isAfter(bitis)) {
            throw new IllegalArgumentException("Başlangıç tarihi bitiş tarihinden sonra olamaz");
        }

        List<HemsireIhtiyaci> ihtiyaclar = new ArrayList<>();
        List<Birim> aktifBirimler = birimDAO.getAktifBirimler();

        if (aktifBirimler == null || aktifBirimler.isEmpty()) {
            throw new SQLException("Aktif birim bulunamadı");
        }

        for (LocalDateTime tarih = baslangic; !tarih.isAfter(bitis); tarih = tarih.plusDays(1)) {
            int gunlukHemsireIhtiyaci = 0;

            for (Birim birim : aktifBirimler) {
                try {
                    int birimIhtiyaci = hesaplaBirimHemsireIhtiyaci(birim, tarih);
                    gunlukHemsireIhtiyaci += birimIhtiyaci;
                } catch (SQLException e) {
                    System.err.println("Birim " + birim.getBirimAdi() + " için hesaplama hatası: " + e.getMessage());
                }
            }

            if (isWeekend(tarih)) {
                gunlukHemsireIhtiyaci = (int) Math.ceil(gunlukHemsireIhtiyaci * HAFTASONU_KATSAYISI);
            }
            gunlukHemsireIhtiyaci = Math.max(gunlukHemsireIhtiyaci, getMinimumHemsireSayisi());
            int mevcutHemsire = getMevcutHemsireSayisi(tarih);
            int hemsireAcigi = gunlukHemsireIhtiyaci - mevcutHemsire;

            HemsireIhtiyaci ihtiyac = new HemsireIhtiyaci();
            ihtiyac.setTarih(Date.valueOf(tarih.toLocalDate()));
            ihtiyac.setGerekliHemsire(gunlukHemsireIhtiyaci);
            ihtiyac.setMevcutHemsire(mevcutHemsire);
            ihtiyac.setHemsireAcigi(hemsireAcigi);
            ihtiyac.setDurum(hemsireAcigi > 0 ? "YETERSIZ" :
                    hemsireAcigi < -2 ? "FAZLA" : "YETERLI");

            ihtiyaclar.add(ihtiyac);
        }

        return ihtiyaclar;
    }
    /**
     * Belirli bir birim için günlük hemşire ihtiyacını hesaplar.
     */
    private int hesaplaBirimHemsireIhtiyaci(Birim birim, LocalDateTime tarih) throws SQLException {

        // Birim için günlük kayıtları al
        List<KayitIslem> gunlukKayitlar = kayitIslemDAO.getKayitlarByBirimId(
                birim.getId(), tarih, tarih.plusDays(1).minusMinutes(1));

        if (gunlukKayitlar.isEmpty()) {
            return 0;
        }

        // Vardiya bazlı ihtiyaç hesapla
        int gunduzIhtiyaci = hesaplaVardiyaIhtiyaci(gunlukKayitlar, 8, 16); // 08:00-16:00
        int aksamIhtiyaci = hesaplaVardiyaIhtiyaci(gunlukKayitlar, 16, 24); // 16:00-24:00
        int geceIhtiyaci = hesaplaVardiyaIhtiyaci(gunlukKayitlar, 0, 8); // 00:00-08:00

        // Vardiya katsayılarını uygula
        gunduzIhtiyaci = (int) Math.ceil(gunduzIhtiyaci * GUNDUZ_VARDIYA_KATSAYISI);
        aksamIhtiyaci = (int) Math.ceil(aksamIhtiyaci * AKSAM_VARDIYA_KATSAYISI);
        geceIhtiyaci = (int) Math.ceil(geceIhtiyaci * GECE_VARDIYA_KATSAYISI);

        // Toplam günlük ihtiyaç
        return gunduzIhtiyaci + aksamIhtiyaci + geceIhtiyaci;
    }

    /**
     * Belirli bir vardiya için hemşire ihtiyacını hesaplar.
     */
    private int hesaplaVardiyaIhtiyaci(List<KayitIslem> kayitlar, int baslangicSaat, int bitisSaat) {

        // Vardiya saatindeki kayıtları filtrele
        List<KayitIslem> vardiyaKayitlari = kayitlar.stream()
                .filter(k -> {
                    int saat = k.getKayitZamani().getHour();
                    if (baslangicSaat <= bitisSaat) {
                        return saat >= baslangicSaat && saat < bitisSaat;
                    } else {
                        // Gece vardiyası (00:00-08:00 gibi)
                        return saat >= baslangicSaat || saat < bitisSaat;
                    }
                })
                .collect(Collectors.toList());

        if (vardiyaKayitlari.isEmpty()) {
            return 1; // Minimum 1 hemşire
        }

        // Öncelik seviyelerine göre hasta sayısını hesapla
        Map<String, Long> oncelikDagilimi = vardiyaKayitlari.stream()
                .collect(Collectors.groupingBy(
                        k -> getOncelikSeviyesi(k),
                        Collectors.counting()
                ));

        // Her öncelik seviyesi için gerekli hemşire sayısını hesapla
        double gerekliHemsire = 0.0;

        gerekliHemsire += oncelikDagilimi.getOrDefault("KRITIK", 0L) / KRITIK_HASTA_HEMSIRE_ORANI;
        gerekliHemsire += oncelikDagilimi.getOrDefault("YUKSEK", 0L) / YUKSEK_ONCELIK_HEMSIRE_ORANI;
        gerekliHemsire += oncelikDagilimi.getOrDefault("ORTA", 0L) / ORTA_ONCELIK_HEMSIRE_ORANI;
        gerekliHemsire += oncelikDagilimi.getOrDefault("DUSUK", 0L) / DUSUK_ONCELIK_HEMSIRE_ORANI;

        // İş yükü faktörünü ekle (işlem sürelerine göre)
        double isYukuFaktoru = hesaplaIsYukuFaktoru(vardiyaKayitlari);
        gerekliHemsire = gerekliHemsire * isYukuFaktoru;

        return Math.max(1, (int) Math.ceil(gerekliHemsire));
    }

    /**
     * Hasta kayıtlarına göre öncelik seviyesini belirler.
     * Bu metot gerçek sistemde hasta triaj bilgilerine göre çalışmalıdır.
     */
    private String getOncelikSeviyesi(KayitIslem kayit) {
        // Gerçek sistemde bu bilgi hasta triaj veya aciliyet durumu tablosundan gelecek
        // Şimdilik bekleme süresine göre basit bir hesaplama yapıyoruz

        long beklemeSuresi = kayit.getBeklemeSuresi();
        int gercekSure = kayit.getGercekSure();

        // Çok kısa bekleme + uzun işlem = kritik hasta
        if (beklemeSuresi < 10 && gercekSure > 60) {
            return "KRITIK";
        }
        // Kısa bekleme + orta işlem = yüksek öncelik
        else if (beklemeSuresi < 30 && gercekSure > 30) {
            return "YUKSEK";
        }
        // Orta bekleme = orta öncelik
        else if (beklemeSuresi < 90) {
            return "ORTA";
        }
        // Uzun bekleme = düşük öncelik
        else {
            return "DUSUK";
        }
    }

    /**
     * İş yükü faktörünü hesaplar (1.0 = normal, >1.0 = yoğun, <1.0 = sakin).
     */
    private double hesaplaIsYukuFaktoru(List<KayitIslem> kayitlar) {
        if (kayitlar.isEmpty()) {
            return 0.5; // Sakin dönem
        }

        // Ortalama işlem süresi
        double ortalamaIslemSuresi = kayitlar.stream()
                .mapToInt(KayitIslem::getGercekSure)
                .average()
                .orElse(30.0); // Varsayılan 30 dakika

        // Hasta sayısı
        int hastaSayisi = kayitlar.size();

        // Yoğunluk faktörü hesapla
        // Daha uzun işlemler ve daha fazla hasta = daha yüksek faktör
        double yogunlukFaktoru = (ortalamaIslemSuresi / 30.0) * Math.log(hastaSayisi + 1) / 2.0;

        // 0.5 ile 2.0 arasında sınırla
        return Math.max(0.5, Math.min(2.0, yogunlukFaktoru));
    }

    /**
     * Hafta sonu kontrolü yapar.
     */
    private boolean isWeekend(LocalDateTime tarih) {
        DayOfWeek dayOfWeek = tarih.getDayOfWeek();
        return dayOfWeek == DayOfWeek.SATURDAY || dayOfWeek == DayOfWeek.SUNDAY;
    }

    /**
     * Minimum hemşire sayısını döner (güvenlik için).
     */
    private int getMinimumHemsireSayisi() {
        return 3; // Acil serviste minimum 3 hemşire (her vardiyada 1)
    }

    /**
     * Belirli bir tarihte mevcut hemşire sayısını döner.
     * Gerçek sistemde bu bilgi personel çizelgesi tablosundan gelecek.
     */
    private int getMevcutHemsireSayisi(LocalDateTime tarih) {
        // Bu metot gerçek sistemde PersonelDAO'dan bilgi alacak
        // Şimdilik sabit bir değer dönüyoruz

        // Hafta sonu daha az personel varsayımı
        if (isWeekend(tarih)) {
            return 8; // Hafta sonu 8 hemşire
        } else {
            return 12; // Hafta içi 12 hemşire
        }
    }

    /**
     * Saatlik hemşire ihtiyaç dağılımını hesaplar (detaylı raporlar için).
     */
    public List<SaatlikHemsireIhtiyaci> getSaatlikHemsireIhtiyaci(LocalDateTime tarih) throws SQLException {
        List<SaatlikHemsireIhtiyaci> saatlikIhtiyac = new ArrayList<>();
        List<Birim> aktifBirimler = birimDAO.getAktifBirimler();

        for (int saat = 0; saat < 24; saat++) {
            int toplamIhtiyac = 0;

            for (Birim birim : aktifBirimler) {
                // Belirli saat için kayıtları al
                List<KayitIslem> saatlikKayitlar = kayitIslemDAO.getKayitlarByBirimId(
                        birim.getId(),
                        tarih.withHour(saat).withMinute(0).withSecond(0),
                        tarih.withHour(saat).withMinute(59).withSecond(59)
                );

                // Saat bazlı ihtiyaç hesapla
                int saatlikBirimIhtiyaci = hesaplaSaatlikIhtiyac(saatlikKayitlar);
                toplamIhtiyac += saatlikBirimIhtiyaci;
            }

            saatlikIhtiyac.add(new SaatlikHemsireIhtiyaci(saat, toplamIhtiyac));
        }

        return saatlikIhtiyac;
    }

    /**
     * Belirli bir saat için hemşire ihtiyacını hesaplar.
     */
    private int hesaplaSaatlikIhtiyac(List<KayitIslem> kayitlar) {
        if (kayitlar.isEmpty()) {
            return 1; // Minimum 1 hemşire
        }

        // Basit hesaplama: hasta sayısına ve işlem karmaşıklığına göre
        int hastaSayisi = kayitlar.size();
        double ortalamaKarmasiklik = kayitlar.stream()
                .mapToInt(KayitIslem::getGercekSure)
                .average()
                .orElse(30.0);

        // Her 30 dakikalık işlem için 1 hemşire saati gerekiyor
        double gerekliHemşireSaati = (hastaSayisi * ortalamaKarmasiklik) / 60.0;

        return Math.max(1, (int) Math.ceil(gerekliHemşireSaati));
    }

    /**
     * Saatlik hemşire ihtiyacı için yardımcı sınıf.
     */
    public static class SaatlikHemsireIhtiyaci {
        private int saat;
        private int gerekliHemsire;

        public SaatlikHemsireIhtiyaci(int saat, int gerekliHemsire) {
            this.saat = saat;
            this.gerekliHemsire = gerekliHemsire;
        }

        // Getters
        public int getSaat() { return saat; }
        public int getGerekliHemsire() { return gerekliHemsire; }

        public String getSaatAraligi() {
            return String.format("%02d:00 - %02d:59", saat, saat);
        }
    }
}
