package com.hospital.servlet;

import com.hospital.dto.HemsireIhtiyaci;
import com.hospital.dto.IsYukuOzeti;
import com.hospital.service.IsYukuAnalizeService;
import com.hospital.service.RaporService;
import com.hospital.util.DateUtils;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Rapor Servlet
 *
 * Acil servis raporlama işlemlerini yöneten servlet.
 * Kullanıcıların rapor oluşturma, listeleme, indirme ve silme işlemlerini gerçekleştirir.
 *
 * Desteklenen action parametreleri:
 * - gunluk: Günlük iş yükü raporu görüntüleme
 * - haftalik: Haftalık hemşire ihtiyacı raporu
 * - aylik: Aylık hemşire ihtiyacı raporu
 * - ozel: Özel tarih aralığı raporu
 * - list: Kullanıcının raporlarını listeleme
 * - indir: Rapor dosyası indirme (PDF/Excel)
 * - sil: Rapor silme
 *
 * POST istekleri ile yeni rapor oluşturma işlemi asenkron olarak gerçekleştirilir.
 */
public class RaporServlet extends HttpServlet {

    private RaporService raporService;
    private IsYukuAnalizeService analizeService;

    @Override
    public void init() throws ServletException {
        raporService = new RaporService();
        analizeService = new IsYukuAnalizeService();
    }

    private int getKullaniciIdFromSession(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("kullaniciId") == null) {
            request.setAttribute("errorMessage", "Oturum bulunamadı veya kullanıcı girişi yapılmamış.");
            request.getRequestDispatcher("/login.jsp").forward(request, response);
            return -1;
        }
        return (Integer) session.getAttribute("kullaniciId");
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String action = request.getParameter("action");
        int kullaniciId = getKullaniciIdFromSession(request, response);
        if (kullaniciId == -1) return;

