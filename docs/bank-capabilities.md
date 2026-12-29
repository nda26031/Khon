# Khả năng bàn giao sang từng ngân hàng và ví (F09)

Cập nhật 28/12/2026. Máy thử: Samsung Galaxy A23 (SM-A235F), Android 14. Tài liệu này ghi **những gì đã được kiểm chứng**,
không ghi những gì mong muốn. Danh mục trong `PaymentAppCatalog` không phải danh sách tích hợp đã được kiểm chứng.

## Ba mức hỗ trợ (theo URD)

| Mức | Ý nghĩa | Khôn làm gì |
|---|---|---|
| A | App trả được điền sẵn | Mở liên kết `dl.vietqr.io/pay` để app mở với thông tin điền sẵn. **Đã thêm cho 5 app, chưa thử trên máy thật.** |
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
- **Điền sẵn đã thử**: chưa thử với app nào. Chủ dự án sẽ tự thử từng app và gửi lại kết quả để điền cột này.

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
| PGB | PGBank | chưa tìm được | — | Không | — | — | C |
| VAB | VietABank | chưa tìm được | — | Không | — | — | C |
| TIMO | Timo | chưa tìm được | — | Không | — | — | C |
| CAKE | CAKE by VPBank | chưa tìm được | — | Không | — | — | C |

Gói đã thử mà Google Play trả 404: Sacombank `com.sacombank.mbanking`, `com.sacombank.mobilebanking`, `com.vnpay.sacombank`;
SHB `vn.shb.mbanking`, `com.shb.shbmobile`, `vn.shb.mb`, `vn.com.shb.mbanking`; LPBank `vn.com.lpb.lienviet24h`, `vn.lpb.lienviet24h`, `com.lpb.lienviet24h`;
PGBank `com.pgbank.pgbankmobile`, `vn.pgbank.mobile`; VietABank `com.vab.vietabank`, `vn.vietabank.mobile`; Timo `com.timo.timo`, `io.timo.mobile`, `vn.timo.mobile`; CAKE `com.cake.vpbank`, `com.vnpay.cake`, `vn.cake.app` (thử ngày 29/12/2026).

"B" ở các dòng "Chưa thử" nghĩa là Khôn sẽ cố mở app; nếu máy không có hoặc app không mở được thì người dùng thấy đúng lý do và vẫn chép được thông tin.
Chỉ SeABank có bằng chứng mở thật trên máy thử.

## F09.5: điền sẵn (mức A) qua VietQR

Quyết định ngày 28/12/2026 của chủ dự án: dùng `dl.vietqr.io` cho năm app mà VietQR đánh dấu `autofill = 1`.
**Điều kiện nghiệm thu "ít nhất một app mức A" vẫn chưa đạt cho tới khi chủ dự án thử tay và ghi kết quả vào bảng bên dưới.**

Nguồn: tài liệu chính thức https://www.vietqr.io/deeplink.md và danh sách https://api.vietqr.io/v2/android-app-deeplinks (tra ngày 28/12/2026).
Điều này thay cho nhận định trước đó rằng không có tài liệu chính thức.

| App của Khôn | Mã app VietQR | Gói trong danh mục |
|---|---|---|
| MB Bank (`MB`) | `mb` | `com.mbmobile` |
| BIDV (`BIDV`) | `bidv` | `com.vnpay.bidv` |
| VietinBank (`CTG`) | `icb` | `com.vietinbank.ipay` |
| ACB (`ACB`) | `acb` | `mobile.acb.com.vn` |
| OCB (`OCB`) | `ocb` | `vn.com.ocb.awe` |

Cách hoạt động:

- Khôn mở bằng trình duyệt liên kết `https://dl.vietqr.io/pay?app={mã app}&am={số tiền}&tn={nội dung}&ba={số tài khoản}@{mã ngân hàng}&url=https://www.vietqr.io/deeplink`.
  `url` là bắt buộc: thiếu thì máy chủ chuyển hướng đi (đã kiểm bằng giá trị mẫu của tài liệu). Khôn chưa có địa chỉ web để quay lại nên dùng đúng giá trị mẫu đó.
  Khôn không gửi `bn` (tên người nhận) vì tham số này không bắt buộc.
