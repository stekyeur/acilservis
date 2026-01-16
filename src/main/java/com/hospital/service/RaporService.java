package com.hospital.service;

import com.hospital.dto.HemsireIhtiyaci;
import com.hospital.dto.IsYukuOzeti;
import com.hospital.dto.YogunlukAnaliziDTO;
import com.hospital.model.Rapor;
import com.hospital.dao.RaporDAO;
import com.hospital.util.ExcelExporter;
import com.hospital.util.PDFExporter;

import java.io.File;
import java.io.IOException;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Rapor Servisi
 *
 * Acil servis raporlarının oluşturulması, yönetimi ve dışa aktarımını sağlar.
 * Asenkron rapor oluşturma için ExecutorService kullanır.
 *
 * Temel işlevler:
 * - Asenkron rapor oluşturma (PDF/Excel formatında)
 * - Rapor listeleme ve filtreleme
 * - Rapor dosyası indirme
 * - Rapor silme ve yeniden oluşturma
 * - Rapor istatistikleri
 *
 * Desteklenen rapor tipleri: GUNLUK, HAFTALIK, AYLIK, OZEL
 * Desteklenen formatlar: PDF, EXCEL
 */
public class RaporService {

    private IsYukuAnalizeService analizeService;
    private HemsireIhtiyaciHesaplamaService hemsireHesaplamaService;
    private RaporDAO raporDAO;
    private ExecutorService executorService;
    private static final String RAPOR_KLASORU = System.getProperty("user.home") + File.separator + "hospital_reports" + File.separator;

    public RaporService() {
        this.analizeService = new IsYukuAnalizeService();
        this.hemsireHesaplamaService = new HemsireIhtiyaciHesaplamaService();
        this.raporDAO = new RaporDAO();
        this.executorService = Executors.newFixedThreadPool(3);
        createReportDirectory();
    }

    private void createReportDirectory() {
        File directory = new File(RAPOR_KLASORU);
        if (!directory.exists()) {
            directory.mkdirs();
        }
    }

    public CompletableFuture<Rapor> createRaporAsync(String raporAdi, String raporTipi, String format,
                                                     LocalDateTime baslangic, LocalDateTime bitis,
                                                     int kullaniciId, boolean detayliAnaliz) {

        return CompletableFuture.supplyAsync(() -> {
            int raporId = 0;
            Rapor rapor = null;
            try {
                rapor = new Rapor(raporAdi, raporTipi, format.toUpperCase(),
                        Timestamp.valueOf(baslangic),
                        Timestamp.valueOf(bitis));

                rapor.setOlusturanKullaniciId(kullaniciId);
                rapor.setDurum("OLUSTURULUYOR");

                if (detayliAnaliz) {
                    rapor.setAciklama("Detaylı analiz - Yoğunluk dağılımı ve saatlik hemşire ihtiyaç analizi dahil");
                }

                raporId = raporDAO.insert(rapor);
                rapor.setId(raporId);

                String dosyaYolu = generateReport(rapor, baslangic, bitis, detayliAnaliz);

                File file = new File(dosyaYolu);
                long dosyaBoyutu = file.exists() ? file.length() : 0;

                rapor.setDosyaYolu(dosyaYolu);
                rapor.setDosyaBoyutu(dosyaBoyutu);
                rapor.setDurum("HAZIR");
                raporDAO.update(rapor);

                return rapor;

            } catch (Exception e) {
                System.err.println("Rapor oluşturulurken hata: " + e.getMessage());
                e.printStackTrace();
                try {
                    if (raporId > 0) {
                        Rapor hataRaporu = new Rapor();
                        hataRaporu.setId(raporId);
                        hataRaporu.setDurum("HATA");
                        hataRaporu.setAciklama("Hata: " + e.getMessage());
                        raporDAO.update(hataRaporu);
                    }
                } catch (SQLException updateEx) {
                    System.err.println("Hata raporu güncellenirken veritabanı hatası: " + updateEx.getMessage());
                }
                throw new RuntimeException("Rapor oluşturma işlemi başarısız oldu: " + e.getMessage(), e);
            }
        }, executorService);
    }

