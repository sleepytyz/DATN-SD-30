package com.example.th06876_java202.Storefront;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class BienTheVM {
    private String maSanPhamChiTiet;
    private String maMauSac;
    private String tenMauSac;
    private String maKichThuoc;
    private String tenKichThuoc;
    private BigDecimal giaGoc;
    private BigDecimal giaSauGiam;
    private Integer phanTramGiam;
    private Integer soLuongTon;
    private String anh;
    private List<String> danhSachAnh = new ArrayList<>();
}
