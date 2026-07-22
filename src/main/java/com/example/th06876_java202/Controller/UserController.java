package com.example.th06876_java202.Controller;

import com.example.th06876_java202.Entity.*;
import com.example.th06876_java202.Service.*;
import com.example.th06876_java202.Storefront.DangKyKhachHangDTO;
import com.example.th06876_java202.Storefront.SanPhamCardVM;
import com.example.th06876_java202.Storefront.SanPhamHienThiService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

import java.time.LocalDate;
import java.util.Comparator;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Trang gốc "/": điều hướng theo vai trò.
 *  - ADMIN  → dashboard quản trị (account/admin/home) — GIỮ NGUYÊN số liệu như trước.
 *  - STAFF  → dashboard nhân viên (account/staff/home) — GIỮ NGUYÊN + sửa lỗi so sánh ngày.
 *  - Khách / USER → TRANG CHỦ website bán hàng FS Shoes (mới xây dựng lại).
 * Kèm đăng nhập / đăng ký tài khoản khách hàng.
 */
@Controller
@RequiredArgsConstructor
public class UserController {
    private final TaiKhoanService taiKhoanService;
    private final HoaDonService hoaDonService;
    private final KhachHangService khachHangService;
    private final SanPhamService sanPhamService;
    private final SanPhamChiTietService sanPhamChiTietService;
    private final ThongKeService thongKeService;
    private final DanhMucSanPhamService danhMucSanPhamService;
    private final ThuongHieuService thuongHieuService;
    private final SanPhamHienThiService sanPhamHienThiService;
    private final GiamGiaService giamGiaService;

