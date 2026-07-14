package com.example.th06876_java202.Controller;

import com.example.th06876_java202.Entity.NhanVien;
import com.example.th06876_java202.Entity.NhanVienHieuSuatDTO;
import com.example.th06876_java202.Entity.ThongKeDoanhThuDTO;
import com.example.th06876_java202.Entity.ThongKeTheoThangDTO;
import com.example.th06876_java202.Entity.ThongKeTongQuanDTO;
import com.example.th06876_java202.Service.NhanVienService;
import com.example.th06876_java202.Service.ThongKeService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Controller
@RequestMapping("/thong-ke")
@RequiredArgsConstructor
public class ThongKeController {

    private final ThongKeService thongKeService;
    private final NhanVienService nhanVienService;

    /**
     * Trang thống kê tổng quan cho ADMIN
     */
    @GetMapping("/doanh-thu")
    public String viewThongKeDoanhThu(
            @RequestParam(required = false)
            @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate startDate,
            @RequestParam(required = false)
            @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate endDate,
            Model model) {

        // ⭐ SỬA: Chuyển LocalDate sang LocalDateTime
        LocalDateTime startDateTime;
        LocalDateTime endDateTime;

        if (startDate == null) {
            // Nếu không có, lấy 30 ngày trước
            LocalDate defaultStart = LocalDate.now().minusDays(30);
            startDateTime = defaultStart.atStartOfDay();
        } else {
            startDateTime = startDate.atStartOfDay();
        }

        if (endDate == null) {
            endDateTime = LocalDate.now().atTime(23, 59, 59);
        } else {
            endDateTime = endDate.atTime(23, 59, 59);
        }

        // Gọi service với LocalDateTime
        List<ThongKeDoanhThuDTO> thongKeNgay =
                thongKeService.thongKeDoanhThuTheoNgay(startDateTime, endDateTime);

        List<ThongKeTheoThangDTO> thongKeThang =
                thongKeService.thongKeDoanhThuTheoThang(startDateTime, endDateTime);

        ThongKeTongQuanDTO tongQuan =
                thongKeService.thongKeTongQuan(startDateTime, endDateTime);

        List<NhanVienHieuSuatDTO> hieuSuatNhanVien =
                thongKeService.thongKeHieuSuatNhanVien(startDateTime, endDateTime);

        // ⭐ LƯU LocalDate để hiển thị lên form
        model.addAttribute("thongKeNgay", thongKeNgay);
        model.addAttribute("thongKeThang", thongKeThang);
        model.addAttribute("tongQuan", tongQuan);
        model.addAttribute("hieuSuatNhanVien", hieuSuatNhanVien);
        model.addAttribute("startDate", startDate != null ? startDate : LocalDate.now().minusDays(30));
        model.addAttribute("endDate", endDate != null ? endDate : LocalDate.now());
        model.addAttribute("activeMenu", "thongke");

        return "thongke/index";
    }

    /**
     * Trang "Thống kê của tôi" dành cho NHÂN VIÊN
     */
    @GetMapping("/ca-nhan")
    public String viewThongKeCaNhan(
            @RequestParam(required = false)
            @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate startDate,
            @RequestParam(required = false)
            @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate endDate,
            Authentication authentication,
            Model model) {

        // ⭐ SỬA: Chuyển LocalDate sang LocalDateTime
        LocalDateTime startDateTime;
        LocalDateTime endDateTime;

        if (startDate == null) {
            LocalDate defaultStart = LocalDate.now().minusDays(30);
            startDateTime = defaultStart.atStartOfDay();
        } else {
            startDateTime = startDate.atStartOfDay();
        }

        if (endDate == null) {
            endDateTime = LocalDate.now().atTime(23, 59, 59);
        } else {
            endDateTime = endDate.atTime(23, 59, 59);
        }

        NhanVien nv = nhanVienService.findByUsername(authentication.getName());

        model.addAttribute("activeMenu", "thongkecanhan");
        model.addAttribute("startDate", startDate != null ? startDate : LocalDate.now().minusDays(30));
        model.addAttribute("endDate", endDate != null ? endDate : LocalDate.now());

        if (nv == null) {
            model.addAttribute("loi", "Tài khoản của bạn chưa được liên kết với hồ sơ nhân viên nào. " +
                    "Vui lòng liên hệ quản trị viên để được gán hồ sơ nhân viên cho tài khoản này.");
            return "thongke/canhan";
        }

        // ⭐ SỬA: Dùng LocalDateTime cho service
        List<ThongKeDoanhThuDTO> thongKeNgay =
                thongKeService.thongKeDoanhThuCaNhanTheoNgay(nv.getMaNhanVien(), startDateTime, endDateTime);

        ThongKeTongQuanDTO tongQuan =
                thongKeService.thongKeTongQuanCaNhan(nv.getMaNhanVien(), startDateTime, endDateTime);

        // ⭐ SỬA: Dùng LocalDate cho chấm công
        NhanVienHieuSuatDTO chamCong =
                thongKeService.thongKeChamCongCaNhan(
                        nv.getMaNhanVien(),
                        startDate != null ? startDate : LocalDate.now().minusDays(30),
                        endDate != null ? endDate : LocalDate.now()
                );

        model.addAttribute("nhanVien", nv);
        model.addAttribute("thongKeNgay", thongKeNgay);
        model.addAttribute("tongQuan", tongQuan);
        model.addAttribute("chamCong", chamCong);

        return "thongke/canhan";
    }
}