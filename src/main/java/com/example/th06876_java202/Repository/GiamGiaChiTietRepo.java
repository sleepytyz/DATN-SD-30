package com.example.th06876_java202.Repository;

import com.example.th06876_java202.Entity.GiamGiaChiTiet;
import com.example.th06876_java202.Entity.GiamGiaChiTietId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface GiamGiaChiTietRepo extends JpaRepository<GiamGiaChiTiet, GiamGiaChiTietId> {

    @Query("SELECT ct.id.maKhachHang FROM GiamGiaChiTiet ct WHERE ct.id.maGiamGia = :maGiamGia")
    List<String> findMaKhachHangByMaGiamGia(@Param("maGiamGia") String maGiamGia);

    @Modifying
    @Query("DELETE FROM GiamGiaChiTiet ct WHERE ct.id.maGiamGia = :maGiamGia")
    void deleteByMaGiamGia(@Param("maGiamGia") String maGiamGia);

    @Modifying
    @Query("UPDATE GiamGiaChiTiet ct SET ct.trangThaiSuDung = :trangThai WHERE ct.id.maGiamGia = :maGiamGia")
    void updateTrangThaiSuDungByMaGiamGia(@Param("maGiamGia") String maGiamGia, @Param("trangThai") int trangThai);

    @Modifying
    @Query("UPDATE GiamGiaChiTiet ct SET ct.trangThaiSuDung = :trangThai WHERE ct.id.maGiamGia = :maGiamGia")
    void updateTrangThaiByMaGiamGia(@Param("maGiamGia") String maGiamGia, @Param("trangThai") int trangThai);

    long countByGiamGia_MaGiamGia(String maGiamGia);

    boolean existsById(GiamGiaChiTietId id);

    java.util.Optional<GiamGiaChiTiet> findByKhachHang_MaKHAndGiamGia_MaGiamGia(String maKH, String maGiamGia);

    @Query("SELECT ct FROM GiamGiaChiTiet ct WHERE ct.khachHang.maKH = :maKH")
    List<GiamGiaChiTiet> findByKhachHang_MaKH(@Param("maKH") String maKH);

    // Thêm method mới với native query
    @Query(value = "SELECT * FROM KHACHHANG_VOUCHER WHERE MaKhachHang = :maKhachHang", nativeQuery = true)
    List<GiamGiaChiTiet> findByMaKhachHangNative(@Param("maKhachHang") String maKhachHang);

    // Thêm method kiểm tra tồn tại khách hàng
    @Query("SELECT COUNT(ct) FROM GiamGiaChiTiet ct WHERE ct.khachHang.maKH = :maKH")
    long countByKhachHang_MaKH(@Param("maKH") String maKH);

    boolean existsById_MaGiamGiaAndId_MaKhachHang(String maGiamGia, String maKhachHang);

    List<GiamGiaChiTiet> findById_MaGiamGia(String maGiamGia);

    long countById_MaGiamGia(String maGiamGia);

    // ⭐ THÊM NATIVE QUERY JOIN VỚI BẢNG GIAMGIA
    @Query(value =
            "SELECT kv.* FROM KHACHHANG_VOUCHER kv " +
                    "INNER JOIN GiamGia gg ON kv.MaGiamGia = gg.MaGiamGia " +
                    "WHERE kv.MaKhachHang = :maKhachHang " +
                    "AND gg.TrangThai = N'Hoạt động' " +
                    "AND (gg.NgayKetThuc IS NULL OR gg.NgayKetThuc >= GETDATE())",
            nativeQuery = true)
    List<GiamGiaChiTiet> findValidVouchersByKhachHangNative(@Param("maKhachHang") String maKhachHang);
}
