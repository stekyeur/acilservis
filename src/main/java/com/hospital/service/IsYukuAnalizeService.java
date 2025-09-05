package com.hospital.service;

import com.hospital.dao.BirimDAO;
import com.hospital.dao.BirimIslemDAO;
import com.hospital.dao.KayitIslemDAO;
import com.hospital.dto.HemsireIhtiyaci;
import com.hospital.dto.IsYukuOzeti;
import com.hospital.dto.YogunlukAnaliziDTO;
import com.hospital.model.Birim;
import com.hospital.model.KayitIslem;
import com.hospital.util.DateUtils;

import java.sql.Date;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Bu sınıf, hastane acil servisindeki iş yükü ve hemşire ihtiyacı analizlerini
 * gerçekleştiren servis işlemlerini içerir.
 */
public class IsYukuAnalizeService {

    private KayitIslemDAO kayitIslemDAO;
    private BirimIslemDAO birimIslemDAO;
    private BirimDAO birimDAO;
    private HemsireIhtiyaciHesaplamaService hemsireHesaplamaService;

    public IsYukuAnalizeService() {
        // DAO sınıflarının örneklerini oluştur (gerçek bir projede DI ile yönetilir)
        this.kayitIslemDAO = new KayitIslemDAO();
        this.birimIslemDAO = new BirimIslemDAO();
        this.birimDAO = new BirimDAO();
        this.hemsireHesaplamaService = new HemsireIhtiyaciHesaplamaService();
    }

    /**
     * Belirtilen tarih için günlük iş yükü analizini saatlik özetler halinde getirir.
     * Bu metot, her saat aralığı için Hasta Sayısı ve Ortalama Bekleme Süresi hesaplar.
     * <p>
     * Önceki versiyonun aksine, veriyi tek seferde saatlere göre gruplandırarak
     * performans artışı sağlanmıştır.
     *
     * @param tarih Analiz yapılacak günün tarihi.
     * @return Saat aralığına göre hasta sayısı ve bekleme süresi içeren özet listesi.
     * @throws SQLException Veritabanı erişim hatası durumunda fırlatılır.
     */
    public List<IsYukuOzeti> getGunlukIsYukuAnalizi(LocalDateTime tarih) throws SQLException {
        // DAO'dan doğrudan veriyi alıyoruz
        List<KayitIslem> gunlukKayitlar = kayitIslemDAO.getGunlukIsYuku(tarih);

        // Verileri saatlere göre gruplandır
        Map<Integer, List<KayitIslem>> saatlikGruplar = gunlukKayitlar.stream()
                .collect(Collectors.groupingBy(k -> k.getKayitZamani().getHour()));

        List<IsYukuOzeti> ozetler = new ArrayList<>();

        // Her saat aralığı için özetleri oluştur
        for (int saat = 0; saat < 24; saat++) {
            List<KayitIslem> saatlikKayitlar = saatlikGruplar.getOrDefault(saat, new ArrayList<>());

            if (!saatlikKayitlar.isEmpty()) {
                long toplamBeklemeSuresi = saatlikKayitlar.stream()
                        .mapToLong(KayitIslem::getGercekSure)
                        .sum();
                int hastaSayisi = saatlikKayitlar.size();
                int ortalamaBeklemeSuresi = (int) (toplamBeklemeSuresi / hastaSayisi);

                String saatAraligi = String.format("%02d:00 - %02d:59", saat, saat);
                ozetler.add(new IsYukuOzeti(saatAraligi, hastaSayisi, ortalamaBeklemeSuresi));
            } else {
                // Eğer bu saat aralığında hasta yoksa 0 değerleriyle ekle
                String saatAraligi = String.format("%02d:00 - %02d:59", saat, saat);
                ozetler.add(new IsYukuOzeti(saatAraligi, 0, 0));
            }
        }

        return ozetler;
    }

    /**
     * Belirtilen tarih aralığı için birim bazlı toplam iş yüküne göre
     * hemşire ihtiyacını hesaplar. Gelişmiş algoritma kullanır.
     *
     * @param baslangic Analiz yapılacak başlangıç tarihi.
     * @param bitis     Analiz yapılacak bitiş tarihi.
     * @return Her gün için gerekli ve mevcut hemşire sayısını içeren liste.
     * @throws SQLException Veritabanı erişim hatası durumunda fırlatılır.
     */
    public List<HemsireIhtiyaci> hesaplaHemsireIhtiyaci(LocalDateTime baslangic, LocalDateTime bitis) throws SQLException {
        // Gelişmiş hesaplama servisini kullan
        return hemsireHesaplamaService.hesaplaDetayliHemsireIhtiyaci(baslangic, bitis);
    }

