# VN Ultra Hub – App Android quản lý server Viet Nam Ultra (Synstack Owner Hub)

App mở Synstack Owner Hub (`synstack.gg/owner-hub/server/srv_viet_nam_ultra_zg29`) trong giao diện
tối ưu cho điện thoại. **Tất cả tính năng của trang web đều dùng được** vì app chạy chính trang Owner Hub,
còn phần điều hướng là menu Android riêng.

## Có gì trong app
- **Thanh dưới**: Tổng quan · Người chơi · RCON · Xoá xác (corpse wipe) · Tất cả
- **Menu trái (vuốt từ cạnh hoặc bấm ☰)**: đủ 40+ trang, chia nhóm Máy chủ / Server / Người chơi / Quản trị /
  Nền tảng / Tính năng / Khác, và Liên kết & tải xuống (HostKit Windows/Linux, mods paks, website, admin website, launcher)
- Kéo xuống để tải lại, nút 🔍 nhảy tới ô "Find a page or setting"
- Ẩn thanh icon ngang, banner tải xuống và footer của web cho gọn
- Tải file (HostKit, mods paks, hoá đơn PDF, file xuất CSV) vào thư mục **Download**
- Upload file (ảnh website, v.v.) qua trình chọn file của Android
- Đăng nhập 1 lần, lưu phiên. Link Discord/YouTube/website ngoài mở bằng trình duyệt
- Menu ⋮: mở bằng trình duyệt, sao chép link, cỡ chữ, đổi Server ID, đăng xuất
- Mở link `https://synstack.gg/owner-hub/...` từ Discord sẽ hỏi mở bằng app

## Build APK

### Cách 1 – GitHub Actions (không cần cài gì)
1. Đẩy cả thư mục này lên một repo GitHub (vd. repo `tunglam`, có thể để trong nhánh riêng).
2. Vào tab **Actions** → workflow **Build APK** tự chạy (hoặc bấm *Run workflow*).
3. Chạy xong (~5 phút) → mở lần chạy → tải **VNUltraHub-apk** → giải nén ra `app-release.apk`.

### Cách 2 – Android Studio
Mở thư mục `VNUltraHub` → đợi Gradle sync → **Build › Build App Bundle(s) / APK(s) › Build APK(s)**.

### Cài lên điện thoại
Copy file `.apk` vào điện thoại → mở → cho phép "Cài ứng dụng không rõ nguồn" → Cài đặt.

## Lưu ý
- Đăng nhập bằng Discord hoạt động trong app. Nếu Synstack có nút "Sign in with Google" thì Google chặn
  đăng nhập trong app — hãy dùng Discord.
- APK được ký bằng debug key (dùng cá nhân, không đưa lên Play Store).
