#!/usr/bin/env bash
# Tạo khóa ký bản phát hành, MỘT LẦN DUY NHẤT. Khóa và mật khẩu nằm ngoài dự án.
# Mất thư mục này thì không cài đè được bản mới lên app đang dùng.
set -euo pipefail
DIR="$HOME/FunnyLanguage-keys"
KEYTOOL="${KEYTOOL:-/c/Program Files/Android/Android Studio/jbr/bin/keytool.exe}"
if [ -e "$DIR/funnylanguage.jks" ]; then
  echo "Khóa đã tồn tại, không ghi đè: $DIR" >&2
  exit 1
fi
mkdir -p "$DIR"
node -e 'process.stdout.write(require("crypto").randomBytes(24).toString("base64url"))' > "$DIR/.pass"
WIN_DIR="$(cygpath -m "$DIR")"
"$KEYTOOL" -genkeypair -noprompt -keystore "$WIN_DIR/funnylanguage.jks" -storetype PKCS12 \
  -alias funnylanguage -keyalg RSA -keysize 4096 -validity 36500 -dname "CN=FunnyLanguage" \
  -storepass:file "$WIN_DIR/.pass"
{
  echo "storeFile=$WIN_DIR/funnylanguage.jks"
  echo "storePassword=$(cat "$DIR/.pass")"
  echo "keyAlias=funnylanguage"
  echo "keyPassword=$(cat "$DIR/.pass")"
} > "$DIR/signing.properties"
rm "$DIR/.pass"
cat > "$DIR/DOC-TOI.txt" <<'EOF'
Khóa ký app FunnyLanguage.

- funnylanguage.jks    : khóa ("con dấu")
- signing.properties   : mật khẩu của khóa

Hãy chép CẢ thư mục này sang USB hoặc nơi an toàn. Không gửi cho người khác.
Mất khóa: không cài đè được bản mới; phải xuất sao lưu trong app, xóa app, cài lại rồi nhập sao lưu.
Dựng trên máy khác: đặt thư mục này vào thư mục người dùng, giữ nguyên tên, sửa đường dẫn storeFile.
EOF
echo "Đã tạo khóa trong $DIR"
