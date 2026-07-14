package com.example.th06876_java202.Repository;

import com.example.th06876_java202.Entity.ChamCong;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface ChamCongRepository extends JpaRepository<ChamCong, Integer> {

    ChamCong findByMaChamCong(int maChamCong);

    List<ChamCong> findByNhanVien_HoTenContaining(String hoTen);

    List<ChamCong> findByNgayChamCongBetween(LocalDate tuNgay, LocalDate denNgay);

    List<ChamCong> findByNhanVien_MaNhanVienAndNgayChamCong(String maNhanVien, LocalDate ngay);

    List<ChamCong> findByNhanVien_MaNhanVienAndNgayChamCongBetween(String maNhanVien, LocalDate tuNgay, LocalDate denNgay);

    @Query("SELECT DISTINCT cc.nhanVien.maNhanVien FROM ChamCong cc WHERE cc.ngayChamCong BETWEEN :tuNgay AND :denNgay")
    List<Integer> findMaNhanVienCoLichTrongKhoang(@Param("tuNgay") LocalDate tuNgay, @Param("denNgay") LocalDate denNgay);

    @Query("SELECT cc FROM ChamCong cc WHERE cc.ngayChamCong BETWEEN :tuNgay AND :denNgay AND cc.trangThai = true")
    List<ChamCong> findLichSapToiTrongKhoang(@Param("tuNgay") LocalDate tuNgay, @Param("denNgay") LocalDate denNgay);

    @Query("SELECT cc FROM ChamCong cc WHERE cc.ngayChamCong BETWEEN :tuNgay AND :denNgay AND cc.trangThai = false")
    List<ChamCong> findLichDaQuaTrongKhoang(@Param("tuNgay") LocalDate tuNgay, @Param("denNgay") LocalDate denNgay);

    // =============================================
    // THỐNG KÊ CHẤM CÔNG THEO NHÂN VIÊN - SỬA LỖI
    // =============================================
    @Query(value = """
            SELECT 
                cc.MaNhanVien as maNhanVien,
                nv.HoTen as hoTen,
                COUNT(CASE WHEN cc.GioVao IS NOT NULL THEN 1 END) as soNgayCong,
                ISNULL(SUM(cc.SoGioLam), 0) as tongGioLam,
                SUM(CASE 
                    WHEN cc.GioVao IS NOT NULL 
                    AND CAST(cc.GioVao AS TIME) > DATEADD(MINUTE, 5, CAST(ca.GioBatDau AS TIME)) 
                    THEN 1 ELSE 0 END) as soLanTre,
                SUM(CASE 
                    WHEN cc.GioVao IS NULL 
                    AND cc.NgayChamCong < CAST(GETDATE() AS DATE) 
                    THEN 1 ELSE 0 END) as soLanVangMat
            FROM ChamCong cc
            JOIN CaLamViec ca ON ca.MaCa = cc.MaCa
            JOIN NhanVien nv ON nv.MaNhanVien = cc.MaNhanVien
            WHERE cc.NgayChamCong BETWEEN ?1 AND ?2
            GROUP BY cc.MaNhanVien, nv.HoTen
            """, nativeQuery = true)
    List<Object[]> thongKeChamCongTheoNhanVien(LocalDate tuNgay, LocalDate denNgay);

    // =============================================
    // THỐNG KÊ CHẤM CÔNG CÁ NHÂN - SỬA LỖI
    // =============================================
    @Query(value = """
            SELECT 
                cc.MaNhanVien as maNhanVien,
                nv.HoTen as hoTen,
                COUNT(CASE WHEN cc.GioVao IS NOT NULL THEN 1 END) as soNgayCong,
                ISNULL(SUM(cc.SoGioLam), 0) as tongGioLam,
                SUM(CASE 
                    WHEN cc.GioVao IS NOT NULL 
                    AND CAST(cc.GioVao AS TIME) > DATEADD(MINUTE, 5, CAST(ca.GioBatDau AS TIME)) 
                    THEN 1 ELSE 0 END) as soLanTre,
                SUM(CASE 
                    WHEN cc.GioVao IS NULL 
                    AND cc.NgayChamCong < CAST(GETDATE() AS DATE) 
                    THEN 1 ELSE 0 END) as soLanVangMat
            FROM ChamCong cc
            JOIN CaLamViec ca ON ca.MaCa = cc.MaCa
            JOIN NhanVien nv ON nv.MaNhanVien = cc.MaNhanVien
            WHERE cc.MaNhanVien = ?1 AND cc.NgayChamCong BETWEEN ?2 AND ?3
            GROUP BY cc.MaNhanVien, nv.HoTen
            """, nativeQuery = true)
    List<Object[]> thongKeChamCongCaNhan(String maNhanVien, LocalDate tuNgay, LocalDate denNgay);
}