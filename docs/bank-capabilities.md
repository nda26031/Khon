# Khả năng bàn giao sang từng ngân hàng và ví (F09)

Cập nhật 28/12/2026. Máy thử: Samsung Galaxy A23 (SM-A235F), Android 14. Tài liệu này ghi **những gì đã được kiểm chứng**,
không ghi những gì mong muốn. Danh mục trong `PaymentAppCatalog` không phải danh sách tích hợp đã được kiểm chứng.

## Ba mức hỗ trợ (theo URD)

| Mức | Ý nghĩa | Khôn làm gì |
|---|---|---|
| A | App trả được điền sẵn | Mở app với thông tin điền sẵn. **Chưa app nào đạt.** |
| B | Mở app, người dùng tự dán | Sao chép từng mục (do người dùng bấm) rồi mở app qua intent mở app chuẩn |
| C | Chỉ sao chép, người dùng tự mở app | Sao chép từng mục; không mở app (chưa biết tên gói hoặc người dùng chọn "App khác") |

Mức B và C là hành vi của chính Khôn nên không phụ thuộc app có điền sẵn hay không. Mở được app hay không thì nhận ra lúc chạy:
app chưa cài hoặc hệ thống từ chối đều có đường ra (chép thông tin, chọn app khác, để sau) và không làm mất khoản chờ.
Mở app thành công chỉ nói rằng người dùng đã rời Khôn, **không** nói tiền đã chuyển.

## Cách có được từng cột

- **Gói ứng viên**: tên gói đã biết; chưa phải bằng chứng đúng app.
- **Có trên Google Play**: mở `https://play.google.com/store/apps/details?id=<gói>` ngày 28/12/2026, trang trả mã 200 và có tên app như cột "Tên trên Play".
  Mã 404 nghĩa là tên gói không tồn tại; khi đó để trống gói và app chỉ ở mức C.
- **Cài trên A23**: `adb shell pm list packages` đối chiếu đúng tên gói.
- **Mở bằng Khôn**: `AndroidPaymentAppLauncherTest.opensTheRealCatalogBankWhenTheDeviceHasIt` mở app thật bằng chính `AndroidPaymentAppLauncher`
  (test bị bỏ qua nếu máy không có app nào của danh mục).
- **Điền sẵn đã thử**: chưa thử với app nào.

## Bảng khả năng

| Mã | App | Gói ứng viên | Tên trên Play | Cài trên A23 | Mở bằng Khôn | Điền sẵn | Mức hiện tại |
|---|---|---|---|---|---|---|---|
| MB | MB Bank | `com.mbmobile` | MB Bank | Không | Chưa thử | Chưa thử | B |
| BIDV | BIDV | `com.vnpay.bidv` | BIDV SmartBanking | Không | Chưa thử | Chưa thử | B |
| VCB | Vietcombank | `com.VCB` | VCB Digibank | Không | Chưa thử | Chưa thử | B |
| CTG | VietinBank | `com.vietinbank.ipay` | VietinBank iPay | Không | Chưa thử | Chưa thử | B |
| MOMO | MoMo | `com.mservice.momotransfer` | MoMo | Không | Chưa thử | Chưa thử | B |
| ZALOPAY | ZaloPay | `vn.com.vng.zalopay` | Zalopay | Không | Chưa thử | Chưa thử | B |
| VIETTELPAY | Viettel Pay | `com.bplus.vtpay` | Viettel Money | Không | Chưa thử | Chưa thử | B |
| TCB | Techcombank | `vn.com.techcombank.bb.app` | Techcombank Mobile | Không | Chưa thử | Chưa thử | B |
| ACB | ACB | `mobile.acb.com.vn` | ACB ONE | Không | Chưa thử | Chưa thử | B |
| VIB | VIB | `com.vib.myvib2` | MyVIB | Không | Chưa thử | Chưa thử | B |
| VPB | VPBank | `com.vnpay.vpbankonline` | VPBank NEO | Không | Chưa thử | Chưa thử | B |
| TPB | TPBank | `com.tpb.mb.gprsandroid` | TPBank Mobile | Không | Chưa thử | Chưa thử | B |
| STB | Sacombank | chưa tìm được | — | Không | — | — | C |
| HDB | HDBank | `com.vnpay.hdbank` | HDBank | Không | Chưa thử | Chưa thử | B |
| MSB | MSB | `vn.com.msb.smartBanking` | MSB mBank (Cá nhân) | Không | Chưa thử | Chưa thử | B |
| OCB | OCB | `vn.com.ocb.awe` | OCB OMNI | Không | Chưa thử | Chưa thử | B |
| SHB | SHB | chưa tìm được | — | Không | — | — | C |
| SSB | SeABank | `vn.com.seabank.mb1` | SeAMobile | **Có** | **Đã mở được** (28/12/2026) | Chưa thử | B |
| LPB | LPBank | chưa tìm được | — | Không | — | — | C |
| AGR | Agribank | `com.vnpay.Agribank3g` | Agribank Plus | Không | Chưa thử | Chưa thử | B |

