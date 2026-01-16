package com.hospital.dao;

import com.hospital.model.Kullanici;
import com.hospital.util.DatabaseConnection;
import org.mindrot.jbcrypt.BCrypt;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Kullanıcı DAO (Data Access Object)
 *
 * Kullanıcı veritabanı işlemlerini yöneten sınıf.
 * BCrypt ile güvenli şifre hashleme ve doğrulama sağlar.
 * Eski düz metin şifreleri de destekler ve otomatik olarak BCrypt'e yükseltir.
 *
 * Temel işlevler:
 * - login: Kullanıcı girişi ve şifre doğrulama
 * - create: Yeni kullanıcı oluşturma (şifre hashli olarak saklanır)
 * - findAll: Tüm aktif kullanıcıları listeleme
 */
public class KullaniciDAO {

    public Kullanici login(String username, String password) {
        String sql = "SELECT id, kullanici_adi, sifre, adi_soyadi, durum, acilis_tarih FROM kullanici WHERE kullanici_adi = ? AND durum = TRUE;";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, username);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String storedPassword = rs.getString("sifre");
                    boolean passwordValid = false;
                    boolean needsUpgrade = false;

                    if (isBCryptHash(storedPassword)) {
                        passwordValid = BCrypt.checkpw(password, storedPassword);
                    } else {
                        passwordValid = password.equals(storedPassword);
                        needsUpgrade = passwordValid;
                    }

                    if (passwordValid) {
                        Kullanici kullanici = mapResultSetToKullanici(rs);

                        if (needsUpgrade) {
                            upgradePassword(username, password);
                        }

                        return kullanici;
                    }
                }
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    private boolean isBCryptHash(String password) {
        return password != null && password.length() == 60 &&
               (password.startsWith("$2a$") || password.startsWith("$2b$") || password.startsWith("$2y$"));
    }

    private void upgradePassword(String username, String plainPassword) {
        String sql = "UPDATE kullanici SET sifre = ? WHERE kullanici_adi = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            String hashedPassword = BCrypt.hashpw(plainPassword, BCrypt.gensalt());
            ps.setString(1, hashedPassword);
            ps.setString(2, username);
            ps.executeUpdate();

            System.out.println("Şifre BCrypt'e yükseltildi: " + username);
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public boolean create(Kullanici kullanici) {
        String sql = "INSERT INTO kullanici (kullanici_adi, adi_soyadi, sifre, durum) VALUES (?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, kullanici.getUsername());
            ps.setString(2, kullanici.getAdSoyad());
            String hashedPassword = BCrypt.hashpw(kullanici.getPassword(), BCrypt.gensalt());
            ps.setString(3, hashedPassword);
            ps.setBoolean(4, true);

            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public List<Kullanici> findAll() {
        List<Kullanici> kullaniciListesi = new ArrayList<>();
        String sql = "SELECT id, kullanici_adi, adi_soyadi, sifre, durum, acilis_tarih FROM kullanici WHERE durum = TRUE ORDER BY adi_soyadi";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                kullaniciListesi.add(mapResultSetToKullanici(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return kullaniciListesi;
    }

    private Kullanici mapResultSetToKullanici(ResultSet rs) throws SQLException {
        Kullanici kullanici = new Kullanici();
        kullanici.setId(rs.getInt("id"));
        kullanici.setUsername(rs.getString("kullanici_adi"));
        kullanici.setAdSoyad(rs.getString("adi_soyadi"));
        kullanici.setPassword(rs.getString("sifre"));
        kullanici.setDurum(rs.getBoolean("durum"));
        kullanici.setAcilisTarihi(rs.getTimestamp("acilis_tarih"));
        return kullanici;
    }
}
