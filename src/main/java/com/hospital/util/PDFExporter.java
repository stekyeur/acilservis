package com.hospital.util;

import com.hospital.dto.HemsireIhtiyaci;
import com.hospital.dto.IsYukuOzeti;
import com.hospital.dto.YogunlukAnaliziDTO;
import com.hospital.service.HemsireIhtiyaciHesaplamaService;
import com.itextpdf.text.*;
import com.itextpdf.text.pdf.*;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.List;

/**
 * iText kütüphanesini kullanarak PDF dosyası oluşturma ve
 * veri aktarma işlemlerini gerçekleştirir.
 */
public class PDFExporter {

    // Türkçe karakterler için font ayarı kaldırıldı, standart font kullanılıyor.

    /**
     * İş yükü özetini PDF dosyasına aktarır.
     *
     * @param data Aktarılacak IsYukuOzeti listesi.
     * @param fileName Oluşturulacak dosyanın tam yolu.
     * @throws IOException Dosya yazma hatası durumunda fırlatılır.
     */
    public static void exportIsYukuOzeti(List<IsYukuOzeti> data, String fileName) throws IOException {
        System.out.println("PDF raporu oluşturuluyor: " + fileName);
        Document document = new Document();
        try {
            PdfWriter.getInstance(document, new FileOutputStream(fileName));
            document.open();
            addTitleAndTableToDocument(document, "İş Yükü Özeti Raporu",
                    new String[]{"Saat Aralığı", "Hasta Sayısı", "Ortalama Bekleme (dk)"}, data,
                    (table, font, d) -> {
                        for (IsYukuOzeti ozet : d) {
                            table.addCell(new Phrase(ozet.getSaatAraligi(), font));
                            table.addCell(new Phrase(String.valueOf(ozet.getHastaSayisi()), font));
                            table.addCell(new Phrase(String.valueOf(ozet.getOrtalamaBeklemeSuresi()), font));
                        }
                    });
        } catch (DocumentException e) {
            System.err.println("PDF dokümanı oluşturulurken hata: " + e.getMessage());
            throw new IOException(e);
        } finally {
            if (document.isOpen()) {
                document.close();
            }
        }
    }

    /**
     * Hemşire ihtiyacı raporunu PDF dosyasına aktarır.
     *
     * @param data Aktarılacak HemsireIhtiyaci listesi.
     * @param fileName Oluşturulacak dosyanın tam yolu.
     * @throws IOException Dosya yazma hatası durumunda fırlatılır.
     */
    public static void exportHemsireIhtiyaci(List<HemsireIhtiyaci> data, String fileName) throws IOException {
        System.out.println("Hemşire ihtiyacı PDF raporu oluşturuluyor: " + fileName);
        Document document = new Document();
        try {
            PdfWriter.getInstance(document, new FileOutputStream(fileName));
            document.open();
            addTitleAndTableToDocument(document, "Hemşire İhtiyacı Raporu",
                    new String[]{"Tarih", "Gerekli Hemşire Sayısı", "Mevcut Hemşire Sayısı"}, data,
                    (table, font, d) -> {
                        for (HemsireIhtiyaci ihtiyac : d) {
                            table.addCell(new Phrase(ihtiyac.getTarih().toString(), font));
                            table.addCell(new Phrase(String.valueOf(ihtiyac.getGerekliHemsire()), font));
                            table.addCell(new Phrase(String.valueOf(ihtiyac.getMevcutHemsire()), font));
                        }
                    });
        } catch (DocumentException e) {
            System.err.println("PDF dokümanı oluşturulurken hata: " + e.getMessage());
            throw new IOException(e);
        } finally {
            if (document.isOpen()) {
                document.close();
            }
        }
    }

