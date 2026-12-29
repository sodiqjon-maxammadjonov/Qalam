# Sumori bo‘yicha texnik tahlil

## Mahsulotning kuchli tomoni

Sumori’da reja va haqiqiy xarajat o‘zaro bog‘langan. Masalan, xaridlar ro‘yxatidagi sutga belgi qo‘yish faqat vazifani bajaradi. Hamyon tugmasi orqali summani tasdiqlagandan keyin xarajat hisobga tushadi. Ro‘yxat o‘chirilganda xarajat tarixi saqlanadi. Shu farqni keyingi versiyalarda ham saqlash foydali.

Hisob-kitoblar `BigDecimal` bilan bajariladi. `Ledger` qoidalarini Android ekranlarisiz sinash mumkin. Ma’lumotlar telefonda turadi. Parolli zaxira nusxasi va eski Qalam ma’lumotlarini ko‘chirish yo‘li mavjud.

## Ilovadagi ko‘rinish

Android 14 uchun Robolectric sinovida namuna ma’lumotlari bilan olingan ekranlar.

| Qaydlar | Ro‘yxat | Tungi ko‘rinish |
| --- | --- | --- |
| ![Qaydlar](screens/notes-staggered.png) | ![Xaridlar](screens/checklist-uz.png) | ![Tungi ro‘yxat](screens/checklist-dark.png) |

| Kelganlar | Rejalashtirilgan | Ruxsat va keyingi vaqt |
| --- | --- | --- |
| ![Kelganlar](screens/alerts-uz.png) | ![Reja](screens/scheduled-uz.png) | ![Bildirishnoma sozlamalari](screens/timing-enabled-uz.png) |

## Tuzatilgan holatlar

| Holat | Natija | Tekshiruv |
| --- | --- | --- |
| Uzun qayd yonidagi qisqa kartochka osti bo‘sh qolardi | Ustunlar alohida to‘ladi. Keyingi kartochka balandligi eng kam ustunga joylanadi. | AppTest |
| Qo‘ng‘iroqda kelgan va kelajakdagi voqealar aralashib ketardi | «Kelganlar» eng yangisini tepada ko‘rsatadi. «Rejalashtirilgan» eng yaqin muddatdan boshlanadi. O‘qilganlik qurilmada saqlanadi. | AppTest, ReminderTest |
| Eslatma tanlangan daqiqadan bir necha soniya o‘tib ishlashi mumkin edi | Tavsiya etilgan vaqt daqiqa boshiga tekislanadi. Tinch soatdagi muddatlar uning oxiriga ko‘chadi. Ilova ochiq bo‘lganda muddat qo‘shimcha tekshiriladi. | AlarmDeliveryTest, ReminderTest |
| Chekdagi kirillcha chegirma va valyuta belgisi ayrim muhitlarda tanilmasdi | «СКИДКА», «руб.» va «сум» so‘zlari mahsulot nomidan ajratiladi. | UpgradeTest |
| Bir to‘lovni qayta saqlash davrni ikkinchi marta surardi | Bir yozuv identifikatori uchun muddat bir marta o‘zgaradi. | LedgerTest |
| Kurs topilmaganida xarajatning bir qismi hisobga kirmasligi ko‘rinmasdi | Kartochka va batafsil hisob bir xil qoidani qo‘llaydi va kurs yetishmasligini ko‘rsatadi. | ReminderTest |
| Statistikada bo‘lim almashtirilganda mos kelmaydigan guruh qolardi | Pul oqimi uchun mos guruh tanlanadi. | ReminderTest |
| O‘zbekcha matn turli apostroflar bilan topilmasdi | Qidiruv klaviaturadagi apostrof turini hisobga oladi. Asl matn o‘zgarmaydi. | UpgradeTest |
| Tizim tili keyinroq o‘zgarganda dastlabki tanlov qolib ketardi | Yangi o‘rnatishda tizim tiliga ergashadi. Til qo‘llanmasa inglizcha ochiladi. Oldingi qo‘lda tanlangan til saqlanadi. | UpgradeTest, ReminderTest |

Tarixda 150 tagacha eslatma saqlanadi. Sarlavha va matn tarix fayliga ko‘chirilmaydi. Ular joriy yozuvdan olinadi. Yozuvni qulflash uning sarlavhasini tarixda ham yashiradi. Eslatma manbasi o‘chirilsa, unga tegishli tarix ham tozalanadi. Android bildirishnomalari bloklangan bo‘lsa ham, ilovaning o‘zida eslatmalar yoqilganida «Kelganlar» ishlaydi.

## Katta hajmga tayyorgarlik

1. **Saqlash.** Hozir `Store.save` har bir saqlashda butun jurnalni JSON ko‘rinishida qayta yozadi. Yozuvlar ko‘payganda alohida elementni belgilash ham qimmatlashadi. Avval 1 000, 10 000 va 50 000 tranzaksiyali nusxalarda ochilish, qidiruv, saqlash va xotira sarfini o‘lchash kerak. Keyin Room bazasiga ko‘chirishni alohida versiyada sinash mumkin. Yozuvlar soni, valyuta bo‘yicha qoldiqlar va ilova qilingan fayllar tekshirilguncha asl fayl saqlansin.
2. **Hisobotlar.** Bir nechta kartochka bir xil xarajatlar ro‘yxatini alohida ko‘rib chiqadi. Katta bazada operatsiyalarni qayd identifikatori bo‘yicha guruhlash va faqat kerakli davrni so‘rash foydali.
3. **Kod tuzilishi.** Eski `QalamApp.kt` va `ui/screens` kodlari ham yig‘iladi. Eski versiyadan haqiqiy ma’lumot bilan o‘tish alohida tekshirilgach, foydalanilmaydigan ekranlarni ajratish mumkin. `Legacy.kt` importini saqlash zarur.
4. **Chiqarish.** Haqiqiy telefonda yangi o‘rnatish va avvalgi versiya ustiga yangilashni alohida sinash kerak. Tekshiruvda ekran o‘chiq holat, quvvatni tejash, qayta yoqish, vaqt mintaqasini almashtirish, aniq signalga ruxsatni berish va qaytarib olish, ovozsiz kanal hamda qulflangan qayd bo‘lsin. Qo‘shimcha holatlar [QA ro‘yxatida](QA.md).

Android oldindan mavjud kanalning ovozi va muhimligini foydalanuvchi boshqaruviga beradi. Sozlamalardagi kanal havolasi shu sababli kerak. Aniq signalga ruxsat bo‘lmasa, Android fon signalini kechiktirishi mumkin. Qurilma sinovlari o‘rnini avtomatik testlar to‘liq bosa olmaydi.

## Rasmiy manbalar

- [Android’da eslatmalarni rejalash](https://developer.android.com/develop/background-work/services/alarms/schedule)
- [Bildirishnoma kanallari](https://developer.android.com/develop/ui/compose/notifications/channels)
- [Ilova ochilish ekrani](https://developer.android.com/develop/ui/views/launch/splash-screen)
- [ZXing versiyalari](https://github.com/zxing/zxing/releases) va [Tesseract4Android versiyalari](https://github.com/adaptech-cz/Tesseract4Android/releases)
- [Room bazasini ko‘chirish](https://developer.android.com/training/data-storage/room/migrating-db)
