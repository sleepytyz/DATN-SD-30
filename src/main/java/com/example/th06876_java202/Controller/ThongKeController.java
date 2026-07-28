package com.example.th06876_java202.Controller;

import com.example.th06876_java202.Entity.NhanVien;
import com.example.th06876_java202.Entity.NhanVienHieuSuatDTO;
import com.example.th06876_java202.Entity.ThongKeDoanhThuDTO;
import com.example.th06876_java202.Entity.ThongKeTongQuanDTO;
import com.example.th06876_java202.Service.NhanVienService;
import com.example.th06876_java202.Service.ThongKeService;
import com.example.th06876_java202.Service.ExcelExportService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.io.ByteArrayInputStream;
import java.time.LocalDateTime;
import java.util.List;

@Controller
@RequestMapping("/thong-ke")
@RequiredArgsConstructor
public class ThongKeController {

    private final ThongKeService thongKeService;
    private final NhanVienService nhanVienService;
    private final ExcelExportService excelExportService;

    /**
     * Trang thống kê tổng quan cho ADMIN: doanh thu toàn cửa hàng + hiệu suất
     * (doanh số & chấm công) của từng nhân viên.
     */
    @GetMapping("/doanh-thu")
    public String viewThongKeDoanhThu(
            // [SỬA] Ô date của form chỉ gửi 'yyyy-MM-dd' (không có giờ) nên phải nhận
            // bằng LocalDate, không dùng LocalDateTime (sẽ lỗi 400 khi parse).
            @RequestParam(name = "startDate", required = false)
            @DateTimeFormat(pattern = "yyyy-MM-dd") java.time.LocalDate startDateInput,
            @RequestParam(name = "endDate", required = false)
            @DateTimeFormat(pattern = "yyyy-MM-dd") java.time.LocalDate endDateInput,
            // [MỚI] Bộ lọc nhanh: homnay | tuannay | thangnay | namnay
            @RequestParam(required = false) String loc,
            Model model) {

        // Chuyển ô ngày (LocalDate) sang LocalDateTime để dùng cho truy vấn bên dưới
        LocalDateTime startDate = (startDateInput != null) ? startDateInput.atStartOfDay() : null;
        LocalDateTime endDate   = (endDateInput   != null) ? endDateInput.atStartOfDay()   : null;

        // ============================================================
        // [MỚI] BỘ LỌC NHANH - ưu tiên hơn ngày chọn tay
        // ============================================================
        java.time.LocalDate homNay = java.time.LocalDate.now();
        if (loc != null && !loc.isBlank()) {
            switch (loc) {
                case "homnay":
                    startDate = homNay.atStartOfDay();
                    endDate = homNay.atStartOfDay();
                    break;
                case "tuannay":
                    // Tuần này: từ Thứ 2 đến Chủ nhật
                    startDate = homNay.with(java.time.DayOfWeek.MONDAY).atStartOfDay();
                    endDate = homNay.with(java.time.DayOfWeek.SUNDAY).atStartOfDay();
                    break;
                case "thangnay":
                    startDate = homNay.withDayOfMonth(1).atStartOfDay();
                    endDate = homNay.withDayOfMonth(homNay.lengthOfMonth()).atStartOfDay();
                    break;
                case "namnay":
                    startDate = homNay.withDayOfYear(1).atStartOfDay();
                    endDate = homNay.withDayOfYear(homNay.lengthOfYear()).atStartOfDay();
                    break;
                default:
                    break; // giá trị lạ -> bỏ qua, dùng ngày chọn tay
            }
        }

        if (startDate == null) {
            endDate = LocalDateTime.now();
            startDate = endDate.minusDays(30);
        }
        if (endDate == null) {
            endDate = LocalDateTime.now();
        }
        // Bao trọn hết ngày endDate (nếu không, đơn tạo lúc 15h hôm nay sẽ bị loại
        // khi endDate = hôm nay 00:00 do người dùng chỉ chọn ngày, không chọn giờ).
        LocalDateTime endDateInclusive = endDate.toLocalDate().atTime(23, 59, 59);

        List<ThongKeDoanhThuDTO> thongKeNgay =
                thongKeService.thongKeDoanhThuTheoNgay(startDate, endDateInclusive);

        // [SỬA] Trước đây gọi thongKeTongQuan() không truyền ngày -> luôn ra số liệu
        // toàn bộ lịch sử, lệch với bảng/biểu đồ bên dưới đã lọc theo ngày.
        ThongKeTongQuanDTO tongQuan = thongKeService.thongKeTongQuan(startDate, endDateInclusive);

        // [MỚI] Hiệu suất từng nhân viên trong đúng khoảng ngày đang xem
        List<NhanVienHieuSuatDTO> hieuSuatNhanVien =
                thongKeService.thongKeHieuSuatNhanVien(startDate, endDateInclusive);

        // ============================================================
        // [MỚI] THỐNG KÊ NÂNG CAO
        // ============================================================
        // Doanh thu THỰC TẾ (đã thu tiền) vs DỰ KIẾN (đơn còn đang chạy)
        // Top sản phẩm bán chạy trong khoảng đang xem
        model.addAttribute("topSanPham",
                thongKeService.layTopSanPhamBanChay(startDate, endDateInclusive, 5));

        // Sản phẩm sắp hết hàng (tồn <= 10)
        model.addAttribute("sanPhamSapHet", thongKeService.sanPhamSapHetHang(10));

        // [MỚI - LIÊN QUAN GIAO CA] Doanh thu theo từng ca làm việc (sáng/chiều/tối)
        model.addAttribute("doanhThuTheoCa",
                thongKeService.doanhThuTheoCa(startDate, endDateInclusive));

        // [MỚI] Danh sách từng đơn đã bán trong khoảng ngày
        model.addAttribute("danhSachDon",
                thongKeService.danhSachDonDaBan(startDate, endDateInclusive));

        model.addAttribute("thongKeNgay", thongKeNgay);
        model.addAttribute("tongQuan", tongQuan);
        model.addAttribute("hieuSuatNhanVien", hieuSuatNhanVien);
        model.addAttribute("startDate", startDate);
        model.addAttribute("endDate", endDate);
        model.addAttribute("locHienTai", loc);   // để tô sáng nút lọc đang chọn
        model.addAttribute("activeMenu", "thongke");

        return "thongke/index";
    }

