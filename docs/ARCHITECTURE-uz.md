# Sumori kodini qayerdan topaman?

Android Studio’da **Project** oynasidan `app/src/main/java/com/mukhammadsodikh/uz/qalam` papkasini oching. GitHub’da [asosiy paket](../app/src/main/java/com/mukhammadsodikh/uz/qalam/) orqali shu joyga o‘tasiz.

| Nima o‘zgaradi? | Qayerdan boshlash kerak? |
| --- | --- |
| Ilova nomi, versiya, Telegram manzili | [config/app.properties](../config/app.properties) |
| Ranglar, shriftlar, ikonalar | [core/design](../app/src/main/java/com/mukhammadsodikh/uz/qalam/core/design/) |
| Tarjimalar va pul formatlari | [assets/i18n](../app/src/main/assets/i18n/) va [core/i18n](../app/src/main/java/com/mukhammadsodikh/uz/qalam/core/i18n/) |
| Qaydlar ro‘yxati, kartasi, tahriri va ko‘rish oynasi | [feature/notes](../app/src/main/java/com/mukhammadsodikh/uz/qalam/feature/notes/) ichidagi `NotesScreen`, `NoteCard`, `NoteEditor`, `NoteReader` |
| Bosh sahifa va tarix | [home](../app/src/main/java/com/mukhammadsodikh/uz/qalam/feature/home/) va [history](../app/src/main/java/com/mukhammadsodikh/uz/qalam/feature/history/) |
| Hisoblar, byudjet, operatsiyalar, statistika | [finance](../app/src/main/java/com/mukhammadsodikh/uz/qalam/feature/finance/), [transactions](../app/src/main/java/com/mukhammadsodikh/uz/qalam/feature/transactions/), [statistics](../app/src/main/java/com/mukhammadsodikh/uz/qalam/feature/statistics/) |
| Tezkor kiritish va chekni tekshirish | [quickentry](../app/src/main/java/com/mukhammadsodikh/uz/qalam/feature/quickentry/) va [receipts](../app/src/main/java/com/mukhammadsodikh/uz/qalam/feature/receipts/) |
| Xabarlar ro‘yxati va eslatma sozlamalari | [NotificationCenter.kt](../app/src/main/java/com/mukhammadsodikh/uz/qalam/feature/notifications/NotificationCenter.kt) va [NotificationSettings.kt](../app/src/main/java/com/mukhammadsodikh/uz/qalam/feature/settings/NotificationSettings.kt) |
| Eslatma vaqti va Android bildirishnomalari | [domain/reminders](../app/src/main/java/com/mukhammadsodikh/uz/qalam/domain/reminders/) va [platform/notifications](../app/src/main/java/com/mukhammadsodikh/uz/qalam/platform/notifications/) |
| Sozlamalar, kategoriya, litsenziya va Telegram tugmasi | [feature/settings](../app/src/main/java/com/mukhammadsodikh/uz/qalam/feature/settings/) |
| Boshlang‘ich animatsiya va tanishtiruv | [splash](../app/src/main/java/com/mukhammadsodikh/uz/qalam/feature/splash/) va [welcome](../app/src/main/java/com/mukhammadsodikh/uz/qalam/feature/welcome/) |
| Zaxira nusxalari va eski Qalam ma’lumotlari | [feature/backup](../app/src/main/java/com/mukhammadsodikh/uz/qalam/feature/backup/), [data/backup](../app/src/main/java/com/mukhammadsodikh/uz/qalam/data/backup/), [data/migration](../app/src/main/java/com/mukhammadsodikh/uz/qalam/data/migration/) |
| Sahifalar orasidagi o‘tishlar va umumiy tugmalar | [presentation/navigation](../app/src/main/java/com/mukhammadsodikh/uz/qalam/presentation/navigation/) va [presentation/components](../app/src/main/java/com/mukhammadsodikh/uz/qalam/presentation/components/) |

## Ilova nomini qanday o‘zgartiraman?

1. [config/app.properties](../config/app.properties) ichidagi `name` qiymatini o‘zgartiring. Yangi reliz uchun `versionName` va `versionCode` shu yerda. Agar yig‘ish buyrug‘ida `-PsumoriCode` berilsa, Gradle o‘sha raqamni ishlatadi.
2. Android Studio’da **Sync Project with Gradle Files** ni bosing. [app/build.gradle.kts](../app/build.gradle.kts) nom, versiya va Telegram manzilini Android resurslariga yozadi. Ilovaning versiyasi ham aynan shu qiymatlardan olinadi.
3. Kotlin ekranlarida [AppConfig.kt](../app/src/main/java/com/mukhammadsodikh/uz/qalam/core/config/AppConfig.kt) obyektini import qiling. Masalan, sozlamalarda nom va versiyani shunday olasiz.

```kotlin
import com.mukhammadsodikh.uz.qalam.core.config.AppConfig

val label = "${AppConfig.name(context)} ${AppConfig.versionName(context)}"
```

`AppConfig` qiymatlarni bir joydan o‘qish uchun xizmat qiladi. Masalan, mualliflik yozuvi oddiy Kotlin konstantasi sifatida `AppConfig.COPYRIGHT` da turadi. Nom va versiyani esa Gradle beradi. Telegram tugmasi `AppConfig.telegramUrl(context)` dan foydalanadi. Sozlamalar faylidagi qiymatlar ilova ichida ko‘rinadi, shu sababli unga parol yoki maxfiy kalit yozmang.

## Qayd saqlanganda nima bo‘ladi?

