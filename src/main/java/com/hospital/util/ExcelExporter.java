package com.hospital.util;

import com.hospital.dto.HemsireIhtiyaci;
import com.hospital.dto.IsYukuOzeti;
import com.hospital.dto.YogunlukAnaliziDTO;
import com.hospital.service.HemsireIhtiyaciHesaplamaService;
import com.hospital.service.IsYukuAnalizeService;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.FileOutputStream;
import java.io.IOException;
import java.util.List;

/**
 * Apache POI kütüphanesini kullanarak Excel dosyası oluşturma ve
 * veri aktarma işlemlerini gerçekleştirir.
 */
public class ExcelExporter {

    /**
     * İş yükü özetini Excel dosyasına aktarır.
     *
     * @param data Aktarılacak IsYukuOzeti listesi.
     * @param fileName Oluşturulacak dosyanın tam yolu.
     * @throws IOException Dosya yazma hatası durumunda fırlatılır.
     */
    public static void exportIsYukuOzeti(List<IsYukuOzeti> data, String fileName) throws IOException {
        System.out.println("Excel raporu oluşturuluyor: " + fileName);

        try (Workbook workbook = new XSSFWorkbook();
             FileOutputStream fileOut = new FileOutputStream(fileName)) {

            Sheet sheet = workbook.createSheet("İş Yükü Özeti");

            // Yardımcı metodu kullanarak verileri sayfaya yaz
            exportIsYukuOzetiToSheet(workbook, sheet, data);

            // Dosyaya yaz
            workbook.write(fileOut);
            System.out.println("Excel raporu başarıyla oluşturuldu.");

        } catch (IOException e) {
            System.err.println("Excel dosyası oluşturulurken hata: " + e.getMessage());
            throw e;
        }
    }

    /**
     * Hemşire ihtiyacı raporunu Excel dosyasına aktarır.
     *
     * @param data Aktarılacak HemsireIhtiyaci listesi.
     * @param fileName Oluşturulacak dosyanın tam yolu.
     * @throws IOException Dosya yazma hatası durumunda fırlatılır.
     */
    public static void exportHemsireIhtiyaci(List<HemsireIhtiyaci> data, String fileName) throws IOException {
        System.out.println("Hemşire ihtiyacı raporu oluşturuluyor: " + fileName);

        try (Workbook workbook = new XSSFWorkbook();
             FileOutputStream fileOut = new FileOutputStream(fileName)) {

            Sheet sheet = workbook.createSheet("Hemşire İhtiyacı");

            // Yardımcı metodu kullanarak verileri sayfaya yaz
            exportHemsireIhtiyaciToSheet(workbook, sheet, data);

            // Dosyaya yaz
            workbook.write(fileOut);
            System.out.println("Hemşire ihtiyacı Excel raporu başarıyla oluşturuldu.");

        } catch (IOException e) {
            System.err.println("Excel dosyası oluşturulurken hata: " + e.getMessage());
            throw e;
        }
    }

    /**
     * Detaylı günlük raporu Excel'e aktarır.
     */
    public static void exportDetayliGunlukRapor(List<IsYukuOzeti> gunlukAnaliz,
                                                List<HemsireIhtiyaciHesaplamaService.SaatlikHemsireIhtiyaci> saatlikHemsireIhtiyaci,
                                                List<YogunlukAnaliziDTO> yogunlukAnalizi,
                                                String fileName) throws IOException {
        System.out.println("Detaylı günlük Excel raporu oluşturuluyor: " + fileName);
        try (Workbook workbook = new XSSFWorkbook();
             FileOutputStream fileOut = new FileOutputStream(fileName)) {

            // Sayfa 1: Günlük İş Yükü Özeti
            Sheet sheet1 = workbook.createSheet("Günlük İş Yükü Özeti");
            exportIsYukuOzetiToSheet(workbook, sheet1, gunlukAnaliz);

            // Sayfa 2: Saatlik Hemşire İhtiyacı
            Sheet sheet2 = workbook.createSheet("Saatlik Hemşire İhtiyacı");
            exportSaatlikHemsireIhtiyaciToSheet(workbook, sheet2, saatlikHemsireIhtiyaci);

            // Sayfa 3: Yoğunluk Analizi
            Sheet sheet3 = workbook.createSheet("Yoğunluk Analizi");
            exportYogunlukAnaliziToSheet(workbook, sheet3, yogunlukAnalizi);

            workbook.write(fileOut);
            System.out.println("Detaylı günlük Excel raporu başarıyla oluşturuldu.");
        }
    }

