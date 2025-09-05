package com.hospital.dao;

import com.hospital.util.DatabaseConnection;
import com.hospital.dto.IsYukuOzeti;
import com.hospital.model.KayitIslem;
import com.hospital.model.Rapor;

import java.sql.*;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Veritabanındaki kayit_islem tablosuna erişim için kullanılan Data Access Object (DAO) sınıfı.
 */
public class KayitIslemDAO {

    /**
     * Günlük iş yükü özetini getirir.
     * Bu metot, her bir saat aralığındaki işlem sayısını ve ortalama bekleme süresini hesaplar.
     *
     * @param tarih Analiz yapılacak günün tarihi.
     * @return Saat aralığına göre hasta sayısı ve bekleme süresi içeren özet listesi.
     * @throws SQLException Veritabanı erişim hatası durumunda fırlatılır.
     */
    public List<IsYukuOzeti> getGunlukIsYukuOzeti(LocalDateTime tarih) throws SQLException {
        // Tüm günün verilerini çekmek için SQL sorgusu
        String sql = """
            SELECT
                kayit_zamani,
                createdAt
            FROM kayit_islem
            WHERE DATE(kayit_zamani) = DATE(?)
            ORDER BY kayit_zamani
        """;

        List<KayitIslem> gunlukKayitlar = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setTimestamp(1, Timestamp.valueOf(tarih));
            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                KayitIslem kayit = new KayitIslem();
                kayit.setKayitZamani(rs.getTimestamp("kayit_zamani").toLocalDateTime());
                Timestamp createdAtTimestamp = rs.getTimestamp("createdAt");
                if (createdAtTimestamp != null) {
                    kayit.setCreatedAt(createdAtTimestamp.toLocalDateTime());
                }
                gunlukKayitlar.add(kayit);
            }
        }

        // Verileri saatlik gruplara ayır ve bekleme süresini hesapla
        Map<Integer, List<KayitIslem>> saatlikGruplar = gunlukKayitlar.stream()
                .collect(Collectors.groupingBy(k -> k.getKayitZamani().getHour()));

        List<IsYukuOzeti> ozetler = new ArrayList<>();
        for (int i = 0; i < 24; i++) {
            List<KayitIslem> grup = saatlikGruplar.getOrDefault(i, new ArrayList<>());
            long toplamBeklemeSuresi = grup.stream()
                    .mapToLong(KayitIslem::getBeklemeSuresi)
                    .sum();

            String saatAraligi = String.format("%02d:00 - %02d:59", i, i);
            int ortalamaBekleme = grup.isEmpty() ? 0 : (int) (toplamBeklemeSuresi / grup.size());

            IsYukuOzeti ozet = new IsYukuOzeti(saatAraligi, grup.size(), ortalamaBekleme);
            ozetler.add(ozet);
        }

        return ozetler;
    }

    /**
     * Veritabanındaki tüm KayitIslem kayıtlarını listeler.
     * Bu metot, tablo adlarını "islemler", "birimler" ve "hemsireler" olarak güncellenmiştir.
     *
     * @return Tüm KayitIslem nesnelerinin listesi.
     * @throws SQLException Veritabanı erişim hatası durumunda fırlatılır.
     */
    public List<KayitIslem> getAllKayitIslemler() throws SQLException {
        List<KayitIslem> kayitlar = new ArrayList<>();
        String sql = "SELECT ki.id, ki.hemsire_kategori, ki.gercek_sure, ki.hasta_durumu, ki.kayit_zamani, ki.notlar, " +
                "i.islem_adi AS islem_ad, b.birim_adi AS birim_ad" +
                "FROM kayit_islem ki " +
                "JOIN islemler i ON ki.islem_id = i.id " +
                "JOIN birimler b ON ki.birim_id = b.id " +
                "JOIN hemsireler h ON ki.hemsire_kategori = h.tecrube_seviyesi";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                KayitIslem kayit = new KayitIslem();
                kayit.setId(rs.getInt("id"));
                kayit.setHemsireKategori(rs.getString("hemsire_kategori"));
                kayit.setGercekSure(rs.getInt("gercek_sure"));
                kayit.setHastaDurumu(rs.getString("hasta_durumu"));
                kayit.setKayitZamani(rs.getTimestamp("kayit_zamani").toLocalDateTime());
                kayit.setNotlar(rs.getString("notlar"));

                // JSP sayfasında kullanmak üzere islem ve birim adlarını kayda eklemek için
                // KayitIslem modeline islemAd ve birimAd gibi alanlar ekleyebilirsiniz.
                // Bu kodda, bu veriler sadece okunur ve modelde saklanmaz.
                String islemAd = rs.getString("islem_ad");
                String birimAd = rs.getString("birim_ad");
                String hemsireAdSoyad = rs.getString("hemsire_ad") + " " + rs.getString("hemsire_soyad");

                kayitlar.add(kayit);
            }
        }
        return kayitlar;
    }

    /**
     * Yeni bir KayitIslem kaydını veritabanına ekler.
     *
     * @param kayitIslem Eklenecek KayitIslem nesnesi.
     * @return Yeni kaydın ID'si. Eğer ekleme başarısız olursa -1 döner.
     * @throws SQLException Veritabanı erişim hatası durumunda fırlatılır.
     */
    public int insertKayitIslem(KayitIslem kayitIslem) throws SQLException {
        int insertedId = -1;
        // createdAt kolonu da eklenerek SQL sorgusu güncellendi.
        String sql = "INSERT INTO kayit_islem (kayit_zamani, hemsire_kategori, islem_id, birim_id, gercek_sure, hasta_durumu, notlar, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setTimestamp(1, Timestamp.valueOf(kayitIslem.getKayitZamani()));
            ps.setString(2, kayitIslem.getHemsireKategori());
            ps.setInt(3, kayitIslem.getIslemId());
            ps.setInt(4, kayitIslem.getBirimId());
            ps.setInt(5, kayitIslem.getGercekSure());
            ps.setString(6, kayitIslem.getHastaDurumu());
            ps.setString(7, kayitIslem.getNotlar());
            ps.setTimestamp(8, Timestamp.valueOf(kayitIslem.getCreatedAt()));

            int affectedRows = ps.executeUpdate();
            if (affectedRows > 0) {
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        insertedId = rs.getInt(1);
                    }
                }
            }
        }
        return insertedId;
    }

    /**
     * Belirli bir birimdeki kayıtları belirli bir tarih aralığında getirir.
     *
     * @param birimId Getirilecek kayıtların birim ID'si.
     * @param baslangic Sorgu için başlangıç tarihi.
     * @param bitis Sorgu için bitiş tarihi.
     * @return KayitIslem nesnelerinin listesi.
     * @throws SQLException Veritabanı erişim hatası durumunda fırlatılır.
     */
    public List<KayitIslem> getKayitlarByBirimId(int birimId, LocalDateTime baslangic, LocalDateTime bitis) throws SQLException {
        List<KayitIslem> kayitlar = new ArrayList<>();
        String sql = "SELECT * FROM kayit_islem WHERE birim_id = ? AND kayit_zamani BETWEEN ? AND ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, birimId);
            ps.setTimestamp(2, Timestamp.valueOf(baslangic));
            ps.setTimestamp(3, Timestamp.valueOf(bitis));
            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                KayitIslem kayit = new KayitIslem();
                kayit.setId(rs.getInt("id"));
                kayit.setBirimId(rs.getInt("birim_id"));
                kayit.setIslemId(rs.getInt("islem_id"));
                kayit.setHemsireKategori(rs.getString("hemsire_kategori"));
                kayit.setKayitZamani(rs.getTimestamp("kayit_zamani").toLocalDateTime());
                kayit.setGercekSure(rs.getInt("gercek_sure"));
                kayit.setHastaDurumu(rs.getString("hasta_durumu"));
                // createdAt değeri eklendi
                Timestamp createdAtTimestamp = rs.getTimestamp("createdAt");
                if (createdAtTimestamp != null) {
                    kayit.setCreatedAt(createdAtTimestamp.toLocalDateTime());
                }
                kayitlar.add(kayit);
            }
        }
        return kayitlar;
    }

    /**
     * Belirli bir tarih için tüm KayitIslem kayıtlarını getirir.
     *
     * @param tarih Kayıtların getirileceği günün tarihi.
     * @return Belirtilen tarihe ait KayitIslem nesnelerinin listesi.
     * @throws SQLException Veritabanı erişim hatası durumunda fırlatılır.
     */
    public List<KayitIslem> getGunlukIsYuku(LocalDateTime tarih) throws SQLException {
        List<KayitIslem> kayitlar = new ArrayList<>();
        String sql = "SELECT * FROM kayit_islem WHERE DATE(kayit_zamani) = DATE(?)";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setTimestamp(1, Timestamp.valueOf(tarih));
            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                KayitIslem kayit = new KayitIslem();
                kayit.setId(rs.getInt("id"));
                kayit.setBirimId(rs.getInt("birim_id"));
                kayit.setIslemId(rs.getInt("islem_id"));
                kayit.setHemsireKategori(rs.getString("hemsire_kategori"));
                kayit.setKayitZamani(rs.getTimestamp("kayit_zamani").toLocalDateTime());
                kayit.setGercekSure(rs.getInt("gercek_sure"));
                kayit.setHastaDurumu(rs.getString("hasta_durumu"));
                Timestamp createdAtTimestamp = rs.getTimestamp("createdAt");
                if (createdAtTimestamp != null) {
                    kayit.setCreatedAt(createdAtTimestamp.toLocalDateTime());
                }
                kayitlar.add(kayit);
            }
        }
        return kayitlar;
    }

    public double getOrtalamaIslemSuresi(int islemId, String kategori, int sonGunSayisi) throws SQLException {
        double ortalama = 0.0;
        String sql = "SELECT AVG(gercek_sure) FROM kayit_islem WHERE islem_id = ? AND hemsire_kategori = ? AND kayit_zamani >= ?";

        LocalDateTime sonTarih = LocalDateTime.now().minusDays(sonGunSayisi);

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, islemId);
            ps.setString(2, kategori);
            ps.setTimestamp(3, Timestamp.valueOf(sonTarih));

            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                ortalama = rs.getDouble(1);
            }
        }
        return ortalama;
    }

    /**
     * Belirtilen tarih aralığında, hasta_durumu "kritik" olan kayıtları döndürür.
     * Bu metot, IsYukuAnalizeService sınıfının getKritikDurumAnalizi metodu tarafından çağrılır.
     *
     * @param baslangic Sorgu için başlangıç tarihi.
     * @param bitis Sorgu için bitiş tarihi.
     * @return Kritik olarak işaretlenmiş KayitIslem nesnelerinin listesi.
     * @throws SQLException Veritabanı erişim hatası durumunda fırlatılır.
     */
    public List<KayitIslem> getKritikDurumKayitlari(LocalDateTime baslangic, LocalDateTime bitis) throws SQLException {
        List<KayitIslem> kayitlar = new ArrayList<>();
        String sql = "SELECT * FROM kayit_islem WHERE kayit_zamani BETWEEN ? AND ? AND hasta_durumu = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setTimestamp(1, Timestamp.valueOf(baslangic));
            ps.setTimestamp(2, Timestamp.valueOf(bitis));
            ps.setString(3, "kritik");
            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                KayitIslem kayit = new KayitIslem();
                kayit.setId(rs.getInt("id"));
                kayit.setBirimId(rs.getInt("birim_id"));
                kayit.setIslemId(rs.getInt("islem_id"));
                kayit.setHemsireKategori(rs.getString("hemsire_kategori"));
                kayit.setKayitZamani(rs.getTimestamp("kayit_zamani").toLocalDateTime());
                kayit.setGercekSure(rs.getInt("gercek_sure"));
                kayit.setHastaDurumu(rs.getString("hasta_durumu"));
                Timestamp createdAtTimestamp = rs.getTimestamp("createdAt");
                if (createdAtTimestamp != null) {
                    kayit.setCreatedAt(createdAtTimestamp.toLocalDateTime());
                }
                kayitlar.add(kayit);
            }
        }
        return kayitlar;
    }
}