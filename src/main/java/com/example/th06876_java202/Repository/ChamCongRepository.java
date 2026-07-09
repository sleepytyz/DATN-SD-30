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
    // THỐNG KÊ CHẤM CÔNG THEO NHÂN VIÊN (ADMIN)
    // =============================================
    @Query(value = """
        SELECT 
            cc.MaNhanVien as maNhanVien,
            nv.HoTen as hoTen,
            COUNT(CASE WHEN cc.GioVao IS NOT NULL THEN 1 END) as soNgayCong,
            ISNULL(SUM(cc.SoGioLam), 0) as tongGioLam,
            SUM(CASE 
                WHEN cc.GioVao IS NOT NULL 
                AND DATEDIFF(MINUTE, ca.GioBatDau, CAST(cc.GioVao AS TIME)) > 5 
                THEN 1 ELSE 0 END) as soLanTre,
            SUM(CASE 
                WHEN cc.GioVao IS NULL 
                AND cc.NgayChamCong < CAST(GETDATE() AS DATE) 
                THEN 1 ELSE 0 END) as soLanVangMat
        FROM ChamCong cc
        JOIN CaLamViec ca ON ca.MaCa = cc.MaCa
        JOIN NhanVien nv ON nv.MaNhanVien = cc.MaNhanVien
        WHERE cc.NgayChamCong BETWEEN :ngayBatDau AND :ngayKetThuc
        GROUP BY cc.MaNhanVien, nv.HoTen
        """, nativeQuery = true)
    List<Object[]> thongKeChamCongTheoNhanVien(
            @Param("ngayBatDau") LocalDate ngayBatDau,
            @Param("ngayKetThuc") LocalDate ngayKetThuc
    );

    // =============================================
    // THỐNG KÊ CHẤM CÔNG CỦA 1 NHÂN VIÊN (STAFF)
    // =============================================
    @Query(value = """
        SELECT 
            cc.MaNhanVien as maNhanVien,
            nv.HoTen as hoTen,
            COUNT(CASE WHEN cc.GioVao IS NOT NULL THEN 1 END) as soNgayCong,
            ISNULL(SUM(cc.SoGioLam), 0) as tongGioLam,
            SUM(CASE 
                WHEN cc.GioVao IS NOT NULL 
                AND DATEDIFF(MINUTE, ca.GioBatDau, CAST(cc.GioVao AS TIME)) > 5 
                THEN 1 ELSE 0 END) as soLanTre,
            SUM(CASE 
                WHEN cc.GioVao IS NULL 
                AND cc.NgayChamCong < CAST(GETDATE() AS DATE) 
                THEN 1 ELSE 0 END) as soLanVangMat
        FROM ChamCong cc
        JOIN CaLamViec ca ON ca.MaCa = cc.MaCa
        JOIN NhanVien nv ON nv.MaNhanVien = cc.MaNhanVien
        WHERE cc.MaNhanVien = :maNhanVien
        AND cc.NgayChamCong BETWEEN :ngayBatDau AND :ngayKetThuc
        GROUP BY cc.MaNhanVien, nv.HoTen
        """, nativeQuery = true)
    List<Object[]> thongKeChamCongCaNhan(
            @Param("maNhanVien") String maNhanVien,
            @Param("ngayBatDau") LocalDate ngayBatDau,
            @Param("ngayKetThuc") LocalDate ngayKetThuc
    );

    // =============================================
    // ĐẾM SỐ LẦN ĐI TRỄ CỦA NHÂN VIÊN
    // =============================================
    @Query(value = """
        SELECT COUNT(*) 
        FROM ChamCong cc
        JOIN CaLamViec ca ON ca.MaCa = cc.MaCa
        WHERE cc.MaNhanVien = :maNhanVien
        AND cc.GioVao IS NOT NULL
        AND DATEDIFF(MINUTE, ca.GioBatDau, CAST(cc.GioVao AS TIME)) > 5
        AND cc.NgayChamCong BETWEEN :ngayBatDau AND :ngayKetThuc
        """, nativeQuery = true)
    Long demSoLanTre(
            @Param("maNhanVien") String maNhanVien,
            @Param("ngayBatDau") LocalDate ngayBatDau,
            @Param("ngayKetThuc") LocalDate ngayKetThuc
    );

    // =============================================
    // ĐẾM SỐ LẦN VẮNG MẶT CỦA NHÂN VIÊN
    // =============================================
    @Query(value = """
        SELECT COUNT(*) 
        FROM ChamCong cc
        WHERE cc.MaNhanVien = :maNhanVien
        AND cc.GioVao IS NULL
        AND cc.NgayChamCong < CAST(GETDATE() AS DATE)
        AND cc.NgayChamCong BETWEEN :ngayBatDau AND :ngayKetThuc
        """, nativeQuery = true)
    Long demSoLanVangMat(
            @Param("maNhanVien") String maNhanVien,
            @Param("ngayBatDau") LocalDate ngayBatDau,
            @Param("ngayKetThuc") LocalDate ngayKetThuc
    );

    // =============================================
    // CHI TIẾT CHẤM CÔNG THEO NHÂN VIÊN
    // =============================================
    @Query(value = """
        SELECT 
            cc.MaChamCong,
            cc.MaNhanVien,
            nv.HoTen,
            cc.NgayChamCong,
            cc.GioVao,
            cc.GioRa,
            cc.SoGioLam,
            ca.GioBatDau,
            ca.GioKetThuc,
            ca.TenCa,
            CASE 
                WHEN cc.GioVao IS NULL AND cc.NgayChamCong < CAST(GETDATE() AS DATE) 
                THEN 'Vắng mặt'
                WHEN cc.GioVao IS NOT NULL 
                AND DATEDIFF(MINUTE, ca.GioBatDau, CAST(cc.GioVao AS TIME)) > 5 
                THEN 'Đi trễ'
                WHEN cc.GioVao IS NOT NULL 
                AND DATEDIFF(MINUTE, ca.GioBatDau, CAST(cc.GioVao AS TIME)) <= 5 
                THEN 'Đúng giờ'
                ELSE 'Chưa chấm công'
            END as trangThaiChamCong
        FROM ChamCong cc
        JOIN CaLamViec ca ON ca.MaCa = cc.MaCa
        JOIN NhanVien nv ON nv.MaNhanVien = cc.MaNhanVien
        WHERE cc.MaNhanVien = :maNhanVien
        AND cc.NgayChamCong BETWEEN :ngayBatDau AND :ngayKetThuc
        ORDER BY cc.NgayChamCong DESC
        """, nativeQuery = true)
    List<Object[]> getChiTietChamCongTheoNhanVien(
            @Param("maNhanVien") String maNhanVien,
            @Param("ngayBatDau") LocalDate ngayBatDau,
            @Param("ngayKetThuc") LocalDate ngayKetThuc
    );
}