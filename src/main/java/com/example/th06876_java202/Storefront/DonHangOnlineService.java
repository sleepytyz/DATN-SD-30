package com.example.th06876_java202.Storefront;

import com.example.th06876_java202.Entity.*;
import com.example.th06876_java202.Repository.HoaDonRepo;
import com.example.th06876_java202.Repository.SanPhamChiTietRepository;
import com.example.th06876_java202.Service.GiamGiaService;
import com.example.th06876_java202.Service.HoaDonChiTietService;
import com.example.th06876_java202.Service.SanPhamChiTietService;
import com.example.th06876_java202.realtime.ThongBaoRealtimeService;
import com.example.th06876_java202.realtime.TrangThaiModuleService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class DonHangOnlineService {

    private final HoaDonRepo hoaDonRepo;
    private final HoaDonChiTietService hoaDonChiTietService;
    private final SanPhamChiTietService sanPhamChiTietService;
    private final SanPhamChiTietRepository sanPhamChiTietRepository;
    private final KhuyenMaiService khuyenMaiService;
    private final GiamGiaService giamGiaService;
    private final GiaoHangNhanhService giaoHangNhanhService;
    private final ThongBaoRealtimeService thongBaoRealtimeService;
    private final TrangThaiModuleService trangThaiModuleService;

    private static int khaDung(SanPhamChiTiet s) {
        int ton = s.getSoLuongTon() != null ? s.getSoLuongTon() : 0;
        int giu = s.getSoLuongDangGiu() != null ? s.getSoLuongDangGiu() : 0;
        return Math.max(0, ton - giu);
    }

    @Transactional
    public HoaDon datHang(KhachHang khachHang, GioHang gioHang, String diaChiGiaoHang,
                          String phuongThucThanhToan, String ghiChu) {
        return datHang(khachHang, gioHang, diaChiGiaoHang, phuongThucThanhToan, ghiChu, null, null);
    }

    @Transactional
    public HoaDon datHang(KhachHang khachHang, GioHang gioHang, String diaChiGiaoHang,
                          String phuongThucThanhToan, String ghiChu,
                          Integer maQuanHuyenGHN, String maPhuongXaGHN) {

        if (gioHang == null || gioHang.isEmpty()) {
            throw new DatHangException("Giỏ hàng của bạn đang trống.");
        }
        if (diaChiGiaoHang == null || diaChiGiaoHang.isBlank()) {
            throw new DatHangException("Vui lòng chọn hoặc nhập địa chỉ giao hàng.");
        }

        List<HoaDonChiTiet> dsChiTiet = new ArrayList<>();
        List<SanPhamChiTiet> dsCanLuuLaiTon = new ArrayList<>();
        BigDecimal tongTienHang = BigDecimal.ZERO;
        Map<String, GioHangItem> banSao = new LinkedHashMap<>(gioHang.getDanhSach());

        for (Map.Entry<String, GioHangItem> entry : banSao.entrySet()) {
            String maSPCT = entry.getKey();
            int soLuong = entry.getValue().getSoLuong();
            SanPhamChiTiet spct = sanPhamChiTietRepository.khoaBienTheDeDatHang(maSPCT)
                    .orElseThrow(() -> new DatHangException(
                            "Một sản phẩm trong giỏ hàng không còn tồn tại, vui lòng kiểm tra lại giỏ hàng."));

            String tenSp = (spct.getSanPham() != null ? spct.getSanPham().getTenSanPham() : "Sản phẩm");
            String ttBienThe = spct.getTrangThai();
            if ("Ngừng bán".equals(ttBienThe) || "Ngừng kinh doanh".equals(ttBienThe)) {
                throw new DatHangException("Sản phẩm \"" + tenSp + "\" đã ngừng kinh doanh. Vui lòng xoá khỏi giỏ hàng.");
            }

            int dangGiu = spct.getSoLuongDangGiu() != null ? spct.getSoLuongDangGiu() : 0;
            int soKhaDung = khaDung(spct);
            if (soKhaDung < soLuong) {
                throw new DatHangException("Rất tiếc, sản phẩm \"" + tenSp + "\" hiện chỉ còn "
                        + soKhaDung + " sản phẩm có thể đặt"
                        + (dangGiu > 0 ? " (một phần tồn kho đang được khách khác giữ chỗ)" : "")
                        + ". Vui lòng cập nhật lại giỏ hàng.");
            }

            int phanTramGiam = khuyenMaiService.phanTramGiamChoBienThe(spct.getSanPham(), maSPCT);
            BigDecimal donGiaGoc = spct.getGiaBan() != null ? spct.getGiaBan() : BigDecimal.ZERO;
            BigDecimal donGiaSauGiam = khuyenMaiService.giaSauGiam(donGiaGoc, phanTramGiam);
            BigDecimal tienGiamDong = donGiaGoc.subtract(donGiaSauGiam).multiply(BigDecimal.valueOf(soLuong));
            BigDecimal thanhTienDong = donGiaSauGiam.multiply(BigDecimal.valueOf(soLuong));

            HoaDonChiTiet ct = new HoaDonChiTiet();
            ct.setSanPhamChiTiet(spct);
            ct.setSoLuong(soLuong);
            ct.setDonGia(donGiaGoc);
            ct.setTienGiam(tienGiamDong);
            ct.setThanhTien(thanhTienDong);
            dsChiTiet.add(ct);

            tongTienHang = tongTienHang.add(thanhTienDong);
            spct.setSoLuongDangGiu(dangGiu + soLuong);
            dsCanLuuLaiTon.add(spct);
        }
        GiamGia voucher = null;
        BigDecimal soTienGiamVoucher = BigDecimal.ZERO;
        String maKhachHang = khachHang != null ? khachHang.getMaKH() : null;
        if (gioHang.getMaGiamGiaApDung() != null) {
            GiamGia gg = giamGiaService.getGiamGiaById(gioHang.getMaGiamGiaApDung()).orElse(null);
            String loi = giamGiaService.kiemTraVoucherHopLe(gg, maKhachHang, tongTienHang);
            if (loi == null) {
                voucher = gg;
                soTienGiamVoucher = giamGiaService.tinhSoTienGiam(gg, tongTienHang);
            }
        }

        BigDecimal tienSauVoucher = tongTienHang.subtract(soTienGiamVoucher);
        BigDecimal tienShip = BigDecimal.ZERO;
        if (tienSauVoucher.compareTo(GioHangService.NGUONG_FREESHIP) < 0) {
            int tongSoLuongDat = banSao.values().stream()
                    .mapToInt(it -> it.getSoLuong() != null ? it.getSoLuong() : 0).sum();
            Integer phiGHN = giaoHangNhanhService.tinhPhi(maQuanHuyenGHN, maPhuongXaGHN,
                    tongSoLuongDat, tienSauVoucher.longValue());
            tienShip = phiGHN != null ? BigDecimal.valueOf(phiGHN) : GioHangService.PHI_SHIP_MAC_DINH;
        }
        BigDecimal tongThanhToan = tienSauVoucher.add(tienShip);
        if (tongThanhToan.compareTo(BigDecimal.ZERO) < 0) tongThanhToan = BigDecimal.ZERO;

        HoaDon hoaDon = new HoaDon();
        hoaDon.setMaHoaDon(taoMaHoaDon());
        hoaDon.setMaKhachHang(khachHang);
        hoaDon.setMaNhanVien(null);
        hoaDon.setMaGiamGia(voucher);
        hoaDon.setTongTien(tongThanhToan);
        hoaDon.setTienShip(tienShip);
        hoaDon.setPhuongThucThanhToan(phuongThucThanhToan);
        String ptThuong = phuongThucThanhToan != null ? phuongThucThanhToan.toLowerCase() : "";
        boolean thanhToanOnline = ptThuong.contains("chuyển khoản") || ptThuong.contains("vnpay");
        hoaDon.setTrangThai(thanhToanOnline ? "Chờ thanh toán" : "Chờ xác nhận");
        hoaDon.setGhiChu(ghiChu);
        hoaDon.setNgayTao(LocalDateTime.now());
        hoaDon.setLoaiBan("Online");
        hoaDon.setDiaChiGiaoHang(diaChiGiaoHang);

        HoaDon hoaDonDaLuu = hoaDonRepo.save(hoaDon);

        for (HoaDonChiTiet ct : dsChiTiet) {
            ct.setMaHoaDon(hoaDonDaLuu);
        }
        hoaDonChiTietService.luuTatCa(dsChiTiet);
        for (SanPhamChiTiet spct : dsCanLuuLaiTon) {
            sanPhamChiTietService.them(spct);
        }

        if (voucher != null) {
            giamGiaService.giamSoLuongVoucher(voucher.getMaGiamGia());
            giamGiaService.danhDauDaSuDungChoKhachHang(maKhachHang, voucher.getMaGiamGia());
        }

        gioHang.xoaTatCa();

        thongBaoRealtimeService.donHangOnlineMoi(hoaDonDaLuu, dsChiTiet);
        for (SanPhamChiTiet spct : dsCanLuuLaiTon) {
            thongBaoRealtimeService.kiemTraVaCanhBaoTonKho(spct);
        }
        trangThaiModuleService.phatNgay();

        return hoaDonDaLuu;
    }

    private String taoMaHoaDon() {
        java.time.format.DateTimeFormatter fmt = java.time.format.DateTimeFormatter.ofPattern("yyMMddHHmmss");
        String base = "HD" + LocalDateTime.now().format(fmt);
        String ma = base;
        int suffix = 0;
        while (hoaDonRepo.existsById(ma)) {
            suffix++;
            ma = base + suffix;
            if (ma.length() > 20) {
                ma = "HD" + Long.toString(System.currentTimeMillis(), 36).toUpperCase();
                if (ma.length() > 20) ma = ma.substring(0, 20);
            }
        }
        return ma;
    }

    @Transactional
    public HoaDon xacNhanDonTruTonKho(HoaDon hoaDon) {
        if (hoaDon == null) {
            throw new DatHangException("Không tìm thấy đơn hàng.");
        }
        hoaDon = hoaDonRepo.khoaDonDeXuLy(hoaDon.getMaHoaDon())
                .orElseThrow(() -> new DatHangException("Không tìm thấy đơn hàng."));
        String ttHienTai = hoaDon.getTrangThai();
        if (!"Chờ xác nhận".equals(ttHienTai) && !"Chờ thanh toán".equals(ttHienTai)) {
            throw new DatHangException("Đơn ở trạng thái \"" + ttHienTai + "\" không thể xác nhận.");
        }

        List<HoaDonChiTiet> dsChiTiet = hoaDonChiTietService.findByHoaDOn(hoaDon);
        List<SanPhamChiTiet> dsDaTru = new ArrayList<>();

        for (HoaDonChiTiet ct : dsChiTiet) {
            SanPhamChiTiet ctSpct = ct.getSanPhamChiTiet();
            if (ctSpct == null || ctSpct.getMaSanPhamChiTiet() == null) continue;
            int soLuong = ct.getSoLuong() != null ? ct.getSoLuong() : 0;
            SanPhamChiTiet spct = sanPhamChiTietRepository
                    .khoaBienTheDeDatHang(ctSpct.getMaSanPhamChiTiet())
                    .orElseThrow(() -> new DatHangException(
                            "Một sản phẩm trong đơn không còn tồn tại, không thể xác nhận đơn."));

            String tenSp = (spct.getSanPham() != null ? spct.getSanPham().getTenSanPham() : "Sản phẩm");
            int ton = spct.getSoLuongTon() != null ? spct.getSoLuongTon() : 0;
            if (ton < soLuong) {
                throw new DatHangException("Không đủ tồn kho để xác nhận: sản phẩm \"" + tenSp
                        + "\" chỉ còn " + ton + " (đơn cần " + soLuong + "). Vui lòng nhập thêm hàng.");
            }

            spct.setSoLuongTon(ton - soLuong);
            int dangGiuHienTai = spct.getSoLuongDangGiu() != null ? spct.getSoLuongDangGiu() : 0;
            spct.setSoLuongDangGiu(Math.max(0, dangGiuHienTai - soLuong));
            sanPhamChiTietService.capNhatTrangThaii(spct);
            dsDaTru.add(spct);
        }

        for (SanPhamChiTiet spct : dsDaTru) {
            sanPhamChiTietService.them(spct);
        }

        String trangThaiCu = hoaDon.getTrangThai();
        hoaDon.setTrangThai("Đã xác nhận");
        hoaDonRepo.save(hoaDon);
        thongBaoRealtimeService.trangThaiDonThayDoi(hoaDon, trangThaiCu, "Quản lý bán hàng");
        for (SanPhamChiTiet spct : dsDaTru) {
            thongBaoRealtimeService.kiemTraVaCanhBaoTonKho(spct);
        }
        trangThaiModuleService.phatNgay();

        return hoaDon;
    }

    @Transactional
    public HoaDon khachXacNhanChuyenKhoan(HoaDon hoaDon, KhachHang khach) {
        if (hoaDon == null || khach == null || hoaDon.getMaKhachHang() == null
                || !khach.getMaKH().equals(hoaDon.getMaKhachHang().getMaKH())) {
            throw new DatHangException("Đơn hàng không hợp lệ.");
        }
        String pt = hoaDon.getPhuongThucThanhToan();
        if (pt == null || !pt.toLowerCase().contains("chuyển khoản")) {
            throw new DatHangException("Đơn này không thanh toán bằng chuyển khoản.");
        }
        if (!"Chờ thanh toán".equals(hoaDon.getTrangThai())) {
            throw new DatHangException("Đơn đã được xử lý thanh toán trước đó.");
        }
        ghiNhanChuyenKhoanChoXuLy(hoaDon);
        return hoaDon;
    }

    @Transactional
    public HoaDon thanhToanOnlineThanhCong(HoaDon hoaDon) {
        if (hoaDon == null) {
            throw new DatHangException("Không tìm thấy đơn hàng.");
        }
        HoaDon donKhoa = hoaDonRepo.khoaDonDeXuLy(hoaDon.getMaHoaDon())
                .orElseThrow(() -> new DatHangException("Không tìm thấy đơn hàng."));
        if (!"Chờ thanh toán".equals(donKhoa.getTrangThai())) {
            throw new DatHangException("Đơn không ở trạng thái chờ thanh toán.");
        }
        donKhoa.setNgayThanhToan(java.time.LocalDateTime.now());
        return xacNhanDonTruTonKho(donKhoa);
    }

    @Transactional
    public void ghiNhanChuyenKhoanChoXuLy(HoaDon hoaDon) {
        if (hoaDon == null) return;
        hoaDon = hoaDonRepo.khoaDonDeXuLy(hoaDon.getMaHoaDon()).orElse(null);
        if (hoaDon == null || !"Chờ thanh toán".equals(hoaDon.getTrangThai())) return;
        hoaDon.setNgayThanhToan(java.time.LocalDateTime.now());
        hoaDon.setTrangThai("Chờ xác nhận");
        hoaDonRepo.save(hoaDon);
        thongBaoRealtimeService.trangThaiDonThayDoi(hoaDon, "Chờ thanh toán", "Khách hàng (đã chuyển khoản)");
        trangThaiModuleService.phatNgay();
    }

    @Transactional
    public void huyDonHetHangSauThanhToan(HoaDon hoaDon) {
        if (hoaDon == null) return;
        hoaDon = hoaDonRepo.khoaDonDeXuLy(hoaDon.getMaHoaDon()).orElse(null);
        if (hoaDon == null || !"Chờ thanh toán".equals(hoaDon.getTrangThai())) return;
        hoaDon.setNgayThanhToan(java.time.LocalDateTime.now());
        hoanTonKhoVaVoucher(hoaDon);
        hoaDon.setTrangThai("Đã huỷ");
        hoaDonRepo.save(hoaDon);
        thongBaoRealtimeService.trangThaiDonThayDoi(hoaDon, "Chờ thanh toán",
                "Hệ thống (hết hàng khi thanh toán)");
        trangThaiModuleService.phatNgay();
    }

    @Transactional
    public void khachHuyDon(HoaDon hoaDon) {
        String ttKhach = hoaDon != null ? hoaDon.getTrangThai() : null;
        boolean khachDuocHuy = "Chờ xác nhận".equals(ttKhach) || "Chờ thanh toán".equals(ttKhach);
        if (hoaDon == null || !khachDuocHuy) {
            throw new DatHangException("Đơn hàng này không thể huỷ ở trạng thái hiện tại. Vui lòng liên hệ FS Shoes để được hỗ trợ.");
        }
        String trangThaiCu = hoaDon.getTrangThai();

        hoanTonKhoVaVoucher(hoaDon);

        hoaDon.setTrangThai("Đã huỷ");
        hoaDonRepo.save(hoaDon);

        thongBaoRealtimeService.trangThaiDonThayDoi(hoaDon, trangThaiCu, "Khách hàng");
        trangThaiModuleService.phatNgay();
    }

    @Transactional
    public void huyDonAdmin(HoaDon hoaDon) {
        if (hoaDon == null) {
            throw new DatHangException("Không tìm thấy đơn hàng.");
        }
        String tt = hoaDon.getTrangThai();
        boolean coTheHuy = "Chờ thanh toán".equals(tt) || "Chờ xác nhận".equals(tt)
                || "Đã xác nhận".equals(tt) || "Đang giao".equals(tt);
        if (!coTheHuy) {
            throw new DatHangException("Đơn ở trạng thái \"" + tt + "\" không thể huỷ.");
        }

        hoanTonKhoVaVoucher(hoaDon);

        hoaDon.setTrangThai("Đã huỷ");
        hoaDonRepo.save(hoaDon);

        thongBaoRealtimeService.trangThaiDonThayDoi(hoaDon, tt, "Quản lý bán hàng");
        trangThaiModuleService.phatNgay();
    }

    private void hoanTonKhoVaVoucher(HoaDon hoaDon) {
        String ttTruocHuy = hoaDon.getTrangThai();
        boolean daTruTon = !"Chờ xác nhận".equals(ttTruocHuy) && !"Chờ thanh toán".equals(ttTruocHuy);
        List<HoaDonChiTiet> dsChiTiet = hoaDonChiTietService.findByHoaDOn(hoaDon);
        for (HoaDonChiTiet ct : dsChiTiet) {
            SanPhamChiTiet ctSpct = ct.getSanPhamChiTiet();
            if (ctSpct == null || ctSpct.getMaSanPhamChiTiet() == null) continue;
            int soLuong = ct.getSoLuong() != null ? ct.getSoLuong() : 0;
            SanPhamChiTiet spct = sanPhamChiTietRepository
                    .khoaBienTheDeDatHang(ctSpct.getMaSanPhamChiTiet()).orElse(null);
            if (spct == null) continue;
            if (daTruTon) {
                int tonHienTai = spct.getSoLuongTon() != null ? spct.getSoLuongTon() : 0;
                spct.setSoLuongTon(tonHienTai + soLuong);
            } else {
                int dangGiu = spct.getSoLuongDangGiu() != null ? spct.getSoLuongDangGiu() : 0;
                spct.setSoLuongDangGiu(Math.max(0, dangGiu - soLuong));
            }
            sanPhamChiTietService.capNhatTrangThaii(spct);
            sanPhamChiTietService.them(spct);
        }
        if (hoaDon.getMaGiamGia() != null) {
            String maKH = hoaDon.getMaKhachHang() != null ? hoaDon.getMaKhachHang().getMaKH() : null;
            giamGiaService.hoanLaiVoucher(hoaDon.getMaGiamGia().getMaGiamGia(), maKH);
        }
    }
}