    public CompletableFuture<Rapor> createRaporAsync(String raporAdi, String raporTipi, String format,
                                                     LocalDateTime baslangic, LocalDateTime bitis,
                                                     int kullaniciId) {
        return createRaporAsync(raporAdi, raporTipi, format, baslangic, bitis, kullaniciId, false);
    }

    private String generateReport(Rapor rapor, LocalDateTime baslangic, LocalDateTime bitis, boolean detayliAnaliz)
            throws SQLException, IOException {

        String fileName = generateFileName(rapor, baslangic);
        String dosyaYolu = RAPOR_KLASORU + fileName;

        switch (rapor.getRaporTipi()) {
            case "GUNLUK":
                generateGunlukRapor(rapor, baslangic, dosyaYolu, detayliAnaliz);
                break;
            case "HAFTALIK":
                generateHaftalikRapor(rapor, baslangic, bitis, dosyaYolu, detayliAnaliz);
                break;
            case "AYLIK":
                generateAylikRapor(rapor, baslangic, bitis, dosyaYolu, detayliAnaliz);
                break;
            case "OZEL":
                generateOzelRapor(rapor, baslangic, bitis, dosyaYolu, detayliAnaliz);
                break;
            default:
                throw new IllegalArgumentException("Geçersiz rapor tipi: " + rapor.getRaporTipi());
        }

        return dosyaYolu;
    }

    private void generateGunlukRapor(Rapor rapor, LocalDateTime tarih, String dosyaYolu, boolean detayliAnaliz)
            throws SQLException, IOException {

        List<IsYukuOzeti> gunlukAnaliz = analizeService.getGunlukIsYukuAnalizi(tarih);

        if (detayliAnaliz) {
            List<HemsireIhtiyaciHesaplamaService.SaatlikHemsireIhtiyaci> saatlikHemsireIhtiyaci =
                    analizeService.getSaatlikHemsireIhtiyaci(tarih);
            List<YogunlukAnaliziDTO> yogunlukAnalizi =
                    analizeService.getYogunlukAnalizi(tarih, tarih.withHour(23).withMinute(59).withSecond(59));

            if ("EXCEL".equalsIgnoreCase(rapor.getFormat())) {
                ExcelExporter.exportDetayliGunlukRapor(gunlukAnaliz, saatlikHemsireIhtiyaci, yogunlukAnalizi, dosyaYolu);
            } else if ("PDF".equalsIgnoreCase(rapor.getFormat())) {
                PDFExporter.exportDetayliGunlukRapor(gunlukAnaliz, saatlikHemsireIhtiyaci, yogunlukAnalizi, dosyaYolu);
            }
        } else {
            if ("EXCEL".equalsIgnoreCase(rapor.getFormat())) {
                ExcelExporter.exportIsYukuOzeti(gunlukAnaliz, dosyaYolu);
            } else if ("PDF".equalsIgnoreCase(rapor.getFormat())) {
                PDFExporter.exportIsYukuOzeti(gunlukAnaliz, dosyaYolu);
            }
        }
    }

    private void generateHaftalikRapor(Rapor rapor, LocalDateTime baslangic, LocalDateTime bitis,
                                       String dosyaYolu, boolean detayliAnaliz) throws SQLException, IOException {

        List<HemsireIhtiyaci> hemsireAnaliziHaftalik =
                hemsireHesaplamaService.hesaplaDetayliHemsireIhtiyaci(baslangic, bitis);

        if (detayliAnaliz) {
            List<YogunlukAnaliziDTO> yogunlukAnalizi = analizeService.getYogunlukAnalizi(baslangic, bitis);

            if ("EXCEL".equalsIgnoreCase(rapor.getFormat())) {
                ExcelExporter.exportDetayliHemsireRaporu(hemsireAnaliziHaftalik, yogunlukAnalizi, dosyaYolu);
            } else if ("PDF".equalsIgnoreCase(rapor.getFormat())) {
                PDFExporter.exportDetayliHemsireRaporu(hemsireAnaliziHaftalik, yogunlukAnalizi, dosyaYolu);
            }
        } else {
            if ("EXCEL".equalsIgnoreCase(rapor.getFormat())) {
                ExcelExporter.exportHemsireIhtiyaci(hemsireAnaliziHaftalik, dosyaYolu);
            } else if ("PDF".equalsIgnoreCase(rapor.getFormat())) {
                PDFExporter.exportHemsireIhtiyaci(hemsireAnaliziHaftalik, dosyaYolu);
            }
        }
    }

