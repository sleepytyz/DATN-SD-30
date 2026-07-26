package com.example.th06876_java202.Repository;

import com.example.th06876_java202.Entity.HoaDon;
import com.example.th06876_java202.Entity.HoaDonChiTiet;
import com.example.th06876_java202.Entity.SanPhamBanChayDTO;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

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

    @Query("SELECT new com.example.th06876_java202.Entity.SanPhamBanChayDTO(sp.tenSanPham, SUM(hdct.soLuong)) " +
            "FROM HoaDonChiTiet hdct " +
            "JOIN hdct.sanPhamChiTiet spct " +
            "JOIN spct.sanPham sp " +
            "JOIN hdct.maHoaDon hd " +
            "WHERE hd.trangThai IN ('Đã thanh toán', 'Đã giao') " +
            "AND hd.ngayTao BETWEEN :tuNgay AND :denNgay " +
            "GROUP BY sp.maSanPham, sp.tenSanPham " +
            "ORDER BY SUM(hdct.soLuong) DESC")
    List<SanPhamBanChayDTO> topSanPhamBanChay(@Param("tuNgay") java.time.LocalDateTime tuNgay,
                                              @Param("denNgay") java.time.LocalDateTime denNgay,
                                              org.springframework.data.domain.Pageable pageable);


}