Gói đã thử mà Google Play trả 404: Sacombank `com.sacombank.mbanking`, `com.sacombank.mobilebanking`, `com.vnpay.sacombank`;
SHB `vn.shb.mbanking`, `com.shb.shbmobile`, `vn.shb.mb`, `vn.com.shb.mbanking`; LPBank `vn.com.lpb.lienviet24h`, `vn.lpb.lienviet24h`, `com.lpb.lienviet24h`.

"B" ở các dòng "Chưa thử" nghĩa là Khôn sẽ cố mở app; nếu máy không có hoặc app không mở được thì người dùng thấy đúng lý do và vẫn chép được thông tin.
Chỉ SeABank có bằng chứng mở thật trên máy thử.

## F09.5: thử điền sẵn (mức A)

Kết quả: **chưa có app nào đạt mức A; điều kiện nghiệm thu "ít nhất một app mức A" của F09 chưa đạt.**

- Android không có API chung để mở app ngân hàng kèm thông tin điền sẵn. Mỗi app tự quyết định có nhận deep link hay không và hầu hết không công bố.
- Hướng dùng liên kết `dl.vietqr.io`: tìm kiếm ngày 28/12/2026 không thấy tài liệu chính thức về tham số hay hành vi điền sẵn. Ngoài ra mở liên kết qua máy chủ bên thứ ba
  sẽ gửi số tài khoản và số tiền ra ngoài thiết bị. Khôn không làm điều này; nếu muốn thử thì phải có quyết định riêng của chủ dự án.
- Tìm kiếm cho thấy ZaloPay có tài liệu liệt kê deep link theo ngân hàng kèm cờ điền sẵn. Chưa đọc được trang đó đầy đủ nên chưa dùng làm bằng chứng; đây là ứng viên để nghiên cứu tiếp.
- `PaymentApp.autofillVerified` là cờ duy nhất đưa app lên mức A, mặc định `false`; test `noAppIsMarkedAsAutofillUntilItWasTestedOnARealDevice` sẽ đỏ khi có người bật cờ mà chưa cập nhật bằng chứng.

Để chứng minh mức A cho một app cần máy có app và tài khoản thật: thử deep link của app đó với số tài khoản, số tiền, nội dung rồi ghi lại trường nào được điền, trường nào còn phải nhập.

## F09.6: khi mở app thất bại

| Tình huống | Khôn làm gì | Khoản chờ |
|---|---|---|
| App chưa cài | Báo "chưa được cài trên máy này", giữ các dòng sao chép, cho "Chọn app khác" | Giữ nguyên |
| Hệ thống không mở được | Báo "Không mở được ...", cho chép rồi tự mở app, cho chọn app khác | Giữ nguyên |
| Không sao chép được | Báo "Không chép được", thử lại được | Giữ nguyên |
| Không đọc được danh sách app đã cài | Không báo "chưa cài" (coi là chưa biết) | Không liên quan |

Khoản chờ luôn được lưu **trước** khi sang bước bàn giao, nên lỗi ở bước này không làm mất khoản.

## F09.8: bàn giao cho F10

Khi mở app thành công, `PaymentHandoffTracker.begin` ghi `PaymentHandoff(pendingId, appId, openedAtMillis)`. Bản ghi không có số tài khoản, số tiền hay nội dung.
F10 đọc `PaymentHandoffTracker.current` khi người dùng quay lại, hỏi "Đã trả chưa?" rồi mới xác nhận, huỷ hoặc để sau; xong thì gọi `clear(pendingId)`.
Trạng thái nằm trong bộ nhớ; nếu tiến trình bị huỷ thì khoản vẫn ở Khoản chờ để xác nhận sau.
Số tài khoản chỉ nằm trong `QrPaymentSession` (bộ nhớ) và bị xoá khi người dùng xong bàn giao hoặc đóng màn.