    /**
     * Belirtilen tarih için saatlik hemşire ihtiyaç dağılımını döner.
     * Detaylı raporlarda kullanım için.
     *
     * @param tarih Analiz yapılacak tarih
     * @return Saatlik hemşire ihtiyaç listesi
     * @throws SQLException Veritabanı erişim hatası durumunda fırlatılır
     */
    public List<HemsireIhtiyaciHesaplamaService.SaatlikHemsireIhtiyaci> getSaatlikHemsireIhtiyaci(LocalDateTime tarih)
            throws SQLException {
        return hemsireHesaplamaService.getSaatlikHemsireIhtiyaci(tarih);
    }

    /**
     * Basit hemşire ihtiyacı hesaplama metodu (geriye uyumluluk için)
     * Eski hesaplama mantığını korur ancak modern yaklaşımlar için uygun değildir.
     *
     * @deprecated Bu metodun yerine {@link #hesaplaHemsireIhtiyaci(LocalDateTime, LocalDateTime)} metodu tercih edilmelidir.
     */
    @Deprecated
    public List<HemsireIhtiyaci> hesaplaBasitHemsireIhtiyaci(LocalDateTime baslangic, LocalDateTime bitis)
            throws SQLException {
        List<HemsireIhtiyaci> ihtiyaclar = new ArrayList<>();
        List<Birim> birimler = birimDAO.getAktifBirimler();

        // Her gün için hesaplama yap
        for (LocalDateTime tarih = baslangic; !tarih.isAfter(bitis); tarih = tarih.plusDays(1)) {

            int toplamIsYukuDk = 0;

            for (Birim birim : birimler) {
                // Her birim için ilgili günün kayıtlarını getir
                List<KayitIslem> birimKayitlari = kayitIslemDAO.getKayitlarByBirimId(birim.getId(), tarih, tarih);

                toplamIsYukuDk += birimKayitlari.stream()
                        .mapToInt(KayitIslem::getGercekSure)
                        .sum();
            }

            // Gerekli hemşire sayısını hesapla (Örn: 1 hemşire 8 saat = 480 dk iş görebilir)
            // Not: 480 dk değeri hardcoded'dur. Gerçek bir uygulamada konfigürasyondan gelmelidir.
            int gerekliHemsire = (int) Math.ceil(toplamIsYukuDk / 480.0);

            // Minimum hemşire sayısını garanti et
            gerekliHemsire = Math.max(gerekliHemsire, 3);

            // Hafta sonu düzeltmesi
            if (isWeekend(tarih)) {
                gerekliHemsire = (int) Math.ceil(gerekliHemsire * 0.8);
            }

            // Mevcut hemşire sayısı (gerçek sistemde veritabanından veya personel yönetim sisteminden gelmeli)
            int mevcutHemsire = isWeekend(tarih) ? 8 : 12;

            HemsireIhtiyaci ihtiyac = new HemsireIhtiyaci();
            ihtiyac.setTarih(Date.valueOf(tarih.toLocalDate()));
            ihtiyac.setGerekliHemsire(gerekliHemsire);
            ihtiyac.setMevcutHemsire(mevcutHemsire);

            ihtiyaclar.add(ihtiyac);
        }

        return ihtiyaclar;
    }