    /**
     * Detaylı günlük raporu PDF'e aktarır.
     */
    public static void exportDetayliGunlukRapor(List<IsYukuOzeti> gunlukAnaliz,
                                                List<HemsireIhtiyaciHesaplamaService.SaatlikHemsireIhtiyaci> saatlikHemsireIhtiyaci,
                                                List<YogunlukAnaliziDTO> yogunlukAnalizi,
                                                String fileName) throws IOException {
        System.out.println("Detaylı günlük PDF raporu oluşturuluyor: " + fileName);
        Document document = new Document();
        try {
            PdfWriter.getInstance(document, new FileOutputStream(fileName));
            document.open();

            // "Günlük İş Yükü Özeti" tablosu (IsYukuOzeti'ne göre düzeltildi)
            addTitleAndTableToDocument(document, "Günlük İş Yükü Özeti",
                    new String[]{"Saat Aralığı", "Hasta Sayısı", "Ortalama Bekleme (dk)"}, gunlukAnaliz,
                    (table, font, d) -> {
                        for (IsYukuOzeti ozet : d) {
                            table.addCell(new Phrase(ozet.getSaatAraligi(), font));
                            table.addCell(new Phrase(String.valueOf(ozet.getHastaSayisi()), font));
                            table.addCell(new Phrase(String.valueOf(ozet.getOrtalamaBeklemeSuresi()), font));
                        }
                    });

            // "Saatlik Hemşire İhtiyacı" tablosu (HemsireIhtiyaciHesaplamaService.SaatlikHemsireIhtiyaci'na göre düzeltildi)
            addTitleAndTableToDocument(document, "Saatlik Hemşire İhtiyacı",
                    new String[]{"Saat Aralığı", "Gerekli Hemşire Sayısı"}, saatlikHemsireIhtiyaci,
                    (table, font, d) -> {
                        for (HemsireIhtiyaciHesaplamaService.SaatlikHemsireIhtiyaci ihtiyac : d) {
                            table.addCell(new Phrase(ihtiyac.getSaatAraligi(), font));
                            table.addCell(new Phrase(String.valueOf(ihtiyac.getGerekliHemsire()), font));
                        }
                    });

            // "Yoğunluk Analizi" tablosu (YogunlukAnaliziDTO'ya göre düzeltildi)
            addTitleAndTableToDocument(document, "Yoğunluk Analizi",
                    new String[]{"Tarih", "Toplam Günlük Hasta"}, yogunlukAnalizi,
                    (table, font, d) -> {
                        for (YogunlukAnaliziDTO analiz : d) {
                            table.addCell(new Phrase(analiz.getTarih().toString(), font));
                            table.addCell(new Phrase(String.valueOf(analiz.getToplamGunlukHasta()), font));
                        }
                    });

        } catch (DocumentException e) {
            System.err.println("PDF dokümanı oluşturulurken hata: " + e.getMessage());
            throw new IOException(e);
        } finally {
            if (document.isOpen()) {
                document.close();
            }
        }
    }


    /**
     * Detaylı hemşire raporunu PDF'e aktarır.
     */
    public static void exportDetayliHemsireRaporu(List<HemsireIhtiyaci> hemsireIhtiyaci,
                                                  List<YogunlukAnaliziDTO> yogunlukAnalizi,
                                                  String fileName) throws IOException {
        System.out.println("Detaylı hemşire PDF raporu oluşturuluyor: " + fileName);
        Document document = new Document();
        try {
            PdfWriter.getInstance(document, new FileOutputStream(fileName));
            document.open();

            addTitleAndTableToDocument(document, "Hemşire İhtiyacı",
                    new String[]{"Tarih", "Gerekli Hemşire Sayısı", "Mevcut Hemşire Sayısı"}, hemsireIhtiyaci,
                    (table, font, d) -> {
                        for (HemsireIhtiyaci ihtiyac : d) {
                            table.addCell(new Phrase(ihtiyac.getTarih().toString(), font));
                            table.addCell(new Phrase(String.valueOf(ihtiyac.getGerekliHemsire()), font));
                            table.addCell(new Phrase(String.valueOf(ihtiyac.getMevcutHemsire()), font));
                        }
                    });

            addTitleAndTableToDocument(document, "Yoğunluk Analizi",
                    new String[]{"Tarih", "Zirve Saat", "Zirve Hasta Sayısı", "Sakin Saat", "Sakin Hasta Sayısı", "Toplam Günlük Hasta"}, yogunlukAnalizi,
                    (table, font, d) -> {
                        for (YogunlukAnaliziDTO analiz : d) {
                            table.addCell(new Phrase(analiz.getTarih().toString(), font));
                            table.addCell(new Phrase(analiz.getPeakSaatText(), font));
                            table.addCell(new Phrase(String.valueOf(analiz.getPeakHastaSayisi()), font));
                            table.addCell(new Phrase(analiz.getSakinSaatText(), font));
                            table.addCell(new Phrase(String.valueOf(analiz.getSakinHastaSayisi()), font));
                            table.addCell(new Phrase(String.valueOf(analiz.getToplamGunlukHasta()), font));
                        }
                    });

        } catch (DocumentException e) {
            System.err.println("PDF dokümanı oluşturulurken hata: " + e.getMessage());
            throw new IOException(e);
        } finally {
            if (document.isOpen()) {
                document.close();
            }
        }
    }

