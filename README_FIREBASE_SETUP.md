# Hướng dẫn cấu hình Firebase AI Logic cho AnchorStudy

> **Cảnh báo bảo mật (Repo Public):**  
> File `app/google-services.json` chứa thông tin project Firebase, **KHÔNG được commit lên repo public**. File này đã được thêm vào `.gitignore` (`/app/google-services.json`). Mỗi người tự tạo Firebase project riêng hoặc xin file từ chủ dự án qua kênh riêng tư (không qua git).

> **Lưu ý về trạng thái trong Google AI Studio:**  
> Trong môi trường AI Studio hiện tại, file `app/google-services.json` (cho `package_name`: `com.aistudio.anchormath.vsatkx`) và `app/src/main/res/values/firebase_applet_config.xml` (`recaptcha_site_key`) được cấp sẵn ngoài git.  
> Bạn có thể tham khảo cấu trúc mẫu (không chứa key thật) tại `app/google-services.json.example`. Hướng dẫn dưới đây dành cho trường hợp bạn **xuất mã nguồn (export/clone) sang Android Studio cá nhân** hoặc muốn **tự nối sang Firebase project riêng của bạn**.

Trong `app/build.gradle.kts`, chiến lược kiểm tra đã được chuyển sang:

```kotlin
googleServices { missingGoogleServicesStrategy = MissingGoogleServicesStrategy.ERROR }
```

Nếu thiếu file `app/google-services.json`, quá trình build sẽ báo lỗi sớm ngay khi biên dịch thay vì âm thầm lỗi khi mở OCR trên thiết bị thật.

---

## Các bước tự cấu hình Firebase Project riêng

### Bước 1: Tạo Firebase Project
1. Truy cập [https://console.firebase.google.com](https://console.firebase.google.com).
2. Nhấn **Add project** (hoặc **Create a project**) và đặt tên (ví dụ: `anchorstudy-vsat`).
3. Hoàn tất tạo project (Google Analytics là tùy chọn).

### Bước 2: Thêm ứng dụng Android
1. Trong trang tổng quan project, nhấn biểu tượng **Android** để thêm app.
2. Nhập **Android package name** CHÍNH XÁC theo `applicationId` trong `app/build.gradle.kts`:
   ```
   com.aistudio.anchormath.vsatkx
   ```
3. (Tùy chọn nhưng khuyến nghị) Nhập **Debug signing certificate SHA-1** lấy từ máy dev:
   ```bash
   keytool -list -v -keystore ~/.android/debug.keystore -alias androiddebugkey -storepass android -keypass android
   ```
4. Nhấn **Register app**.

### Bước 3: Tải và đặt file `google-services.json`
1. Nhấn **Download google-services.json**.
2. Sao chép file vào đúng đường dẫn:
   ```
   app/google-services.json
   ```
   *(Lưu ý: không đặt ở thư mục gốc, không đổi tên file, không commit file này lên git. Xem cấu trúc mẫu tại `app/google-services.json.example`.)*

### Bước 4: Bật Firebase AI Logic (Gemini API)
1. Ở menu bên trái Firebase Console, vào **Build > AI Logic**.
2. Nhấn **Get started** và bật **Gemini Developer API** (gói miễn phí Spark đủ cho các model `gemini-4-hydrogen` và `gemini-3.5-flash-lite` đang dùng trong app).

### Bước 5: Xác thực Firebase App Check (quan trọng trên thiết bị thật)
Mọi lời gọi `Firebase.ai.generativeModel(...)` đều yêu cầu App Check, nếu không sẽ gặp **HTTP 403**.

- **Khi chạy bản Debug trên thiết bị thật:**
  1. Cài và chạy app từ Android Studio.
  2. Mở **Logcat** và lọc theo từ khóa `DebugAppCheckProvider` (hoặc `AppCheckInit`).
  3. Sao chép chuỗi **Debug Token** (dạng UUID) xuất hiện trong Logcat.
  4. Trên Firebase Console, vào **Build > App Check > Apps**, chọn app Android `com.aistudio.anchormath.vsatkx` → nhấn menu **⋮ > Manage debug tokens** → **Add debug token** → dán token vừa sao chép.
- **Khi chạy bản Release:**
  1. Tạo khóa **reCAPTCHA Enterprise** cho nền tảng Android với package `com.aistudio.anchormath.vsatkx` trên Google Cloud Console.
  2. Cập nhật giá trị `recaptcha_site_key` trong `app/src/main/res/values/firebase_applet_config.xml`.

### Bước 6: Kiểm tra lại
1. Chạy **Sync Project with Gradle Files** trong Android Studio.
2. Build và mở tab **OCR** hoặc nạp một file **PDF scan** — nếu cấu hình sai hoặc thiếu, màn hình sẽ hiển thị rõ lỗi tiếng Việt (`Chưa cấu hình Firebase AI Logic...` hoặc `HTTP 403 App Check`) thay vì thông báo chung chung.