    private void generateAylikRapor(Rapor rapor, LocalDateTime baslangic, LocalDateTime bitis,
                                    String dosyaYolu, boolean detayliAnaliz) throws SQLException, IOException {

        List<HemsireIhtiyaci> hemsireAnaliziAylik =
                hemsireHesaplamaService.hesaplaDetayliHemsireIhtiyaci(baslangic, bitis);

        if (detayliAnaliz) {
            List<YogunlukAnaliziDTO> yogunlukAnalizi = analizeService.getYogunlukAnalizi(baslangic, bitis);

            if ("EXCEL".equalsIgnoreCase(rapor.getFormat())) {
                ExcelExporter.exportDetayliAylikRapor(hemsireAnaliziAylik, yogunlukAnalizi, dosyaYolu);
            } else if ("PDF".equalsIgnoreCase(rapor.getFormat())) {
                PDFExporter.exportDetayliAylikRapor(hemsireAnaliziAylik, yogunlukAnalizi, dosyaYolu);
            }
        } else {
            if ("EXCEL".equalsIgnoreCase(rapor.getFormat())) {
                ExcelExporter.exportHemsireIhtiyaci(hemsireAnaliziAylik, dosyaYolu);
            } else if ("PDF".equalsIgnoreCase(rapor.getFormat())) {
                PDFExporter.exportHemsireIhtiyaci(hemsireAnaliziAylik, dosyaYolu);
            }
        }
    }

    private void generateOzelRapor(Rapor rapor, LocalDateTime baslangic, LocalDateTime bitis,
                                   String dosyaYolu, boolean detayliAnaliz) throws SQLException, IOException {

        List<HemsireIhtiyaci> hemsireIhtiyaciOzel =
                hemsireHesaplamaService.hesaplaDetayliHemsireIhtiyaci(baslangic, bitis);

        if (detayliAnaliz) {
            List<YogunlukAnaliziDTO> yogunlukAnalizi = analizeService.getYogunlukAnalizi(baslangic, bitis);
            List<IsYukuOzeti> ilkGunAnaliz = analizeService.getGunlukIsYukuAnalizi(baslangic);

            if ("EXCEL".equalsIgnoreCase(rapor.getFormat())) {
                ExcelExporter.exportKapsamliOzelRapor(hemsireIhtiyaciOzel, yogunlukAnalizi, ilkGunAnaliz, dosyaYolu);
            } else if ("PDF".equalsIgnoreCase(rapor.getFormat())) {
                PDFExporter.exportKapsamliOzelRapor(hemsireIhtiyaciOzel, yogunlukAnalizi, ilkGunAnaliz, dosyaYolu);
            }
        } else {
            if ("EXCEL".equalsIgnoreCase(rapor.getFormat())) {
                ExcelExporter.exportHemsireIhtiyaci(hemsireIhtiyaciOzel, dosyaYolu);
            } else if ("PDF".equalsIgnoreCase(rapor.getFormat())) {
                PDFExporter.exportHemsireIhtiyaci(hemsireIhtiyaciOzel, dosyaYolu);
            }
        }
    }

    private String generateFileName(Rapor rapor, LocalDateTime tarih) {
        String prefix = rapor.getRaporTipi().toLowerCase() + "_rapor_";
        String tarihStr = tarih.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        String extension = "pdf".equals(rapor.getFormat().toLowerCase()) ? ".pdf" : ".xlsx";
        return prefix + tarihStr + "_" + System.currentTimeMillis() + extension;
    }

    public List<Rapor> getKullaniciRaporlari(int kullaniciId) throws SQLException {
        return raporDAO.findByKullaniciId(kullaniciId);
    }

