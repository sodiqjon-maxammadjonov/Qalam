package com.mukhammadsodikh.uz.qalam.util

/**
 * Multilingual keyword banks (Uzbek Latin/Cyrillic, Russian, English, brands, slang).
 * Words are matched after phonetic folding, so spelling variants and typos still hit.
 */
object Lexicon {
    val words: Map<Cat, String> = mapOf(
        Cat.FOOD to """
            ovqat ovqatlar taom taomlar non nonlar osh plov palov lagman manti somsa samsa shashlik kabob kebab kafe restoran fastfud fastfood
            tushlik nonushta kechki bozor bazar market supermarket oziq mevalar meva sabzavot gosht sut tuxum qatiq yogurt choy chay kofe kofi coffee
            latte kapuchino cappuccino espresso cola kola fanta pepsi ichimlik sharbat limonad suv pizza pitsa burger lavash doner shaurma shawarma
            hotdog kfc mcdonalds macdonalds evos maxway oqtepa lunch dinner breakfast snack snacks food grocery groceries bakery bread milk eat eating
            restaurant cafe starbucks sushi dessert shirinlik tort cake muzqaymoq icecream chips shokolad chocolate pechenye pishiriq xamir obed
            еда обед ужин завтрак продукты продукт хлеб молоко кафе ресторан кофе чай пицца шаурма самса плов лагман перекус доставка бургер
            мороженое торт сладости фрукты овощи мясо овқат тушлик
        """,
        Cat.TRANSPORT to """
            taksi taxi taksiga yandex uber bolt indrive mytaxi avtobus bus metro tramvay poyezd poezd train samolyot aviabilet aviachipta reys
            benzin yoqilgi yoqilg propan metan zapravka fuel petrol parking parkovka avtoyuvish moyka avtoservis mashina remont shina masla
            yol yolkira transport ticket flight car scooter samokat velosiped bike marshrutka marshrut
            такси метро бензин автобус проезд заправка парковка поезд самолет самолёт мойка шиномонтаж билет машина маршрутка
            йўл
        """,
        Cat.SHOPPING to """
            kiyim koylak shim kurtka krossovka poyabzal tufli sumka soat telefon smartfon noutbuk planshet elektronika texnika mebel jihoz sovga
            sovgalar gift clothes shoes shopping amazon aliexpress temu uzum wildberries ozon dokon magazin kosmetika parfyum atir jewelry
            одежда обувь покупка покупки подарок магазин техника ноутбук мебель косметика парфюм сумка часы
            кийим кўйлак
        """,
        Cat.BILLS to """
            kommunal kommunalka elektr elektrchilik svet tok ijara ijaraga kvartira arenda rent bill bills utilities electricity gaz
            internet wifi mobil beeline ucell uzmobile mobiuz humans paynet payme click uzcard humo obuna subscription spotify netflix youtube
            icloud chatgpt premium kredit credit loan qarz soliq tax sugurta insurance tarif puli tolov payment oplata
            коммуналка аренда квартира свет вода газ интернет связь подписка кредит налог страховка тариф оплата
            ижара коммунал
        """,
        Cat.HEALTH to """
            dori dorilar dorixona apteka shifokor doktor vrach klinika kasalxona shifoxona tish tishlar stomatolog analiz tahlil vitamin massaj
            sport zal fitnes fitness gym doctor pharmacy dentist medicine hospital soch sartarosh barber salon manikur kosmetolog
            аптека врач лекарство лекарства клиника больница зубной стоматолог анализы витамины спортзал фитнес массаж парикмахер
            дори шифокор
        """,
        Cat.FUN to """
            kino kinoteatr oyin oyinlar game games steam playstation pubg konsert teatr muzey park attraksion dam sayohat travel hotel mehmonxona
            bar klub karaoke cinema movie film tomosha oyinchoq bowling kontsert
            кино игра игры концерт театр музей отдых поездка путешествие отель клуб караоке боулинг
            ўйин
        """,
        Cat.EDU to """
            kurs kurslar kitob maktab universitet litsey repetitor dars oqish ingliz ielts toefl daftar ruchka kantselyariya book course school
            tuition udemy coursera lesson study college
            книга курс школа учеба учёба репетитор тетрадь урок университет колледж
            китоб мактаб дарс
        """
    )

    /** Currency words and symbols -> ISO code. */
    val currencies: Map<String, String> = mapOf(
        "$" to "USD", "usd" to "USD", "dollar" to "USD", "dollor" to "USD", "dolar" to "USD", "dollars" to "USD", "bak" to "USD", "baks" to "USD", "buck" to "USD", "bucks" to "USD",
        "доллар" to "USD", "долл" to "USD", "бакс" to "USD", "долларов" to "USD", "доллара" to "USD", "доллор" to "USD",
        "€" to "EUR", "eur" to "EUR", "euro" to "EUR", "evro" to "EUR", "yevro" to "EUR", "евро" to "EUR",
        "₽" to "RUB", "rub" to "RUB", "rubl" to "RUB", "ruble" to "RUB", "rubles" to "RUB", "руб" to "RUB", "р" to "RUB", "рубль" to "RUB", "рублей" to "RUB", "рубля" to "RUB",
        "uzs" to "UZS", "sum" to "UZS", "som" to "UZS", "so'm" to "UZS", "somi" to "UZS", "sums" to "UZS", "сум" to "UZS", "сўм" to "UZS", "сумов" to "UZS", "сома" to "UZS",
        "₸" to "KZT", "kzt" to "KZT", "тенге" to "KZT", "tenge" to "KZT",
        "£" to "GBP", "gbp" to "GBP", "pound" to "GBP", "pounds" to "GBP", "funt" to "GBP", "фунт" to "GBP",
        "¥" to "JPY", "jpy" to "JPY", "yen" to "JPY", "иена" to "JPY", "йена" to "JPY",
        "cny" to "CNY", "yuan" to "CNY", "юань" to "CNY", "rmb" to "CNY",
        "try" to "TRY", "lira" to "TRY", "лира" to "TRY",
        "aed" to "AED", "dirham" to "AED", "dirxam" to "AED", "дирхам" to "AED",
        "sar" to "SAR", "riyal" to "SAR", "риал" to "SAR",
        "gel" to "GEL", "lari" to "GEL", "лари" to "GEL",
        "uah" to "UAH", "hryvnia" to "UAH", "grivna" to "UAH", "гривна" to "UAH", "гривен" to "UAH",
        "pln" to "PLN", "zloty" to "PLN", "злотый" to "PLN",
        "chf" to "CHF", "franc" to "CHF", "frank" to "CHF", "франк" to "CHF",
        "inr" to "INR", "rupee" to "INR", "rupiya" to "INR", "рупия" to "INR",
        "krw" to "KRW", "won" to "KRW", "вон" to "KRW",
        "thb" to "THB", "baht" to "THB", "бат" to "THB",
        "kgs" to "KGS", "tjs" to "TJS", "somoni" to "TJS", "сомони" to "TJS",
        "azn" to "AZN", "manat" to "AZN", "манат" to "AZN"
    )
}
