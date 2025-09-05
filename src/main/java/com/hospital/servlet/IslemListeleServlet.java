package com.hospital.servlet;

import com.hospital.dao.KayitIslemDAO;
import com.hospital.model.KayitIslem;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.sql.SQLException;
import java.util.List;

public class IslemListeleServlet extends HttpServlet {

    private KayitIslemDAO kayitIslemDAO;

    @Override
    public void init() throws ServletException {
        // Servlet başlatıldığında KayitIslemDAO nesnesini oluşturur
        kayitIslemDAO = new KayitIslemDAO();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        try {
            // Veritabanından tüm kayıtlı işlemleri listeler
            List<KayitIslem> kayitliIslemler = kayitIslemDAO.getAllKayitIslemler();

            // Veriyi JSP sayfasına iletmek için request'e ekler
            request.setAttribute("kayitliIslemler", kayitliIslemler);

            // islem-listele.jsp sayfasına yönlendirme yapar
            request.getRequestDispatcher("islem-listele.jsp").forward(request, response);

        } catch (SQLException e) {
            // Veritabanı hatası durumunda bir ServletException fırlatır
            throw new ServletException("Veritabanı hatası: Kayıtlı işlemler listelenemedi.", e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        // Bu servlet sadece GET isteklerini işlemek üzere tasarlanmıştır, POST metodu boş bırakılmıştır.
        doGet(request, response);
    }
}