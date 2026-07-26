package com.example.th06876_java202.Controller;

import com.example.th06876_java202.Entity.NhanVien;
import com.example.th06876_java202.Entity.NhanVienHieuSuatDTO;
import com.example.th06876_java202.Entity.ThongKeDoanhThuDTO;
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

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Controller
@RequestMapping("/thong-ke")
@RequiredArgsConstructor
public class ThongKeController {

    private final ThongKeService thongKeService;
    private final NhanVienService nhanVienService;

    @GetMapping("/doanh-thu")
    public String viewThongKeDoanhThu(
            @RequestParam(required = false)
            @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate startDate,
            @RequestParam(required = false)
            @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate endDate,
            @RequestParam(required = false) String loc,
            Model model) {

        LocalDate homNay = LocalDate.now();
        LocalDateTime startDateTime = null;
        LocalDateTime endDateTime = null;

        if (loc != null && !loc.isBlank()) {
            switch (loc) {
                case "homnay":
                    startDateTime = homNay.atStartOfDay();
                    endDateTime = homNay.atStartOfDay();
                    break;
                case "tuannay":
                    startDateTime = homNay.with(DayOfWeek.MONDAY).atStartOfDay();
                    endDateTime = homNay.atStartOfDay();
                    break;
                case "thangnay":
                    startDateTime = homNay.withDayOfMonth(1).atStartOfDay();
                    endDateTime = homNay.atStartOfDay();
                    break;
                case "namnay":
                    startDateTime = homNay.withDayOfYear(1).atStartOfDay();
                    endDateTime = homNay.atStartOfDay();
                    break;
                default:
                    break;
            }
        }

        if (startDate != null) {
            startDateTime = startDate.atStartOfDay();
        }
        if (endDate != null) {
            endDateTime = endDate.atTime(23, 59, 59);
        }

        if (startDateTime == null) {
            endDateTime = LocalDateTime.now();
            startDateTime = endDateTime.minusDays(30);
        }
        if (endDateTime == null) {
            endDateTime = LocalDateTime.now();
        }
        LocalDateTime endDateInclusive = endDateTime.toLocalDate().atTime(23, 59, 59);

        List<ThongKeDoanhThuDTO> thongKeNgay =
                thongKeService.thongKeDoanhThuTheoNgay(startDateTime, endDateInclusive);
        ThongKeTongQuanDTO tongQuan = thongKeService.thongKeTongQuan(startDateTime, endDateInclusive);
        List<NhanVienHieuSuatDTO> hieuSuatNhanVien =
                thongKeService.thongKeHieuSuatNhanVien(startDateTime, endDateInclusive);

        model.addAttribute("doanhThuThucTe",
                thongKeService.doanhThuThucTe(startDateTime, endDateInclusive));
        model.addAttribute("doanhThuDuKien",
                thongKeService.doanhThuDuKien(startDateTime, endDateInclusive));
        model.addAttribute("topSanPham",
                thongKeService.layTopSanPhamBanChay(startDateTime, endDateInclusive, 10));
        model.addAttribute("sanPhamSapHet", thongKeService.sanPhamSapHetHang(10));
        model.addAttribute("doanhThuTheoCa",
                thongKeService.doanhThuTheoCa(startDateTime, endDateInclusive));
        model.addAttribute("danhSachDon",
                thongKeService.danhSachDonDaBan(startDateTime, endDateInclusive));

        model.addAttribute("thongKeNgay", thongKeNgay);
        model.addAttribute("tongQuan", tongQuan);
        model.addAttribute("hieuSuatNhanVien", hieuSuatNhanVien);
        model.addAttribute("startDate", startDateTime);
        model.addAttribute("endDate", endDateTime);
        model.addAttribute("locHienTai", loc);
        model.addAttribute("activeMenu", "thongke");

        return "thongke/index";
    }

    @GetMapping("/ca-nhan")
    public String viewThongKeCaNhan(
            @RequestParam(required = false)
            @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate startDate,
            @RequestParam(required = false)
            @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate endDate,
            Authentication authentication,
            Model model) {

        LocalDateTime startDateTime = null;
        LocalDateTime endDateTime = null;

        if (startDate != null) {
            startDateTime = startDate.atStartOfDay();
        }
        if (endDate != null) {
            endDateTime = endDate.atTime(23, 59, 59);
        }

        if (startDateTime == null) {
            endDateTime = LocalDateTime.now();
            startDateTime = endDateTime.minusDays(30);
        }
        if (endDateTime == null) {
            endDateTime = LocalDateTime.now();
        }

        LocalDateTime endDateInclusive = endDateTime.toLocalDate().atTime(23, 59, 59);

        NhanVien nv = nhanVienService.findByUsername(authentication.getName());
        model.addAttribute("activeMenu", "thongkecanhan");
        model.addAttribute("startDate", startDateTime);
        model.addAttribute("endDate", endDateTime);

        if (nv == null) {
            model.addAttribute("loi", "Tài khoản của bạn chưa được liên kết với hồ sơ nhân viên nào. " +
                    "Vui lòng liên hệ quản trị viên để được gán hồ sơ nhân viên cho tài khoản này.");
            return "thongke/canhan";
        }

        List<ThongKeDoanhThuDTO> thongKeNgay =
                thongKeService.thongKeDoanhThuCaNhanTheoNgay(nv.getMaNhanVien(), startDateTime, endDateInclusive);
        ThongKeTongQuanDTO tongQuan =
                thongKeService.thongKeTongQuanCaNhan(nv.getMaNhanVien(), startDateTime, endDateInclusive);
        NhanVienHieuSuatDTO chamCong =
                thongKeService.thongKeChamCongCaNhan(nv.getMaNhanVien(), startDateTime.toLocalDate(), endDateTime.toLocalDate());

        model.addAttribute("nhanVien", nv);
        model.addAttribute("thongKeNgay", thongKeNgay);
        model.addAttribute("tongQuan", tongQuan);
        model.addAttribute("chamCong", chamCong);

        return "thongke/canhan";
    }
}