    public List<Rapor> getFilteredRaporlar(int kullaniciId, String durum, String tip, String format)
            throws SQLException {
        return raporDAO.findFiltered(kullaniciId, durum, tip, format);
    }

    public File getRaporDosyasi(int raporId, int kullaniciId) throws SQLException {
        Rapor rapor = raporDAO.findById(raporId);

        if (rapor == null) {
            throw new IllegalArgumentException("Rapor bulunamadı");
        }

        if (rapor.getOlusturanKullaniciId() != kullaniciId) {
            throw new SecurityException("Bu rapora erişim yetkiniz yok");
        }

        if (!"HAZIR".equals(rapor.getDurum())) {
            throw new IllegalStateException("Rapor henüz hazır değil");
        }

        File dosya = new File(rapor.getDosyaYolu());
        if (!dosya.exists()) {
            throw new IllegalStateException("Rapor dosyası bulunamadı");
        }

        return dosya;
    }

    public boolean deleteRapor(int raporId, int kullaniciId) throws SQLException {
        Rapor rapor = raporDAO.findById(raporId);

        if (rapor == null) {
            return false;
        }

        if (rapor.getOlusturanKullaniciId() != kullaniciId) {
            throw new SecurityException("Bu raporu silme yetkiniz yok");
        }

        if (rapor.getDosyaYolu() != null) {
            File dosya = new File(rapor.getDosyaYolu());
            if (dosya.exists()) {
                dosya.delete();
            }
        }

        return raporDAO.delete(raporId);
    }

    public CompletableFuture<Rapor> retryRapor(int raporId, int kullaniciId) throws SQLException {
        Rapor rapor = raporDAO.findById(raporId);

        if (rapor == null) {
            throw new IllegalArgumentException("Rapor bulunamadı");
        }

        if (rapor.getOlusturanKullaniciId() != kullaniciId) {
            throw new SecurityException("Bu raporu yeniden oluşturma yetkiniz yok");
        }

        if (rapor.getDosyaYolu() != null) {
            File eskiDosya = new File(rapor.getDosyaYolu());
            if (eskiDosya.exists()) {
                eskiDosya.delete();
            }
        }

        LocalDateTime baslangic = ((Timestamp) rapor.getBaslangicTarihi()).toLocalDateTime();
        LocalDateTime bitis = ((Timestamp) rapor.getBitisTarihi()).toLocalDateTime();
        boolean detayliAnaliz = rapor.getAciklama() != null && rapor.getAciklama().contains("Detaylı analiz");

        return createRaporAsync(rapor.getRaporAdi(), rapor.getRaporTipi(),
                rapor.getFormat(), baslangic, bitis, kullaniciId, detayliAnaliz);
    }

    public void shutdown() {
        if (executorService != null) {
            executorService.shutdown();
        }
    }

    public RaporIstatistikleri getRaporIstatistikleri(int kullaniciId) throws SQLException {
        List<Rapor> raporlar = getKullaniciRaporlari(kullaniciId);

        int toplam = raporlar.size();
        int hazir = 0;
        int olusturuluyor = 0;
        int hata = 0;
        long toplamBoyut = 0;

        for (Rapor rapor : raporlar) {
            switch (rapor.getDurum()) {
                case "HAZIR":
                    hazir++;
                    toplamBoyut += rapor.getDosyaBoyutu();
                    break;
                case "OLUSTURULUYOR":
                    olusturuluyor++;
                    break;
                case "HATA":
                    hata++;
                    break;
            }
        }

        return new RaporIstatistikleri(toplam, hazir, olusturuluyor, hata, toplamBoyut);
    }

    public static class RaporIstatistikleri {
        public final int toplam;
        public final int hazir;
        public final int olusturuluyor;
        public final int hata;
        public final long toplamBoyut;

        public RaporIstatistikleri(int toplam, int hazir, int olusturuluyor, int hata, long toplamBoyut) {
            this.toplam = toplam;
            this.hazir = hazir;
            this.olusturuluyor = olusturuluyor;
            this.hata = hata;
            this.toplamBoyut = toplamBoyut;
        }
    }
}
