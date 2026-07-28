package com.example.th06876_java202.Repository;

import com.example.th06876_java202.Entity.HoaDon;
import com.example.th06876_java202.Entity.HoaDonChiTiet;
import com.example.th06876_java202.Entity.SanPhamBanChayDTO;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface HoaDonChiTietRepository extends JpaRepository<HoaDonChiTiet, Integer> {

    @Query("SELECT hdct FROM HoaDonChiTiet hdct " +
            "WHERE hdct.maHoaDon.maHoaDon = :maHoaDon")
    List<HoaDonChiTiet> getallsphd(@Param("maHoaDon") String maHoaDon);

    @Query("SELECT hdct FROM HoaDonChiTiet hdct " +
            "WHERE hdct.maHoaDon = :hoaDon")
    List<HoaDonChiTiet> findByMaHoaDon(@Param("hoaDon") HoaDon hoaDon);

    List<HoaDonChiTiet> findByMaHoaDon_MaHoaDon(String maHoaDon);

    @Query("SELECT hdct FROM HoaDonChiTiet hdct " +
            "WHERE hdct.maHoaDon.maHoaDon = :maHoaDon " +
            "AND hdct.sanPhamChiTiet.maSanPhamChiTiet = :maSPCT")
    HoaDonChiTiet findByMaHoaDonAndMaSanPhamChiTiet(
            @Param("maHoaDon") String maHoaDon,
            @Param("maSPCT") String maSPCT
    );

    @Query("SELECT h FROM HoaDonChiTiet h WHERE h.maHoaDon.maHoaDon = :mahd AND h.sanPhamChiTiet.maSanPhamChiTiet = :mactsp")
    List<HoaDonChiTiet> findAllByMaHoaDonAndMaSanPhamChiTiet(@Param("mahd") String mahd, @Param("mactsp") String mactsp);

    HoaDonChiTiet findByMaHoaDon_MaHoaDonAndSanPhamChiTiet_MaSanPhamChiTiet(
            String maHoaDon,
            String maSanPhamChiTiet
    );

    @Query("SELECT ct.sanPhamChiTiet.sanPham.maSanPham, SUM(ct.soLuong) " +
            "FROM HoaDonChiTiet ct " +
            "WHERE ct.maHoaDon.trangThai IN ('Đã giao', 'Đã thanh toán') " +
            "GROUP BY ct.sanPhamChiTiet.sanPham.maSanPham")
    List<Object[]> thongKeSoLuongDaBanTheoSanPham();

    @Query(value = "SELECT sp.TenSanPham AS tenSanPham, SUM(hdct.SoLuong) AS tongSoLuong " +
            "FROM ChiTietHoaDon hdct " +
            "INNER JOIN SanPhamChiTiet spct ON hdct.MaSanPhamChiTiet = spct.MaSanPhamChiTiet " +
            "INNER JOIN SanPham sp ON spct.MaSanPham = sp.MaSanPham " +
            "INNER JOIN HoaDon hd ON hdct.MaHoaDon = hd.MaHoaDon " +
            "WHERE hd.TrangThai IN (N'Đã thanh toán', N'Đã giao') " +
            "AND hd.NgayTao BETWEEN :tuNgay AND :denNgay " +
            "GROUP BY sp.MaSanPham, sp.TenSanPham " +
            "ORDER BY SUM(hdct.SoLuong) DESC",
            nativeQuery = true)
    List<Object[]> topSanPhamBanChay(@Param("tuNgay") LocalDateTime tuNgay,
                                     @Param("denNgay") LocalDateTime denNgay);

}