    /**
     * Yoğunluk analizi için en yoğun ve en sakin saatleri bulur.
     *
     * @param baslangic Analiz yapılacak başlangıç tarihi.
     * @param bitis     Analiz yapılacak bitiş tarihi.
     * @return Her gün için yoğunluk analizi verilerini içeren liste.
     * @throws SQLException Veritabanı erişim hatası durumunda fırlatılır.
     */
    public List<YogunlukAnaliziDTO> getYogunlukAnalizi(LocalDateTime baslangic, LocalDateTime bitis)
            throws SQLException {
        List<YogunlukAnaliziDTO> analizler = new ArrayList<>();

        // Her gün için yoğunluk analizi yap
        for (LocalDateTime tarih = baslangic; !tarih.isAfter(bitis); tarih = tarih.plusDays(1)) {
            List<KayitIslem> gunlukKayitlar = kayitIslemDAO.getGunlukIsYuku(tarih);

            // Saatlik yoğunluk hesapla
            Map<Integer, Long> saatlikYogunluk = gunlukKayitlar.stream()
                    .collect(Collectors.groupingBy(
                            k -> k.getKayitZamani().getHour(),
                            Collectors.counting()
                    ));

            // En yoğun saatleri bul
            int peakSaat = saatlikYogunluk.entrySet().stream()
                    .max(Map.Entry.comparingByValue())
                    .map(Map.Entry::getKey)
                    .orElse(12); // varsayılan öğlen

            long peakHastaSayisi = saatlikYogunluk.getOrDefault(peakSaat, 0L);

            // En sakin saatleri bul
            int sakinSaat = saatlikYogunluk.entrySet().stream()
                    .min(Map.Entry.comparingByValue())
                    .map(Map.Entry::getKey)
                    .orElse(4); // varsayılan sabah 4

            long sakinHastaSayisi = saatlikYogunluk.getOrDefault(sakinSaat, 0L);

            YogunlukAnaliziDTO analiz = new YogunlukAnaliziDTO(
                    Date.valueOf(tarih.toLocalDate()),
                    peakSaat,
                    (int) peakHastaSayisi,
                    sakinSaat,
                    (int) sakinHastaSayisi,
                    gunlukKayitlar.size()
            );

            analizler.add(analiz);
        }

        return analizler;
    }

    /**
     * Belirtilen zaman aralığında kritik olarak işaretlenmiş kayıtları döndürür.
     * Bu metot, kritik durumları kendisi belirlemez, sadece veritabanında
     * "kritik" olarak işaretlenmiş kayıtları filtreleyerek getirir.
     *
     * @param start başlangıç tarihi ve saati
     * @param end bitiş tarihi ve saati
     * @return Kritik olarak işaretlenmiş kayıtların listesi.
     * @throws SQLException Veritabanı erişim hatası durumunda fırlatılır.
     */
    public List<YogunlukAnaliziDTO> getKritikDurumAnalizi(LocalDateTime start, LocalDateTime end) throws SQLException {
        System.out.println("Kritik durum analizi yapılıyor. Başlangıç: " + start + ", Bitiş: " + end);

        // DAO'dan doğrudan kritik olarak işaretlenmiş kayıtları çekiyoruz
        List<KayitIslem> kritikKayitlar = kayitIslemDAO.getKritikDurumKayitlari(start, end);

        // Bu kayıtlardan YogunlukAnaliziDTO listesi oluşturulacak
        List<YogunlukAnaliziDTO> analizler = kritikKayitlar.stream()
                .collect(Collectors.groupingBy(k -> k.getKayitZamani().toLocalDate()))
                .entrySet().stream()
                .map(entry -> {
                    java.time.LocalDate date = entry.getKey();
                    List<KayitIslem> gunlukKritikler = entry.getValue();

                    Map<Integer, Long> saatlikYogunluk = gunlukKritikler.stream()
                            .collect(Collectors.groupingBy(
                                    k -> k.getKayitZamani().getHour(),
                                    Collectors.counting()
                            ));

                    int peakSaat = saatlikYogunluk.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse(12);
                    long peakHastaSayisi = saatlikYogunluk.getOrDefault(peakSaat, 0L);

                    int sakinSaat = saatlikYogunluk.entrySet().stream().min(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse(4);
                    long sakinHastaSayisi = saatlikYogunluk.getOrDefault(sakinSaat, 0L);

                    return new YogunlukAnaliziDTO(
                            Date.valueOf(date),
                            peakSaat,
                            (int) peakHastaSayisi,
                            sakinSaat,
                            (int) sakinHastaSayisi,
                            gunlukKritikler.size()
                    );
                })
                .collect(Collectors.toList());

        return analizler;
    }

    /**
     * Hafta sonu kontrolü
     */
    private boolean isWeekend(LocalDateTime tarih) {
        int dayOfWeek = tarih.getDayOfWeek().getValue();
        return dayOfWeek == 6 || dayOfWeek == 7; // Cumartesi = 6, Pazar = 7
    }

    // YogunlukAnalizi sınıfı ayrı bir DTO olarak taşındı.
}
