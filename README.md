# Ishxona Davomat — Telegram Botga Ulangan Android APK

Bu APK **to'g'ridan-to'g'ri Telegram bot ishlayotgan serveringizga** (`ishxona.db`) ulanadi — shuning uchun **Telegram botda nima ko'rinsa, APK da ham aynan o'sha narsa ko'rinadi** (va aksincha)!

- Telegram botda `Start` / `Tugatdi` bosilsa → APK da ham darhol yangilanadi.
- APK da `Start` / `Tugatdi` bosilsa → Telegram botda ham darhol ko'rinadi.
- 3 ta admin bitta bazani ko'radi, **PIN kod (`1333`)** bilan himoyalangan.
- Pastki chap burchakdagi **⚙** tugmasi orqali server manzilini istalgan payt almashtirish mumkin:
  - Bitta Wi-Fi da: `http://10.30.151.130:1333` *(kompyuter IP si)*
  - 24/7 VPS serverga ko'chganda: `http://SERVER_IP:1333` *(yoki `https://domen.uz`)*
- **CSV yuklash** tugmasi telefonning o'zida Telegram / Excel / WhatsApp ga ulashish oynasini ochadi.

## Kompyuteringizga hech narsa o'rnatmasdan `.apk` olish (3 daqiqa)
1. [github.com](https://github.com) da bepul akkaunt oching → **New repository** (`ishxona-apk`, **Public**) → **Create**.
2. Shu papka ichidagi hamma fayllarni yuklang → **Commit changes**.
   *(Agar brauzer `.github` papkasini yuklamasa, repoda **Add file → Create new file** bosib `.github/workflows/build-apk.yml` ni qo'lda yarating.)*
3. **Actions** → **Build Android APK** → yashil ✅ chiqqach **Artifacts → `Ishxona-Davomat-APK`** ni yuklab oling.
4. ZIP ichidagi **`Ishxona-Davomat.apk`** ni telefoningizga o'rnating!

## Eslatma
- APK va Telegram bot bir xil server manziliga ulangan bo'lishi kerak.
- Standart PIN kod: **`1333`**.
