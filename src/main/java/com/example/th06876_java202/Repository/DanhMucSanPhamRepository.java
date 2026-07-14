package com.example.th06876_java202.Repository;

import com.example.th06876_java202.Entity.DanhMucSanPham;
import jakarta.validation.constraints.NotBlank;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Repository
public interface DanhMucSanPhamRepository extends JpaRepository<DanhMucSanPham, String> {

    @Modifying
    @Transactional
    @Query(value = "update DanhMucSanPham set TrangThai = 0 where MaDanhMuc = ?", nativeQuery = true)
    int updateTrangThai(String maDanhMuc);

    List<DanhMucSanPham> findByMaDanhMuc(String idd);

    boolean existsByTenDanhMuc(@NotBlank(message = "Tên danh mục không để trống") String tenDanhMuc);

    Page<DanhMucSanPham> findAllByOrderByNgayTaoDesc(Pageable pageable);

    boolean existsByTenDanhMucIgnoreCase(String tenDanhMuc);

    // ===== THÊM CÁC METHOD MỚI =====

    /**
     * Tìm theo từ khóa (mã hoặc tên) - có phân trang
     */
    Page<DanhMucSanPham> findByMaDanhMucContainingOrTenDanhMucContaining(
            String maDanhMuc,
            String tenDanhMuc,
            Pageable pageable
    );

    /**
     * Tìm theo từ khóa và trạng thái - có phân trang
     */
    Page<DanhMucSanPham> findByMaDanhMucContainingOrTenDanhMucContainingAndTrangThai(
            String maDanhMuc,
            String tenDanhMuc,
            Boolean trangThai,
            Pageable pageable
    );

    /**
     * Lọc theo trạng thái - có phân trang
     */
    Page<DanhMucSanPham> findByTrangThai(Boolean trangThai, Pageable pageable);

    /**
     * Gợi ý tìm kiếm - lấy top 20 kết quả
     */
    List<DanhMucSanPham> findTop20ByMaDanhMucContainingOrTenDanhMucContainingOrderByTenDanhMucAsc(
            String maDanhMuc,
            String tenDanhMuc
    );

    /**
     * Đếm số lượng theo trạng thái
     */
    long countByTrangThai(boolean trangThai);

    // ===== THÊM METHOD CHO EXPORT EXCEL =====

    /**
     * Tìm tất cả theo từ khóa (không phân trang)
     */
    List<DanhMucSanPham> findByMaDanhMucContainingOrTenDanhMucContaining(
            String maDanhMuc,
            String tenDanhMuc
    );

    /**
     * Tìm tất cả theo từ khóa và trạng thái (không phân trang)
     */
    List<DanhMucSanPham> findByMaDanhMucContainingOrTenDanhMucContainingAndTrangThai(
            String maDanhMuc,
            String tenDanhMuc,
            Boolean trangThai
    );

    /**
     * Tìm tất cả theo trạng thái (không phân trang)
     */
    List<DanhMucSanPham> findByTrangThai(Boolean trangThai);
}