    /**
     * Detaylı hemşire raporunu Excel'e aktarır.
     */
    public static void exportDetayliHemsireRaporu(List<HemsireIhtiyaci> hemsireIhtiyaci,
                                                  List<YogunlukAnaliziDTO> yogunlukAnalizi,
                                                  String fileName) throws IOException {
        System.out.println("Detaylı hemşire Excel raporu oluşturuluyor: " + fileName);
        try (Workbook workbook = new XSSFWorkbook();
             FileOutputStream fileOut = new FileOutputStream(fileName)) {

            // Sayfa 1: Hemşire İhtiyacı
            Sheet sheet1 = workbook.createSheet("Hemşire İhtiyacı");
            exportHemsireIhtiyaciToSheet(workbook, sheet1, hemsireIhtiyaci);

            // Sayfa 2: Yoğunluk Analizi
            Sheet sheet2 = workbook.createSheet("Yoğunluk Analizi");
            exportYogunlukAnaliziToSheet(workbook, sheet2, yogunlukAnalizi);

            workbook.write(fileOut);
            System.out.println("Detaylı hemşire Excel raporu başarıyla oluşturuldu.");
        }
    }

    /**
     * Detaylı aylık raporu Excel'e aktarır.
     */
    public static void exportDetayliAylikRapor(List<HemsireIhtiyaci> hemsireIhtiyaci,
                                               List<YogunlukAnaliziDTO> yogunlukAnalizi,
                                               String fileName) throws IOException {
        System.out.println("Detaylı aylık Excel raporu oluşturuluyor: " + fileName);
        try (Workbook workbook = new XSSFWorkbook();
             FileOutputStream fileOut = new FileOutputStream(fileName)) {

            // Sayfa 1: Aylık Hemşire İhtiyacı
            Sheet sheet1 = workbook.createSheet("Aylık Hemşire İhtiyacı");
            exportHemsireIhtiyaciToSheet(workbook, sheet1, hemsireIhtiyaci);

            // Sayfa 2: Aylık Yoğunluk Analizi
            Sheet sheet2 = workbook.createSheet("Aylık Yoğunluk Analizi");
            exportYogunlukAnaliziToSheet(workbook, sheet2, yogunlukAnalizi);

            workbook.write(fileOut);
            System.out.println("Detaylı aylık Excel raporu başarıyla oluşturuldu.");
        }
    }

    /**
     * Kapsamlı özel raporu Excel'e aktarır.
     */
    public static void exportKapsamliOzelRapor(List<HemsireIhtiyaci> hemsireIhtiyaci,
                                               List<YogunlukAnaliziDTO> yogunlukAnalizi,
                                               List<IsYukuOzeti> ilkGunAnaliz,
                                               String fileName) throws IOException {
        System.out.println("Kapsamlı özel Excel raporu oluşturuluyor: " + fileName);
        try (Workbook workbook = new XSSFWorkbook();
             FileOutputStream fileOut = new FileOutputStream(fileName)) {

            // Sayfa 1: Hemşire İhtiyacı
            Sheet sheet1 = workbook.createSheet("Hemşire İhtiyacı");
            exportHemsireIhtiyaciToSheet(workbook, sheet1, hemsireIhtiyaci);

            // Sayfa 2: Yoğunluk Analizi
            Sheet sheet2 = workbook.createSheet("Yoğunluk Analizi");
            exportYogunlukAnaliziToSheet(workbook, sheet2, yogunlukAnalizi);

            // Sayfa 3: İlk Gün İş Yükü Özeti
            Sheet sheet3 = workbook.createSheet("İlk Gün İş Yükü Özeti");
            exportIsYukuOzetiToSheet(workbook, sheet3, ilkGunAnaliz);

            workbook.write(fileOut);
            System.out.println("Kapsamlı özel Excel raporu başarıyla oluşturuldu.");
        }
    }

    // Ortak yardımcı metotlar

    private static void exportIsYukuOzetiToSheet(Workbook workbook, Sheet sheet, List<IsYukuOzeti> data) {
        Font headerFont = workbook.createFont();
        headerFont.setBold(true);
        headerFont.setColor(IndexedColors.WHITE.getIndex());
        CellStyle headerCellStyle = workbook.createCellStyle();
        headerCellStyle.setFont(headerFont);
        headerCellStyle.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
        headerCellStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

        Row headerRow = sheet.createRow(0);
        String[] headers = {"Saat Aralığı", "Hasta Sayısı", "Ortalama Bekleme (dk)"};
        for (int i = 0; i < headers.length; i++) {
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(headerCellStyle);
        }

        int rowNum = 1;
        for (IsYukuOzeti ozet : data) {
            Row row = sheet.createRow(rowNum++);
            row.createCell(0).setCellValue(ozet.getSaatAraligi());
            row.createCell(1).setCellValue(ozet.getHastaSayisi());
            row.createCell(2).setCellValue(ozet.getOrtalamaBeklemeSuresi());
        }

        for (int i = 0; i < headers.length; i++) {
            sheet.autoSizeColumn(i);
        }
    }