    /**
     * [MỚI] Xuất Excel thống kê theo khoảng ngày / bộ lọc nhanh đang chọn.
     * Nhận cùng tham số như trang thống kê để xuất đúng dữ liệu người dùng đang xem.
     */
    @GetMapping("/xuat-excel")
    public ResponseEntity<InputStreamResource> xuatExcelThongKe(
            @RequestParam(name = "startDate", required = false)
            @DateTimeFormat(pattern = "yyyy-MM-dd") java.time.LocalDate startDateInput,
            @RequestParam(name = "endDate", required = false)
            @DateTimeFormat(pattern = "yyyy-MM-dd") java.time.LocalDate endDateInput,
            @RequestParam(required = false) String loc) {

        LocalDateTime startDate = (startDateInput != null) ? startDateInput.atStartOfDay() : null;
        LocalDateTime endDate   = (endDateInput   != null) ? endDateInput.atStartOfDay()   : null;

        // Lặp lại đúng logic lọc của trang thống kê
        java.time.LocalDate homNay = java.time.LocalDate.now();
        String kyThongKe = "Tùy chọn";
        if (loc != null && !loc.isBlank()) {
            switch (loc) {
                case "homnay":
                    startDate = homNay.atStartOfDay(); endDate = homNay.atStartOfDay();
                    kyThongKe = "Hôm nay (" + homNay + ")"; break;
                case "tuannay":
                    startDate = homNay.with(java.time.DayOfWeek.MONDAY).atStartOfDay();
                    endDate = homNay.with(java.time.DayOfWeek.SUNDAY).atStartOfDay();
                    kyThongKe = "Tuần này"; break;
                case "thangnay":
                    startDate = homNay.withDayOfMonth(1).atStartOfDay();
                    endDate = homNay.withDayOfMonth(homNay.lengthOfMonth()).atStartOfDay();
                    kyThongKe = "Tháng " + homNay.getMonthValue() + "/" + homNay.getYear(); break;
                case "namnay":
                    startDate = homNay.withDayOfYear(1).atStartOfDay();
                    endDate = homNay.withDayOfYear(homNay.lengthOfYear()).atStartOfDay();
                    kyThongKe = "Năm " + homNay.getYear(); break;
                default: break;
            }
        }
        if (startDate == null) { endDate = LocalDateTime.now(); startDate = endDate.minusDays(30); }
        if (endDate == null) { endDate = LocalDateTime.now(); }
        LocalDateTime endDateInclusive = endDate.toLocalDate().atTime(23, 59, 59);

        if ("Tùy chọn".equals(kyThongKe)) {
            kyThongKe = "Từ " + startDate.toLocalDate() + " đến " + endDate.toLocalDate();
        }

        List<ThongKeDoanhThuDTO> thongKeNgay =
                thongKeService.thongKeDoanhThuTheoNgay(startDate, endDateInclusive);
        List<java.util.Map<String, Object>> danhSachDon =
                thongKeService.danhSachDonDaBan(startDate, endDateInclusive);
        List<NhanVienHieuSuatDTO> hieuSuatNhanVien =
                thongKeService.thongKeHieuSuatNhanVien(startDate, endDateInclusive);

        ByteArrayInputStream excel = excelExportService.exportThongKeToExcel(
                kyThongKe, thongKeNgay, danhSachDon, hieuSuatNhanVien);

        String tenFile = "ThongKe_" + java.time.LocalDate.now() + ".xlsx";
        HttpHeaders headers = new HttpHeaders();
        headers.add(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + tenFile);

        return ResponseEntity.ok()
                .headers(headers)
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(new InputStreamResource(excel));
    }
    public String viewThongKeCaNhan(
            @RequestParam(name = "startDate", required = false)
            @DateTimeFormat(pattern = "yyyy-MM-dd") java.time.LocalDate startDateInput,
            @RequestParam(name = "endDate", required = false)
            @DateTimeFormat(pattern = "yyyy-MM-dd") java.time.LocalDate endDateInput,
            Authentication authentication,
            Model model) {

        LocalDateTime startDate = (startDateInput != null) ? startDateInput.atStartOfDay() : null;
        LocalDateTime endDate   = (endDateInput   != null) ? endDateInput.atStartOfDay()   : null;

        if (startDate == null) {
            endDate = LocalDateTime.now();
            startDate = endDate.minusDays(30);
        }
        if (endDate == null) {
            endDate = LocalDateTime.now();
        }
        LocalDateTime endDateInclusive = endDate.toLocalDate().atTime(23, 59, 59);

        NhanVien nv = nhanVienService.findByUsername(authentication.getName());
        model.addAttribute("activeMenu", "thongkecanhan");
        model.addAttribute("startDate", startDate);
        model.addAttribute("endDate", endDate);

        if (nv == null) {
            model.addAttribute("loi", "Tài khoản của bạn chưa được liên kết với hồ sơ nhân viên nào. " +
                    "Vui lòng liên hệ quản trị viên để được gán hồ sơ nhân viên cho tài khoản này.");
            return "thongke/canhan";
        }

        List<ThongKeDoanhThuDTO> thongKeNgay =
                thongKeService.thongKeDoanhThuCaNhanTheoNgay(nv.getMaNhanVien(), startDate, endDateInclusive);
        ThongKeTongQuanDTO tongQuan =
                thongKeService.thongKeTongQuanCaNhan(nv.getMaNhanVien(), startDate, endDateInclusive);
        NhanVienHieuSuatDTO chamCong =
                thongKeService.thongKeChamCongCaNhan(nv.getMaNhanVien(), startDate.toLocalDate(), endDate.toLocalDate());

        model.addAttribute("nhanVien", nv);
        model.addAttribute("thongKeNgay", thongKeNgay);
        model.addAttribute("tongQuan", tongQuan);
        model.addAttribute("chamCong", chamCong);

        return "thongke/canhan";
    }
}
