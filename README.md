# NovaOS 11 Toolkit Edition — Custom ROM + Nova Tool cho Samsung Galaxy J7 Prime (`SM-G610F` / `on7xelte`)

Nhánh **`novaos-a11-toolkit`** sử dụng nền **Android 11 (LineageOS 18.1 đồng bộ mới nhất tới cuối 2026)** kết hợp **Exynos 7870 Kernel 3.18 (`NovaKernel-7870-Pro`)** và tích hợp sẵn ứng dụng hệ thống đặc quyền tự thiết kế **Nova Tool (`com.novaos.tool`)** biên dịch trực tiếp vào `/system/priv-app/NovaTool`.

---

## Tính năng của **Nova Tool** (tích hợp sẵn trong ROM)

Thiết kế theo phong cách **OLED Dark Slate + Neon Emerald** (tương phản cao ≥ 6:1, 100% vector icon 24dp, không blur nặng GPU Mali-T830), gắn sẵn tại **3 điểm truy cập**: biểu tượng ngoài Launcher, mục đầu trang chính **Android Settings**, và **3 Quick Settings Tiles** trên thanh thông báo.

1. **Dashboard Giám sát Phần cứng Trực tiếp (1s/lần)**:
   - Biểu đồ đường sóng thời gian thực (`LiveSparklineView` vẽ bằng `Canvas`) theo dõi xung nhịp 2 cụm CPU Exynos 7870 (Little 0–3 & Big 4–7) + nhiệt độ SoC.
   - Theo dõi **RAM 3 GB + tỷ lệ nén ZRAM 1.5 GB LZ4** kèm nút **Smart RAM Boost** dọn tiến trình nền an toàn.
   - Thông số **Pin** (`%`, nhiệt độ `°C`, điện áp `mV`, dòng `mA`, trạng thái `CHG/DIS/BYPASS`), **eMMC** (`noop` / `read_ahead_kb`) và bộ nhớ trống.
2. **4 Chế độ Hiệu năng CPU thật (ghi trực tiếp sysfs + tự khôi phục sau reboot)**:
   - **Tiết kiệm pin**: `754 MHz` hispeed, load `92%`, boost tắt.
   - **Cân bằng Nova**: `1144 MHz` hispeed, load `70%`, boost `40ms`, `128 KB` read-ahead.
   - **Hiệu năng cao**: `1352 MHz` hispeed, load `55%`, boost `80ms`, `256 KB` read-ahead.
   - **Gaming Turbo**: `1586 MHz` hispeed, load `45%`, `boost=1`, `100ms`, `512 KB` read-ahead.
3. **Floating Gaming HUD (kéo thả nổi trên mọi game/ứng dụng)**:
   - Hiển thị trực tiếp **FPS** (`Choreographer`), **CPU MHz**, **RAM trống** và **Nhiệt độ pin °C** dưới dạng thanh nổi gọn gàng.
4. **Smart Battery Guard & Hardware Bypass Charging (`batt_slate_mode`)**:
   - Đặt ngưỡng sạc tối đa (**75% / 80% / 85% / 90% / 95%**): dịch vụ nền tự động ngắt sạc khi chạm ngưỡng và sạc lại khi tụt 5%.
   - Công tắc **Tạm dừng sạc ngay (Bypass chơi game)** giúp cắm cáp chơi game không nóng pin.
5. **Tiện ích độc quyền Samsung Galaxy J7 Prime (`SM-G610F`)**:
   - **Khóa phím cảm ứng (Touchkey Lock)**: khóa 2 phím điện dung Back/Recents chống chạm nhầm khi chơi game ngang (tự mở lại an toàn khi reboot).
   - **Dual Flashlight**: điều khiển đèn Flash sau và đèn **Flash Selfie mặt trước** của J7 Prime.
   - **Tốc độ hiệu ứng (`0.0x / 0.5x / 0.75x / 1.0x`)**, chọn nhanh **eMMC `read_ahead_kb`**, **Caffeine** (giữ sáng màn hình 30 phút), và **Kiểm định sức khỏe NovaOS 10 hạng mục** (kèm sao chép báo cáo).
6. **3 Quick Settings Tiles**: `Nova Profile`, `Nova HUD`, và `Khóa phím cảm ứng`.

---

## Kích hoạt Build trên GitHub Actions

- **Cách nhanh (Git Tag trên nhánh `novaos-a11-toolkit`)**:
  ```powershell
  git tag build-novaos-toolkit-v2.0-1
  git push origin build-novaos-toolkit-v2.0-1
  ```
- Quy trình sẽ biên dịch trước **`m -j3 NovaTool`** để kiểm tra app hệ thống ngay từ những phút đầu, sau đó chạy **`m -j3 bacon`**, kiểm tra `system.img <= 3,072,000,000` bytes và xuất file `NovaOS-Toolkit-11.0-*-on7xelte-v2.0.zip` lên **Releases**.

---

## Flash & Kiểm tra sau khi boot

1. Đẩy file ROM sang máy ở TWRP:
   ```powershell
   .\scripts\flash_rom.ps1 -RomZip "C:\Users\<TenBan>\Downloads\NovaOS-Toolkit-11.0-xxxxxxxx-on7xelte-v2.0.zip"
   ```
2. Trong TWRP: Wipe (`Dalvik/ART Cache`, `System`, `Data`, `Cache`) → Install → Reboot System.
3. Sau khi boot vào Android 11, bật USB Debugging và chạy kiểm tra:
   ```powershell
   .\scripts\verify_device.ps1
   ```