    private static void exportHemsireIhtiyaciToSheet(Workbook workbook, Sheet sheet, List<HemsireIhtiyaci> data) {
        Font headerFont = workbook.createFont();
        headerFont.setBold(true);
        headerFont.setColor(IndexedColors.WHITE.getIndex());
        CellStyle headerCellStyle = workbook.createCellStyle();
        headerCellStyle.setFont(headerFont);
        headerCellStyle.setFillForegroundColor(IndexedColors.DARK_GREEN.getIndex());
        headerCellStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

        Row headerRow = sheet.createRow(0);
        String[] headers = {"Tarih", "Gerekli Hemşire Sayısı", "Mevcut Hemşire Sayısı"};
        for (int i = 0; i < headers.length; i++) {
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(headerCellStyle);
        }

        int rowNum = 1;
        for (HemsireIhtiyaci ihtiyac : data) {
            Row row = sheet.createRow(rowNum++);
            row.createCell(0).setCellValue(ihtiyac.getTarih().toString());
            row.createCell(1).setCellValue(ihtiyac.getGerekliHemsire());
            row.createCell(2).setCellValue(ihtiyac.getMevcutHemsire());
        }

        for (int i = 0; i < headers.length; i++) {
            sheet.autoSizeColumn(i);
        }
    }

    private static void exportSaatlikHemsireIhtiyaciToSheet(Workbook workbook, Sheet sheet, List<HemsireIhtiyaciHesaplamaService.SaatlikHemsireIhtiyaci> data) {
        Font headerFont = workbook.createFont();
        headerFont.setBold(true);
        headerFont.setColor(IndexedColors.WHITE.getIndex());
        CellStyle headerCellStyle = workbook.createCellStyle();
        headerCellStyle.setFont(headerFont);
        headerCellStyle.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
        headerCellStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

        Row headerRow = sheet.createRow(0);
        String[] headers = {"Saat Aralığı", "Gerekli Hemşire Sayısı"};
        for (int i = 0; i < headers.length; i++) {
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(headerCellStyle);
        }

        int rowNum = 1;
        for (HemsireIhtiyaciHesaplamaService.SaatlikHemsireIhtiyaci ihtiyac : data) {
            Row row = sheet.createRow(rowNum++);
            row.createCell(0).setCellValue(ihtiyac.getSaatAraligi());
            row.createCell(1).setCellValue(ihtiyac.getGerekliHemsire());
        }

        for (int i = 0; i < headers.length; i++) {
            sheet.autoSizeColumn(i);
        }
    }

    private static void exportYogunlukAnaliziToSheet(Workbook workbook, Sheet sheet, List<YogunlukAnaliziDTO> data) {
        Font headerFont = workbook.createFont();
        headerFont.setBold(true);
        headerFont.setColor(IndexedColors.WHITE.getIndex());
        CellStyle headerCellStyle = workbook.createCellStyle();
        headerCellStyle.setFont(headerFont);
        headerCellStyle.setFillForegroundColor(IndexedColors.ORANGE.getIndex());
        headerCellStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

        Row headerRow = sheet.createRow(0);
        String[] headers = {"Tarih", "Zirve Saat", "Zirve Hasta Sayısı", "Sakin Saat", "Sakin Hasta Sayısı", "Toplam Günlük Hasta"};
        for (int i = 0; i < headers.length; i++) {
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(headerCellStyle);
        }

        int rowNum = 1;
        for (YogunlukAnaliziDTO analiz : data) {
            Row row = sheet.createRow(rowNum++);
            row.createCell(0).setCellValue(analiz.getTarih().toString());
            row.createCell(1).setCellValue(analiz.getPeakSaatText());
            row.createCell(2).setCellValue(analiz.getPeakHastaSayisi());
            row.createCell(3).setCellValue(analiz.getSakinSaatText());
            row.createCell(4).setCellValue(analiz.getSakinHastaSayisi());
            row.createCell(5).setCellValue(analiz.getToplamGunlukHasta());
        }

        for (int i = 0; i < headers.length; i++) {
            sheet.autoSizeColumn(i);
        }
    }
}
