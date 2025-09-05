<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="java.util.List" %>
<%@ page import="com.hospital.model.KayitIslem" %>
<%@ page import="java.time.format.DateTimeFormatter" %>
<!DOCTYPE html>
<html>
<head>
    <meta charset="UTF-8">
    <title>İşlem Listeleme - Acil Servis</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.1.3/dist/css/bootstrap.min.css" rel="stylesheet">
</head>
<body>
<%@ include file="header.jsp" %>

<div class="container mt-4">
    <h2>İşlem Kayıtlarını Listele</h2>

    <% if (request.getAttribute("hata") != null) { %>
    <div class="alert alert-danger">
        <%= request.getAttribute("hata") %>
    </div>
    <% } %>

    <%
        List<KayitIslem> kayitliIslemler = (List<KayitIslem>) request.getAttribute("kayitliIslemler");
        if (kayitliIslemler != null && !kayitliIslemler.isEmpty()) {
    %>
    <div class="card">
        <div class="card-header">
            <h5>İşlem Kayıtları (<%= kayitliIslemler.size() %> adet)</h5>
        </div>
        <div class="card-body">
            <div class="table-responsive">
                <table class="table table-striped table-hover">
                    <thead>
                    <tr>
                        <th>Kayıt ID</th>
                        <th>Kayıt Zamanı</th>
                        <th>Hemşire Kategorisi</th>
                        <th>İşlem ID</th>
                        <th>Birim ID</th>
                        <th>Gerçek Süre (dk)</th>
                        <th>Hasta Durumu</th>
                    </tr>
                    </thead>
                    <tbody>
                    <%
                        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
                        for (KayitIslem kayit : kayitliIslemler) {
                    %>
                    <tr>
                        <td><%= kayit.getId() %></td>
                        <td><%= kayit.getKayitZamani().format(formatter) %></td>
                        <td>
                            <span class="badge bg-info">
                                <%= kayit.getHemsireKategori() %>
                            </span>
                        </td>
                        <td><%= kayit.getIslemId() %></td>
                        <td><%= kayit.getBirimId() %></td>
                        <td><%= kayit.getGercekSure() %></td>
                        <td>
                            <span class="badge bg-<%= "kritik".equalsIgnoreCase(kayit.getHastaDurumu()) ? "danger" : "success" %>">
                                <%= kayit.getHastaDurumu() %>
                            </span>
                        </td>
                    </tr>
                    <% } %>
                    </tbody>
                </table>
            </div>
        </div>
    </div>
    <% } else { %>
    <div class="alert alert-info">
        Hiç işlem kaydı bulunamadı.
    </div>
    <% } %>
</div>

<script src="https://cdn.jsdelivr.net/npm/bootstrap@5.1.3/dist/js/bootstrap.bundle.min.js"></script>
</body>
</html>