# Sumori bo‘yicha texnik tahlil

## Mahsulotning kuchli tomoni

Sumori’da reja va haqiqiy xarajat o‘zaro bog‘langan. Masalan, xaridlar ro‘yxatidagi sutga belgi qo‘yish faqat vazifani bajaradi. Hamyon tugmasi orqali summani tasdiqlagandan keyin xarajat hisobga tushadi. Ro‘yxat o‘chirilganda xarajat tarixi saqlanadi. Shu farqni keyingi versiyalarda ham saqlash foydali.

Hisob-kitoblar `BigDecimal` bilan bajariladi. `Ledger` qoidalarini Android ekranlarisiz sinash mumkin. Ma’lumotlar telefonda turadi. Parolli zaxira nusxasi va eski Qalam ma’lumotlarini ko‘chirish yo‘li mavjud.

## Ilovadagi ko‘rinish

Android 14 uchun Robolectric sinovida namuna ma’lumotlari bilan olingan ekranlar.

| Qaydlar | Ochiq qayd | Xaridlar |
| --- | --- | --- |
| ![Qaydlar](screens/notes-staggered.png) | ![Ochiq qayd](screens/note-dark-ru.png) | ![Xaridlar](screens/checklist-uz.png) |

| Kelganlar | Rejalashtirilgan | Ruxsat va keyingi vaqt |
| --- | --- | --- |
| ![Kelganlar](screens/alerts-uz.png) | ![Reja](screens/scheduled-uz.png) | ![Bildirishnoma sozlamalari](screens/timing-enabled-uz.png) |

| Tungi ranglar | Xabar tanlash | Toifa belgisi |
| --- | --- | --- |
| ![Ranglar](screens/notes-night.png) | ![Xabarlar](screens/alerts-selection.png) | ![Toifalar](screens/categories-uz.png) |

Ilova nomi, versiyasi va Android talablari [config/app.properties](../config/app.properties) faylida saqlanadi. Ilovaning identifikatori va zaxira nusxasi formati o‘zgarmaydi. Telefon bosh ekranidagi belgining foni har ikkala rejimda ham och rangda. Tizimning mavzuli ikonkalari yoki maxsus ikonka to‘plami bu rangni o‘zgartirishi mumkin.

Xabarni bosib turing va kerakli xabarlarni tanlang. Savat tanlangan xabarlarni tasdiqdan so‘ng o‘chiradi. Ikkita belgi barcha kelgan xabarlarni o‘qilgan deb belgilaydi. Keyingi eslatma va asl qayd saqlanadi.

| Telegram tugmasi | Litsenziyalar |
| --- | --- |
| ![Telegram](screens/telegram-uz.png) | ![Litsenziyalar](screens/licenses-uz.png) |

Kanal manzilini almashtirish uchun [config/app.properties](../config/app.properties) faylidagi `telegramUrl` qiymatini o‘zgartiring. Yangi manzil ilovaning keyingi yig‘ilishida ishlatiladi. Tugma Android orqali havolani ochadi. Foydalanuvchining qaysi ilovani tanlaganiga qarab kanal Telegram yoki brauzerda ochiladi.

## Tuzatilgan holatlar

| Holat | Natija | Tekshiruv |
| --- | --- | --- |
| Uzun ro‘yxatni ochish va tahrirlash | 320 dp kenglikda 130% shrift bilan 1 000-vazifani belgilash va tahrirlash tekshiriladi. | AppTest |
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

### Nimalar o‘zgardi

- **Qaydlar**. Matn, muddat va vazifalar bitta fonda turadi. Bajarilgan qator ustidan chiziq tortiladi. Yangi qayd muqovasiz ochiladi. Avval tanlangan muqovalar o‘z joyida qoladi. Uzun ro‘yxat ochilganda Compose ko‘rinayotgan qatorlar va ularga yaqin qismini tayyorlaydi.
- **Saqlash**. Room bazasida yettita jadval bor. Eski ma’lumotlar birinchi ochilishda ko‘chadi. Dastur yozilgan ma’lumotni qayta o‘qib, asl nusxa bilan solishtiradi. Xato chiqsa, tranzaksiya bekor qilinadi. Dastlabki fayllar qurilmada qoladi. Keyingi saqlashlarda faqat o‘zgargan yozuvlar va tartib raqamlari bazaga yoziladi.
- **Tezlik**. Qidiruv va tarixni saralash fon oqimida ishlaydi. Hisoblar va qaydlarga bog‘langan xarajatlar guruhlanadi. Ilova yopiq paytida eslatmani tekshirish uchun barcha xarajatlarni yuklash talab etilmaydi.
- **Tuzilish**. Ma’lumotlar bazasi `storage/` ichida. `Book.kt` ekranlar holatini, `LedgerAnalytics.kt` hisob-kitoblarni, `History.kt` qidiruvni, `NoteEditor.kt` tahrirlashni, `NoteReader.kt` ochilgan qaydni boshqaradi. Qalam’ning avvalgi ekranlari olib tashlandi. `Legacy.kt` eski ma’lumotlarni o‘qishda ishlatiladi.

### Qolgan xavflar

Interfeys ochilganda barcha yozuvlar xotiraga yuklanadi. Katta ro‘yxat o‘zgarsa, uni saqlashdan oldin avvalgi ro‘yxat bilan solishtirish kerak. `PerformanceTest` 50 ming element boshiga bitta yozuv qo‘shilganda avvalgi tartib raqamlari o‘zgarmasligini tekshiradi. Qurilmadagi tezlik va xotira sarfini baholash uchun haqiqiy telefonda sovuq ishga tushish, qidiruv va saqlash vaqtini alohida o‘lchash zarur. Katta hajmda sekinlashish kuzatilsa, tarixni bazadan sahifalab yuklash keyingi qadam bo‘ladi.

Haqiqiy telefonda yangi o‘rnatish va avvalgi versiya ustiga yangilashni alohida sinash kerak. Ekran o‘chiq holat, quvvatni tejash, qayta yoqish, vaqt mintaqasini almashtirish, aniq signalga ruxsatni berish va qaytarib olish, ovozsiz kanal hamda qulflangan qaydni tekshirish tartibi [QA ro‘yxatida](QA.md).

Android oldindan mavjud kanalning ovozi va muhimligini foydalanuvchi boshqaruviga beradi. Sozlamalardagi kanal havolasi shu sababli kerak. Aniq signalga ruxsat bo‘lmasa, Android fon signalini kechiktirishi mumkin. Qurilma sinovlari o‘rnini avtomatik testlar to‘liq bosa olmaydi.

## Rasmiy manbalar

- [Android’da eslatmalarni rejalash](https://developer.android.com/develop/background-work/services/alarms/schedule)
- [Bildirishnoma kanallari](https://developer.android.com/develop/ui/compose/notifications/channels)
- [Ilova ochilish ekrani](https://developer.android.com/develop/ui/views/launch/splash-screen)
- [ZXing versiyalari](https://github.com/zxing/zxing/releases) va [Tesseract4Android versiyalari](https://github.com/adaptech-cz/Tesseract4Android/releases)
- [Room bazasini ko‘chirish](https://developer.android.com/training/data-storage/room/migrating-db)