        try {
            switch (action != null ? action : "") {
                case "gunluk":
                    handleGunlukRapor(request, response);
                    break;
                case "haftalik":
                    handleHaftalikRapor(request, response);
                    break;
                case "aylik":
                    handleAylikRapor(request, response);
                    break;
                case "ozel":
                    handleOzelRapor(request, response);
                    break;
                case "list":
                    request.setAttribute("raporlar", raporService.getKullaniciRaporlari(kullaniciId));
                    request.getRequestDispatcher("/rapor-listele.jsp").forward(request, response);
                    break;
                case "indir":
                    handleIndirRapor(request, response, kullaniciId);
                    break;
                case "sil":
                    handleSilRapor(request, response, kullaniciId);
                    break;
                default:
                    request.getRequestDispatcher("/rapor-form.jsp").forward(request, response);
            }
        } catch (SQLException e) {
            throw new ServletException("Veritabanı hatası", e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        int kullaniciId = getKullaniciIdFromSession(request, response);
        if (kullaniciId == -1) return;

        String raporTipi = request.getParameter("raporTipi");
        String format = request.getParameter("format");
        String baslangicStr = request.getParameter("baslangic");
        String bitisStr = request.getParameter("bitis");
        String raporAdi = request.getParameter("raporAdi");

        try {
            LocalDateTime baslangic = baslangicStr != null && !baslangicStr.isEmpty() ?
                    LocalDateTime.parse(baslangicStr + "T00:00:00") : DateUtils.getStartOfDaysAgo(1);
            LocalDateTime bitis = bitisStr != null && !bitisStr.isEmpty() ?
                    LocalDateTime.parse(bitisStr + "T23:59:59") : baslangic.plusDays(1).minusMinutes(1);

            raporService.createRaporAsync(raporAdi, raporTipi.toUpperCase(), format, baslangic, bitis, kullaniciId)
                    .thenAccept(rapor -> System.out.println("Rapor oluşturuldu: " + rapor.getRaporAdi()))
                    .exceptionally(ex -> {
                        System.err.println("Rapor oluşturma hatası: " + ex.getMessage());
                        return null;
                    });

            request.setAttribute("success", "Rapor oluşturma işlemi başlatıldı. Hazır olduğunda listeye eklenecektir.");
            response.sendRedirect(request.getContextPath() + "/rapor?action=list");

        } catch (Exception e) {
            e.printStackTrace();
            request.setAttribute("error", "Rapor oluşturma hatası: " + e.getMessage());
            request.getRequestDispatcher("/rapor-form.jsp").forward(request, response);
        }
    }

    private void handleGunlukRapor(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException, SQLException {
        String tarihStr = request.getParameter("tarih");
        LocalDateTime tarih = tarihStr != null ? LocalDateTime.parse(tarihStr + "T00:00:00") : LocalDateTime.now();

        List<IsYukuOzeti> gunlukAnaliz = analizeService.getGunlukIsYukuAnalizi(tarih);
        request.setAttribute("gunlukAnaliz", gunlukAnaliz);
        request.setAttribute("raporTarihi", tarih.format(DateTimeFormatter.ofPattern("dd.MM.yyyy")));
        request.getRequestDispatcher("/gunluk-rapor.jsp").forward(request, response);
    }

    private void handleHaftalikRapor(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException, SQLException {
        String haftaStr = request.getParameter("hafta");
        LocalDateTime haftaBaslangici = haftaStr != null ?
                LocalDateTime.parse(haftaStr + "T00:00:00") : DateUtils.getStartOfDaysAgo(7);

        LocalDateTime haftaBitisi = haftaBaslangici.plusDays(7);
        List<HemsireIhtiyaci> hemsireAnalizi = analizeService.hesaplaHemsireIhtiyaci(haftaBaslangici, haftaBitisi);

        request.setAttribute("hemsireAnalizi", hemsireAnalizi);
        request.setAttribute("haftaBaslangici", haftaBaslangici.format(DateTimeFormatter.ofPattern("dd.MM.yyyy")));
        request.setAttribute("haftaBitisi", haftaBitisi.format(DateTimeFormatter.ofPattern("dd.MM.yyyy")));
        request.getRequestDispatcher("/haftalik-rapor.jsp").forward(request, response);
    }

    private void handleAylikRapor(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException, SQLException {
        String ayStr = request.getParameter("ay");
        LocalDateTime ayBaslangici = ayStr != null ?
                LocalDateTime.parse(ayStr + "-01T00:00:00") : LocalDateTime.now().withDayOfMonth(1);

        LocalDateTime ayBitisi = ayBaslangici.plusMonths(1);
        List<HemsireIhtiyaci> hemsireAnalizi = analizeService.hesaplaHemsireIhtiyaci(ayBaslangici, ayBitisi);

        request.setAttribute("hemsireAnalizi", hemsireAnalizi);
        request.setAttribute("raporAyi", ayBaslangici.format(DateTimeFormatter.ofPattern("MMMM yyyy")));
        request.getRequestDispatcher("/aylik-rapor.jsp").forward(request, response);
    }

    private void handleOzelRapor(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException, SQLException {

        String baslangicStr = request.getParameter("baslangic");
        String bitisStr = request.getParameter("bitis");

        LocalDateTime baslangic = baslangicStr != null ?
                LocalDateTime.parse(baslangicStr + "T00:00:00") : DateUtils.getStartOfDaysAgo(30);
        LocalDateTime bitis = bitisStr != null ?
                LocalDateTime.parse(bitisStr + "T23:59:59") : LocalDateTime.now();

        List<HemsireIhtiyaci> hemsireAnalizi = analizeService.hesaplaHemsireIhtiyaci(baslangic, bitis);
        List<IsYukuOzeti> isYukuAnalizi = analizeService.getGunlukIsYukuAnalizi(baslangic);

        request.setAttribute("hemsireAnalizi", hemsireAnalizi);
        request.setAttribute("isYukuAnalizi", isYukuAnalizi);
        request.setAttribute("baslangic", baslangic.format(DateTimeFormatter.ofPattern("dd.MM.yyyy")));
        request.setAttribute("bitis", bitis.format(DateTimeFormatter.ofPattern("dd.MM.yyyy")));
        request.getRequestDispatcher("/ozel-rapor.jsp").forward(request, response);
    }

    private void handleIndirRapor(HttpServletRequest request, HttpServletResponse response, int kullaniciId)
            throws ServletException, IOException, SQLException {

        String idStr = request.getParameter("id");
        if (idStr == null || idStr.isEmpty()) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Rapor ID gerekli");
            return;
        }

        int raporId;
        try {
            raporId = Integer.parseInt(idStr);
        } catch (NumberFormatException e) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Geçersiz rapor ID");
            return;
        }

        try {
            File dosya = raporService.getRaporDosyasi(raporId, kullaniciId);

            String contentType = dosya.getName().endsWith(".pdf")
                    ? "application/pdf"
                    : "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

            response.setContentType(contentType);
            response.setHeader("Content-Disposition", "attachment; filename=\"" + dosya.getName() + "\"");
            response.setContentLengthLong(dosya.length());

            try (FileInputStream fis = new FileInputStream(dosya);
                 OutputStream os = response.getOutputStream()) {

                byte[] buffer = new byte[8192];
                int bytesRead;
                while ((bytesRead = fis.read(buffer)) != -1) {
                    os.write(buffer, 0, bytesRead);
                }
            }

        } catch (IllegalArgumentException e) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND, e.getMessage());
        } catch (SecurityException e) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, e.getMessage());
        } catch (IllegalStateException e) {
            response.sendError(HttpServletResponse.SC_CONFLICT, e.getMessage());
        }
    }

    private void handleSilRapor(HttpServletRequest request, HttpServletResponse response, int kullaniciId)
            throws ServletException, IOException, SQLException {

        String idStr = request.getParameter("id");
        if (idStr == null || idStr.isEmpty()) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Rapor ID gerekli");
            return;
        }

        int raporId;
        try {
            raporId = Integer.parseInt(idStr);
        } catch (NumberFormatException e) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Geçersiz rapor ID");
            return;
        }

        try {
            boolean silindi = raporService.deleteRapor(raporId, kullaniciId);
            if (silindi) {
                response.sendRedirect(request.getContextPath() + "/rapor?action=list");
            } else {
                response.sendError(HttpServletResponse.SC_NOT_FOUND, "Rapor bulunamadı");
            }
        } catch (SecurityException e) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, e.getMessage());
        }
    }
}