- [NoteEditor](../app/src/main/java/com/mukhammadsodikh/uz/qalam/feature/notes/NoteEditor.kt) qaydni [AppViewModel](../app/src/main/java/com/mukhammadsodikh/uz/qalam/presentation/state/AppViewModel.kt) ga beradi. U `StateFlow<Ledger>` orqali yangi holatni e’lon qiladi. Compose yangilanishni [AppRoot](../app/src/main/java/com/mukhammadsodikh/uz/qalam/presentation/navigation/AppRoot.kt) ichida kuzatadi.
- `AppViewModel` saqlash uchun [LedgerRepository](../app/src/main/java/com/mukhammadsodikh/uz/qalam/domain/repository/LedgerRepository.kt) interfeysiga murojaat qiladi. [SumoriApp](../app/src/main/java/com/mukhammadsodikh/uz/qalam/SumoriApp.kt) va [MainActivity](../app/src/main/java/com/mukhammadsodikh/uz/qalam/MainActivity.kt) kerakli obyektlarni ulaydi.
- [LocalLedgerRepository](../app/src/main/java/com/mukhammadsodikh/uz/qalam/data/repository/LocalLedgerRepository.kt) yozuvlarni navbat bilan saqlaydi. Ketma-ket tahrirlarda kutayotgan holatlarning eng yangisini oladi. [Store](../app/src/main/java/com/mukhammadsodikh/uz/qalam/storage/Store.kt) Room bazasiga o‘zgargan yozuvlarni kiritadi. Saqlash xatosi yuz bersa, ekran qayta urinishni taklif qiladi.

## Takroriy to‘lovlar

[PlanEditor](../app/src/main/java/com/mukhammadsodikh/uz/qalam/feature/finance/PlanEditor.kt) ichida hisob, muddat va takrorlanish davri tanlanadi. [PaymentConfirmation](../app/src/main/java/com/mukhammadsodikh/uz/qalam/feature/finance/PaymentConfirmation.kt) summani, qoldiq qanday o‘zgarishini va keyingi sanani ko‘rsatadi. Hisob tanlanmasa, ilova balans o‘zgarmasligi haqida ogohlantiradi.

[BillPayment](../app/src/main/java/com/mukhammadsodikh/uz/qalam/domain/model/BillPayment.kt) muddati kelgan davrni aniqlaydi. Xarajat faqat foydalanuvchi tasdiqlaganda yoziladi. Bir necha davr o‘tib ketgan bo‘lsa, to‘lovlar eng eski ochiq muddatdan boshlab bittadan tasdiqlanadi. Sumori bankka pul o‘tkazmaydi. Eslatma vaqti kelganda xarajatlar ham, balans ham o‘zgarmaydi.

## O‘chirishni qaytarish

[Undo.kt](../app/src/main/java/com/mukhammadsodikh/uz/qalam/presentation/Undo.kt) so‘nggi o‘chirishni ekrandagi xabar yo‘qolguncha qaytaradi. Shu orada kitobga yangi o‘zgarish yozilsa, avvalgi nusxani qaytarish bekor bo‘ladi. Qoralamadagi qatorni shu tahrirlash oynasida tiklash mumkin. Xabarlar alohida saqlanadi. Ularni qaytarish boshqa xabarlarning o‘qilgan holatini o‘zgartirmaydi.

## Yangi funksiya qo‘shish

Masalan, tarixda yangi filtr kerak bo‘lsa, tugmani [HistoryScreen](../app/src/main/java/com/mukhammadsodikh/uz/qalam/feature/history/HistoryScreen.kt) ga, mos yozuvlarni tanlash qoidasini [HistoryFilter](../app/src/main/java/com/mukhammadsodikh/uz/qalam/domain/history/HistoryFilter.kt) ga qo‘shing. Hisoblash qoidasini Android qurilmasisiz tekshirish mumkin.

Bitta `app` modulida paketlar vazifaga qarab ajratilgan. `domain` Android, Compose va Room klasslariga bog‘lanmaydi. Fayl tanlash, kamera va boshqa Android xizmatlarini ishlatadigan ekranlar tegishli yordamchi funksiyalarni chaqiradi. [ArchitectureTest](../app/src/test/java/com/mukhammadsodikh/uz/qalam/architecture/ArchitectureTest.kt) paket yo‘llari va importlarni tekshiradi.

Asosiy paketda Android manifestiga bog‘langan to‘rtta klass qolgan. Ularning to‘liq nomlari saqlangani eski vidjet va rejalashtirilgan eslatmalar uchun muhim. Room sxemalari [app/schemas](../app/schemas/) ichida saqlanadi.

Tekshirish uchun loyiha ildizida quyidagi buyruqni ishga tushiring.

```sh
./gradlew :app:testDebugUnitTest :app:compileDebugAndroidTestKotlin
```

Birinchi vazifa mahalliy testlarni bajaradi. Ikkinchisi qurilmada ishlaydigan testlar kodini kompilyatsiya qiladi.

## Manbalar

- [Android Developers tavsiyalari](https://developer.android.com/topic/architecture/recommendations) — UI, ViewModel va ma’lumotlar qatlami.
- [Now in Android](https://github.com/android/nowinandroid/blob/main/docs/ModularizationLearningJourney.md) — funksiyalar va umumiy kodni guruhlash.
- [The Clean Architecture](https://blog.cleancoder.com/uncle-bob/2012/08/13/the-clean-architecture.html) — biznes qoidalarini tashqi texnologiyalardan ajratish.