- Trang `dl.vietqr.io` kiểm tra chống bot rồi mới mở app (với VietinBank là `intent://#Intent;scheme=vietinbankipay;package=com.vietinbank.ipay`).
  Vì vậy Khôn không gọi thẳng máy chủ đó mà chỉ mở trong trình duyệt của người dùng, và phải có mạng.
- **Đánh đổi về riêng tư:** số tài khoản, số tiền và nội dung nằm trong URL gửi tới máy chủ của Casso. Bảng "Sao chép để dán" nói rõ điều này trước khi mở.
- Khôn kiểm tra app có trên máy trước khi mở liên kết, nên app chưa cài không làm thông tin đi ra ngoài.
- Mã ngân hàng nhận (`ba=...@vcb`) lấy theo BIN từ danh sách công khai của VietQR; BIN lạ thì không có liên kết và app trở về mức B.
- Các mục chép tay vẫn còn trong bảng làm đường dự phòng nếu app không điền hoặc không mở được.
- Chỉ năm app trên mới có mã VietQR. Test `onlyTheFiveAppsVietQrMarksAsAutofillCanAutofill` đỏ nếu thêm app mà không kèm nguồn như vậy.

Bảng ghi kết quả thử tay (chủ dự án điền):

| App | Ngày thử | App mở được | Màn app dừng ở | Trường được điền | Ghi chú |
|---|---|---|---|---|---|
| MB Bank | | | | | |
| BIDV | | | | | |
| VietinBank | | | | | |
| ACB | | | | | |
| OCB | | | | | |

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

## Màn kiểm thử ngân hàng trên Debug

- Trong worktree này, chạy `.\gradlew.bat -PbankLab=true :app:assembleDebug`, sau đó cài `adb install -r app/build/outputs/apk/debug/app-debug.apk`. Bản độc lập dùng `com.khonsaving.banklab` và chỉ bật biểu tượng **Khôn • Test ngân hàng**. Cài lại với cùng mã và khóa ký để giữ kết quả.
- Debug thông thường có thêm biểu tượng kiểm thử cùng gói với Khôn. Release không chứa màn này. Không cài Debug thông thường đè lên bản F10 nếu muốn thử độc lập.
- **Kiểm tra lại** chỉ đọc danh mục F09 và các phiên bản tìm thấy trên máy. Không mở hàng loạt. Với gói chưa biết, nút Google Play tìm theo tên, cần tự đối chiếu nhà phát hành. Khi quay lại màn này, danh sách tự cập nhật.
- Chọn một app, **Mở trực tiếp**, quay lại và ghi nhận nếu đến đúng app. **Thử VietQR** chỉ xuất hiện khi thấy app đã cấu hình mã VietQR. Xác nhận trước khi gửi mẫu giả qua dl.vietqr.io. Không dùng dữ liệu thật, không xác nhận giao dịch. Mẫu giả có thể bị từ chối dù chuyển hướng đúng.
- Đánh giá mở trực tiếp và chuyển hướng riêng. Mở trình duyệt chưa đủ để đánh dấu chuyển hướng đạt. Chỉ khi chuyển hướng đạt mới đánh giá ngân hàng nhận, tài khoản, số tiền và nội dung. Nếu dừng ở đăng nhập, giữ **Chưa thử** cho trường chưa quan sát. Đổi kết quả chuyển hướng sang lỗi hoặc chưa thử sẽ xoá kết quả các trường phụ thuộc.
- Kết quả lưu riêng trên thiết bị theo ứng dụng, gói, phiên bản, mã VietQR và Android API. Không cập nhật mức hỗ trợ Production hay sổ chi tiêu. **Xuất CSV** lưu toàn bộ danh mục hiện tại qua bộ chọn tệp, gồm cả phiên bản và kết quả. `Unknown` là chưa xác định, `N/A` là không áp dụng. Tệp chứa thông tin app đã cài, nên kiểm tra trước khi chia sẻ.