    /**
     * Detaylı aylık raporu PDF'e aktarır.
     */
    public static void exportDetayliAylikRapor(List<HemsireIhtiyaci> hemsireIhtiyaci,
                                               List<YogunlukAnaliziDTO> yogunlukAnalizi,
                                               String fileName) throws IOException {
        System.out.println("Detaylı aylık PDF raporu oluşturuluyor: " + fileName);
        Document document = new Document();
        try {
            PdfWriter.getInstance(document, new FileOutputStream(fileName));
            document.open();

            addTitleAndTableToDocument(document, "Aylık Hemşire İhtiyacı",
                    new String[]{"Tarih", "Gerekli Hemşire Sayısı", "Mevcut Hemşire Sayısı"}, hemsireIhtiyaci,
                    (table, font, d) -> {
                        for (HemsireIhtiyaci ihtiyac : d) {
                            table.addCell(new Phrase(ihtiyac.getTarih().toString(), font));
                            table.addCell(new Phrase(String.valueOf(ihtiyac.getGerekliHemsire()), font));
                            table.addCell(new Phrase(String.valueOf(ihtiyac.getMevcutHemsire()), font));
                        }
                    });

            addTitleAndTableToDocument(document, "Aylık Yoğunluk Analizi",
                    new String[]{"Tarih", "Zirve Saat", "Zirve Hasta Sayısı", "Sakin Saat", "Sakin Hasta Sayısı", "Toplam Günlük Hasta"}, yogunlukAnalizi,
                    (table, font, d) -> {
                        for (YogunlukAnaliziDTO analiz : d) {
                            table.addCell(new Phrase(analiz.getTarih().toString(), font));
                            table.addCell(new Phrase(analiz.getPeakSaatText(), font));
                            table.addCell(new Phrase(String.valueOf(analiz.getPeakHastaSayisi()), font));
                            table.addCell(new Phrase(analiz.getSakinSaatText(), font));
                            table.addCell(new Phrase(String.valueOf(analiz.getSakinHastaSayisi()), font));
                            table.addCell(new Phrase(String.valueOf(analiz.getToplamGunlukHasta()), font));
                        }
                    });

        } catch (DocumentException e) {
            System.err.println("PDF dokümanı oluşturulurken hata: " + e.getMessage());
            throw new IOException(e);
        } finally {
            if (document.isOpen()) {
                document.close();
            }
        }
    }