    @GetMapping("/")
    public String index(Authentication authentication, Model model) {
        if (authentication != null && authentication.isAuthenticated()) {
            boolean isAdmin = authentication.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
            boolean isStaff = authentication.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_STAFF"));

            if (isAdmin) {
                // === DỮ LIỆU CHO ADMIN ===
                ThongKeTongQuanDTO tongQuan = thongKeService.thongKeTongQuan();
                model.addAttribute("tongQuan", tongQuan);

                // Thống kê theo ngày cho biểu đồ (7 ngày gần nhất)
                LocalDateTime endDate = LocalDateTime.now();
                LocalDateTime startDate = endDate.minusDays(7);
                List<ThongKeDoanhThuDTO> thongKeNgay = thongKeService.thongKeDoanhThuTheoNgay(startDate, endDate);
                model.addAttribute("thongKeNgay", thongKeNgay);

                List<KhachHang> khachHangs = khachHangService.getAllKhachHang();
                model.addAttribute("tongKhachHang", khachHangs != null ? khachHangs.size() : 0);

                List<SanPham> sanPhams = sanPhamService.getAll();
                model.addAttribute("tongSanPham", sanPhams != null ? sanPhams.size() : 0);

                List<SanPhamChiTiet> spct = sanPhamChiTietService.getalll();
                long sapHet = spct.stream()
                        .filter(s -> s.getSoLuongTon() != null && s.getSoLuongTon() <= 10 && s.getSoLuongTon() > 0)
                        .count();
                model.addAttribute("sanPhamSapHet", sapHet);

                List<HoaDon> tatCaDon = hoaDonService.getAll();
                List<HoaDon> hoaDonGanDay = tatCaDon.stream()
                        .sorted(Comparator.comparing(HoaDon::getNgayTao,
                                Comparator.nullsLast(Comparator.reverseOrder())))
                        .limit(10)
                        .toList();
                model.addAttribute("hoaDonGanDay", hoaDonGanDay);

                long dangXuLy = tatCaDon.stream()
                        .filter(h -> "Đang xử lý".equals(h.getTrangThai()) || "Chờ xác nhận".equals(h.getTrangThai()))
                        .count();
                long daGiao = tatCaDon.stream().filter(h -> "Đã giao".equals(h.getTrangThai())).count();
                long daHuy = tatCaDon.stream().filter(h -> "Đã huỷ".equals(h.getTrangThai())).count();
                model.addAttribute("donDangXuLy", dangXuLy);
                model.addAttribute("donDaGiao", daGiao);
                model.addAttribute("donDaHuy", daHuy);

                long donMoi = tatCaDon.stream().filter(h -> "Chờ xác nhận".equals(h.getTrangThai())).count();
                model.addAttribute("tongDonHangMoi", donMoi);

                return "account/admin/home";
            } else if (isStaff) {
                // === DỮ LIỆU CHO STAFF ===
                // Thống kê theo ngày cho biểu đồ (7 ngày gần nhất)
                LocalDateTime endDate = LocalDateTime.now();
                LocalDateTime startDate = endDate.minusDays(7);
                List<ThongKeDoanhThuDTO> thongKeNgay = thongKeService.thongKeDoanhThuTheoNgay(startDate, endDate);
                model.addAttribute("thongKeNgay", thongKeNgay);

                List<HoaDon> tatCaDon = hoaDonService.getAll();
                List<HoaDon> hoaDonGanDay = tatCaDon.stream()
                        .sorted(Comparator.comparing(HoaDon::getNgayTao,
                                Comparator.nullsLast(Comparator.reverseOrder())))
                        .limit(10)
                        .toList();
                model.addAttribute("hoaDonGanDay", hoaDonGanDay);

                LocalDate today = LocalDate.now();

                // FIX: ngayTao là LocalDateTime nên phải so theo .toLocalDate()
                List<HoaDon> hoaDonHomNay = tatCaDon.stream()
                        .filter(h -> h.getNgayTao() != null && h.getNgayTao().toLocalDate().equals(today))
                        .toList();
                model.addAttribute("donHomNay", hoaDonHomNay.size());

                double doanhThuHomNay = hoaDonHomNay.stream()
                        .filter(h -> "Đã giao".equals(h.getTrangThai()) || "Đã thanh toán".equals(h.getTrangThai()))
                        .mapToDouble(h -> h.getTongTien() != null ? h.getTongTien().doubleValue() : 0)
                        .sum();
                model.addAttribute("doanhThuHomNay", String.format("%,.0f", doanhThuHomNay));

                long dangXuLy = tatCaDon.stream()
                        .filter(h -> "Đang xử lý".equals(h.getTrangThai()) || "Chờ xác nhận".equals(h.getTrangThai()))
                        .count();
                model.addAttribute("donDangXuLy", dangXuLy);

                List<KhachHang> khachHangs = khachHangService.getAllKhachHang();
                long khachMoi = khachHangs.stream()
                        .filter(k -> k.getNgayDangKy() != null && k.getNgayDangKy().equals(today))
                        .count();
                model.addAttribute("khachMoiHomNay", khachMoi);

                long donMoi = tatCaDon.stream().filter(h -> "Chờ xác nhận".equals(h.getTrangThai())).count();
                model.addAttribute("donHangMoi", donMoi);

                return "account/staff/home";
            }
        }

        // === KHÁCH / KHÁCH HÀNG: TRANG CHỦ website bán hàng FS Shoes ===
        List<SanPham> dangBan = sanPhamService.getAll().stream()
                .filter(sp -> Boolean.TRUE.equals(sp.getTrangThai()))
                .toList();
        List<SanPhamCardVM> cards = sanPhamHienThiService.taoDanhSachCard(dangBan);

        // Mới nhất (mã lớn hơn = tạo sau)
        List<SanPhamCardVM> sanPhamMoi = cards.stream()
                .sorted(Comparator.comparing(SanPhamCardVM::getMaSanPham,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(8).toList();

        // Bán chạy: CHỈ sản phẩm đạt MỐC bán tối thiểu (fsshoes.ban-chay-toi-thieu,
        // mặc định 5 sản phẩm đã bán qua đơn Đã giao/Đã thanh toán) — shop mới chưa đủ
        // mốc thì khu này tự ẩn thay vì độn sản phẩm 0 lượt bán vào cho đủ 8 ô.
        List<SanPhamCardVM> sanPhamBanChay = cards.stream()
                .filter(SanPhamCardVM::isBanChay)
                .sorted(Comparator.comparingLong(SanPhamCardVM::getDaBan).reversed())
                .limit(8).toList();

        // Đang khuyến mãi (giảm sâu lên trước)
        List<SanPhamCardVM> sanPhamKhuyenMai = cards.stream()
                .filter(c -> c.getPhanTramGiam() != null && c.getPhanTramGiam() > 0)
                .sorted(Comparator.comparingInt(
                        (SanPhamCardVM c) -> c.getPhanTramGiam() != null ? c.getPhanTramGiam() : 0).reversed())
                .limit(8).toList();

        // Đánh giá tốt nhất
        List<SanPhamCardVM> sanPhamDanhGiaCao = cards.stream()
                .filter(c -> c.getSoLuotDanhGia() > 0)
                .sorted(Comparator.comparingDouble(SanPhamCardVM::getDiemTrungBinh).reversed()
                        .thenComparing(Comparator.comparingLong(SanPhamCardVM::getSoLuotDanhGia).reversed()))
                .limit(4).toList();

        model.addAttribute("sanPhamMoi", sanPhamMoi);
        model.addAttribute("sanPhamBanChay", sanPhamBanChay);
        model.addAttribute("banChayToiThieu", sanPhamHienThiService.getBanChayToiThieu());
        model.addAttribute("sanPhamKhuyenMai", sanPhamKhuyenMai);
        model.addAttribute("sanPhamDanhGiaCao", sanPhamDanhGiaCao);
        model.addAttribute("tongSoSanPham", cards.size());
        model.addAttribute("danhMucs", danhMucSanPhamService.getAll().stream()
                .filter(DanhMucSanPham::isTrangThai).toList());
        model.addAttribute("thuongHieus", thuongHieuService.findAll().stream()
                .filter(ThuongHieu::isTrangThai).toList());

        // Voucher công khai đang chạy (mời khách săn mã)
        try {
            List<GiamGia> voucherCongKhai = giamGiaService.getVoucherKhaDungChoKhachHang(null);
            model.addAttribute("voucherCongKhai",
                    voucherCongKhai.stream().limit(4).toList());
        } catch (Exception e) {
            model.addAttribute("voucherCongKhai", List.of());
        }

        return "trangchu/index";
    }

    @GetMapping("/login")
    public String login() {
        return "account/user/login";
    }

    @GetMapping("/register")
    public String register(Model model) {
        model.addAttribute("dangKy", new DangKyKhachHangDTO());
        return "account/user/register";
    }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("dangKy") DangKyKhachHangDTO dangKy,
                           BindingResult result,
                           Model model) {

        if (!result.hasErrors() && !dangKy.getMatKhau().equals(dangKy.getXnMatKhau())) {
            result.rejectValue("xnMatKhau", "error.dangKy", "Mật khẩu xác nhận không khớp.");
        }
        if (!result.hasFieldErrors("tenDangNhap") && taiKhoanService.isTenDangNhapExist(dangKy.getTenDangNhap())) {
            result.rejectValue("tenDangNhap", "error.dangKy", "Tên đăng nhập đã tồn tại.");
        }

        if (result.hasErrors()) {
            return "account/user/register";
        }

        TaiKhoan taiKhoan = new TaiKhoan();
        taiKhoan.setTenDangNhap(dangKy.getTenDangNhap().trim());
        taiKhoan.setMatKhau(dangKy.getMatKhau());

        // Đăng ký chỉ thu thập tên đăng nhập/mật khẩu. Các thông tin hồ sơ (họ tên, SĐT, email,
        // giới tính...) để trống (NULL), khách hàng sẽ tự bổ sung sau trong mục "Tài khoản của tôi".
        String maKH = khachHangService.generateMaKH();

        KhachHang khachHang = new KhachHang();
        khachHang.setMaKH(maKH);

        taiKhoanService.registerCustomer(taiKhoan, khachHang);

        return "redirect:/login?registered";
    }

    @GetMapping("/accessDenied")
    public String deny() {
        return "account/user/deny";
    }
}
