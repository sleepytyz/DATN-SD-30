package com.example.th06876_java202.Storefront;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class DanhGiaThongKeVM {
    private double diemTrungBinh;
    private long tongLuot;
    private long[] soLuot = new long[5];
    private int[] phanTram = new int[5];

    public long getSao1() { return soLuot[0]; }
    public long getSao2() { return soLuot[1]; }
    public long getSao3() { return soLuot[2]; }
    public long getSao4() { return soLuot[3]; }
    public long getSao5() { return soLuot[4]; }
    public int getPt1() { return phanTram[0]; }
    public int getPt2() { return phanTram[1]; }
    public int getPt3() { return phanTram[2]; }
    public int getPt4() { return phanTram[3]; }
    public int getPt5() { return phanTram[4]; }
}