    /**
     * Kapsamlı özel raporu PDF'e aktarır.
     */
    public static void exportKapsamliOzelRapor(List<HemsireIhtiyaci> hemsireIhtiyaci,
                                               List<YogunlukAnaliziDTO> yogunlukAnalizi,
                                               List<IsYukuOzeti> ilkGunAnaliz,
                                               String fileName) throws IOException {
        System.out.println("Kapsamlı özel PDF raporu oluşturuluyor: " + fileName);
        Document document = new Document();
        try {
            PdfWriter.getInstance(document, new FileOutputStream(fileName));
            document.open();

            addTitleAndTableToDocument(document, "Hemşire İhtiyacı",
                    new String[]{"Tarih", "Gerekli Hemşire Sayısı", "Mevcut Hemşire Sayısı"}, hemsireIhtiyaci,
                    (table, font, d) -> {
                        for (HemsireIhtiyaci ihtiyac : d) {
                            table.addCell(new Phrase(ihtiyac.getTarih().toString(), font));
                            table.addCell(new Phrase(String.valueOf(ihtiyac.getGerekliHemsire()), font));
                            table.addCell(new Phrase(String.valueOf(ihtiyac.getMevcutHemsire()), font));
                        }
                    });

            addTitleAndTableToDocument(document, "Yoğunluk Analizi",
                    new String[]{"Tarih", "Zirve Saat", "Zirve Hasta Sayısı", "Sakin Saat", "Sakin Hasta Sayısı", "Toplam Günlük Hasta"}, yogunlukAnalizi,
                    (table, font, d) -> {
                        for (YogunlukAnaliziDTO analiz : d) {
                            table.addCell(new Phrase(analiz.getTarih().toString(), font));
                            table.addCell(new Phrase(analiz.getPeakSaatText(), font));
                            table.addCell(new Phrase(String.valueOf(analiz.getPeakHastaSayisi()), font));
                            table.addCell(new Phrase(analiz.getSakinSaatText(), font));
                            table.addCell(new Phrase(String.valueOf(analiz.getSakinHastaSayisi()), font));
                            table.addCell(new Phrase(String.valueOf(analiz.getToplamGunlukHasta()), font));
                        }
                    });

            addTitleAndTableToDocument(document, "İlk Gün İş Yükü Özeti",
                    new String[]{"Saat Aralığı", "Hasta Sayısı", "Ortalama Bekleme (dk)"}, ilkGunAnaliz,
                    (table, font, d) -> {
                        for (IsYukuOzeti ozet : d) {
                            table.addCell(new Phrase(ozet.getSaatAraligi(), font));
                            table.addCell(new Phrase(String.valueOf(ozet.getHastaSayisi()), font));
                            table.addCell(new Phrase(String.valueOf(ozet.getOrtalamaBeklemeSuresi()), font));
                        }
                    });

        } catch (DocumentException e) {
            System.err.println("PDF dokümanı oluşturulurken hata: " + e.getMessage());
            throw new IOException(e);
        } finally {
            if (document.isOpen()) {
                document.close();
            }
        }
    }

    @FunctionalInterface
    private interface DataExporter<T> {
        void export(PdfPTable table, Font font, List<T> data) throws DocumentException;
    }

    private static <T> void addTitleAndTableToDocument(Document document, String titleText, String[] headers, List<T> data, DataExporter<T> exporter) throws DocumentException, IOException {
        Font titleFont = new Font(Font.FontFamily.HELVETICA, 18, Font.BOLD);
        Paragraph title = new Paragraph(titleText, titleFont);
        title.setAlignment(Element.ALIGN_CENTER);
        document.add(title);
        document.add(Chunk.NEWLINE);

        PdfPTable table = new PdfPTable(headers.length);
        table.setWidthPercentage(100);
        table.setSpacingBefore(10f);
        table.setSpacingAfter(10f);

        Font headerFont = new Font(Font.FontFamily.HELVETICA, 12, Font.BOLD);
        for (String header : headers) {
            PdfPCell cell = new PdfPCell(new Phrase(header, headerFont));
            cell.setBackgroundColor(BaseColor.GRAY);
            table.addCell(cell);
        }

        Font dataFont = new Font(Font.FontFamily.HELVETICA, 10);
        exporter.export(table, dataFont, data);

        document.add(table);
        document.add(Chunk.NEWLINE);
    }
}
