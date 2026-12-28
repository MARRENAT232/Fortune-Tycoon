package com.example.utils

enum class Rarity(val displayName: String, val colorHex: String) {
    COMMON("Обычная", "#9E9E9E"),
    RARE("Редкая", "#2196F3"),
    EPIC("Эпическая", "#9C27B0"),
    LEGENDARY("Легендарная", "#FF9800")
}

data class CarModel(
    val key: String,
    val name: String,
    val basePrice: Long,
    val minLevel: Int,
    val rarity: Rarity,
    val description: String,
    val carClass: String = "Эконом",
    val minPrestige: Int = 0
) {
    val emoji: String
        get() {
            val k = key.lowercase()
            return when {
                k.contains("zhiguli") || k.contains("lada") || k.contains("granta") || k.contains("vesta") || k.contains("niva") -> "🚗"
                k.contains("rio") || k.contains("solaris") || k.contains("polo") || k.contains("logan") || k.contains("golf") -> "🚕"
                k.contains("mark") || k.contains("camaro") || k.contains("challenger") || k.contains("supra") -> "🚙"
                k.contains("wrx") -> "🌀"
                k.contains("camry") || k.contains("k5") || k.contains("lexus") -> "🚘"
                k.contains("mustang") -> "🐎"
                k.contains("mercedes") || k.contains("mercedas") || k.contains("maybach") -> "🕴️"
                k.contains("m5") || k.contains("bmw") -> "🔥"
                k.contains("m3") || k.contains("m4") -> "⚡"
                k.contains("rs6") || k.contains("rs7") || k.contains("audi") -> "🐺"
                k.contains("r8") -> "🛸"
                k.contains("911") || k.contains("taycan") || k.contains("cayenne") || k.contains("panamera") -> "🏁"
                k.contains("urus") || k.contains("touareg") || k.contains("bentayga") -> "🐃"
                k.contains("aventa") || k.contains("lamborghini") || k.contains("huracan") || k.contains("revuelto") -> "🐂"
                k.contains("p1") || k.contains("mclaren") -> "🚀"
                k.contains("sf90") || k.contains("laferrari") || k.contains("ferrari") -> "🔴"
                k.contains("huayra") || k.contains("pagani") -> "💎"
                k.contains("chiron") || k.contains("bugatti") || k.contains("bolide") || k.contains("tourbillon") -> "👑"
                k.contains("cullinan") || k.contains("aston") || k.contains("bentley") -> "🎩"
                k.contains("jesko") || k.contains("koenigsegg") -> "🚀"
                k.contains("phantom") || k.contains("ghost") || k.contains("spectre") || k.contains("royal") -> "🏰"
                k.contains("gt3") -> "🏁"
                k.contains("black") -> "🖤"
                k.contains("cs") -> "⚡"
                else -> "🚗"
            }
        }
}

enum class PropertyType(val displayName: String) {
    HOUSE("Жилье"),
    YACHT("Яхта"),
    BUSINESS("Предприятие")
}

data class PropertyModel(
    val key: String,
    val name: String,
    val basePrice: Long,
    val minLevel: Int,
    val type: PropertyType,
    val description: String
)

data class BusinessModel(
    val key: String,
    val name: String,
    val category: String,
    val basePrice: Long,
    val minLevel: Int,
    val incomePerMinute: Long,
    val description: String,
    val iconEmoji: String
)

object GameData {
    val cars = listOf(
        // === ЭКОНОМ ===
        CarModel("zhiguli", "Lada 2107", 12000L, 1, Rarity.COMMON, "Надежная классика отечественного автопрома. Идеальна для старта.", "Эконом"),
        CarModel("lada_niva", "Lada Niva Legend", 16000L, 1, Rarity.COMMON, "Легендарный компактный внедорожник с постоянным полным приводом.", "Эконом"),
        CarModel("lada_granta", "Lada Granta", 18000L, 1, Rarity.COMMON, "Практичный и доступный отечественный автомобиль на каждый день.", "Эконом"),
        CarModel("lada_vesta", "Lada Vesta NG", 21000L, 1, Rarity.COMMON, "Современный городской седан с просторным салоном и уверенной управляемостью.", "Эконом"),
        CarModel("renault_logan", "Renault Logan", 22000L, 1, Rarity.COMMON, "Народный автомобиль повышенной надежности с энергоемкой подвеской.", "Эконом"),
        CarModel("kia_rio", "Kia Rio Sedan", 25000L, 1, Rarity.COMMON, "Практичный и экономичный корейский седан. Выбор миллионов.", "Эконом"),
        CarModel("hyundai_solaris", "Hyundai Solaris", 27000L, 1, Rarity.COMMON, "Комфортный корейский седан. Популярен и прост в обслуживании.", "Эконом"),
        CarModel("volkswagen_polo", "Volkswagen Polo", 30000L, 1, Rarity.COMMON, "Строгий немецкий лифтбек, эталон надежности в своем сегменте.", "Эконом"),
        CarModel("volkswagen_golf_gti", "Volkswagen Golf GTI", 42000L, 2, Rarity.COMMON, "Классический заряженный хэтчбек с динамичным турбомотором.", "Эконом"),

        // === КОМФОРТ ===
        CarModel("toyota_camry", "Toyota Camry XV70 3.5", 85000L, 2, Rarity.COMMON, "Знаменитый седан бизнес-класса с надежным мотором V6.", "Комфорт"),
        CarModel("kia_k5", "Kia K5 GT-Line", 90000L, 2, Rarity.COMMON, "Современный корейский седан с выразительным дизайном и панорамной крышей.", "Комфорт"),
        CarModel("lexus_es", "Lexus ES 350", 120000L, 2, Rarity.RARE, "Премиальный комфорт на базе лучших японских технологий.", "Комфорт"),
        CarModel("audi_a6", "Audi A6 C8", 140000L, 3, Rarity.RARE, "Изысканный немецкий бизнес-седан с полным приводом Quattro.", "Комфорт"),
        CarModel("mercedas_e", "Mercedes-Benz E-Class W213", 150000L, 3, Rarity.RARE, "Бизнес-класс в лучшем проявлении. Комфорт, статус и немецкая надежность.", "Комфорт"),
        CarModel("bmw_5", "BMW 5 Series G30", 160000L, 3, Rarity.RARE, "Идеальный баланс между драйверским характером и комфортом бизнес-класса.", "Комфорт"),
        CarModel("lexus_lc500", "Lexus LC 500", 280000L, 4, Rarity.RARE, "Элегантное гран-турер купе с атмосферным двигателем V8.", "Комфорт"),
        CarModel("porsche_panamera", "Porsche Panamera Turbo", 480000L, 5, Rarity.EPIC, "Четырехдверный спорткар, сочетающий бизнес-комфорт и гоночную динамику.", "Комфорт"),

        // === СПОРТ ===
        CarModel("toyora_mark", "Toyota Mark II JZX100", 45000L, 2, Rarity.COMMON, "Легенда заднеприводных купе и седанов. Японская классика.", "Спорт"),
        CarModel("subaru_wrx", "Subaru WRX STI", 65000L, 3, Rarity.RARE, "Раллийная классика с симметричным полным приводом и оппозитным мотором.", "Спорт"),
        CarModel("ford_mustang", "Ford Mustang GT V8", 110000L, 3, Rarity.RARE, "Американское купе с мощным атмосферным V8 и выразительным характером.", "Спорт"),
        CarModel("chevrolet_camaro", "Chevrolet Camaro SS", 115000L, 3, Rarity.RARE, "Агрессивный силуэт и мощный американский двигатель V8 LT1.", "Спорт"),
        CarModel("dodge_challenger", "Dodge Challenger SRT", 130000L, 3, Rarity.RARE, "Классический американский маслкар с впечатляющей тягой на прямой.", "Спорт"),
        CarModel("toyota_supra", "Toyota GR Supra A90", 185000L, 3, Rarity.RARE, "Возрожденная японская легенда с рядной шестеркой и спортивной подвеской.", "Спорт"),
        CarModel("nissan_skyline_r34", "Nissan Skyline GT-R R34", 240000L, 4, Rarity.EPIC, "Коллекционное японское купе с культовым двигателем RB26DETT.", "Спорт"),
        CarModel("bavaria_m5", "BMW M5 F90 LCI", 320000L, 4, Rarity.RARE, "Полноприводный спортивный седан с молниеносным разгоном.", "Спорт"),
        CarModel("mercedes_c63", "Mercedes-AMG C63 S Coupe", 390000L, 4, Rarity.RARE, "Динамичное купе с ручной сборкой двигателя V8 Biturbo.", "Спорт"),
        CarModel("bmw_m3", "BMW M3 Competition G80", 450000L, 4, Rarity.RARE, "Спортивный седан с эталонной управляемостью и отточенной динамикой.", "Спорт"),
        CarModel("bmw_m4", "BMW M4 CSL", 490000L, 5, Rarity.EPIC, "Облегченное трековое купе с карбоновыми элементами и жестким шасси.", "Спорт"),
        CarModel("nissan_gtr", "Nissan GT-R R35", 500000L, 4, Rarity.EPIC, "Японский полноприводный суперкар с легендарной системой старта.", "Спорт"),
        CarModel("mercedes_cls63", "Mercedes-AMG CLS 63 S", 580000L, 5, Rarity.EPIC, "Стильное четырехдверное купе с мощным V8 и строгим силуэтом.", "Спорт"),
        CarModel("audi_rs7", "Audi RS7 Sportback Performance", 780000L, 5, Rarity.EPIC, "Стремительный лифтбек с технологичным полным приводом и 630 л.с.", "Спорт"),
        CarModel("bmw_m8", "BMW M8 Competition Coupe", 980000L, 6, Rarity.EPIC, "Флагманское спортивное купе с роскошным салоном и ураганной скоростью.", "Спорт"),
        CarModel("bmw_m5_cs", "BMW M5 CS Frozen Green", 1200000L, 6, Rarity.EPIC, "Лимитированный трековый суперседан с карбоновым капотом и ковшами.", "Спорт"),
        CarModel("nissan_370z_nismo", "Nissan 370Z Nismo", 145000L, 3, Rarity.RARE, "Атмосферное заднеприводное купе с острой управляемостью.", "Спорт"),
        CarModel("ford_mustang_shelby", "Ford Mustang Shelby GT500", 620000L, 5, Rarity.EPIC, "Компрессорный 5.2 V8 мощностью 760 л.с. и трековая настройка шасси.", "Спорт"),
        CarModel("porsche_gt4_rs", "Porsche 718 Cayman GT4 RS", 1450000L, 6, Rarity.EPIC, "Среднемоторный трековый снаряд с атмосферной шестёркой на 9000 об/мин.", "Спорт"),
        CarModel("bmw_m4_gt3", "BMW M4 GT3 Evo", 1650000L, 7, Rarity.EPIC, "Гоночный болид класса GT3 с карбоновым кузовом и развитой аэродинамикой.", "Спорт"),
        CarModel("nissan_gtr_nismo_special", "Nissan GT-R R35 Nismo Special", 1900000L, 7, Rarity.EPIC, "Финальная трековая спецверсия легендарного японского флагмана.", "Спорт"),

        // === ВНЕДОРОЖНИКИ ===
        CarModel("volkswagen_touareg", "Volkswagen Touareg R", 190000L, 3, Rarity.RARE, "Технологичный немецкий кроссовер с гибридной силовой установкой.", "Внедорожники"),
        CarModel("toyota_lc300", "Toyota Land Cruiser 300", 250000L, 3, Rarity.RARE, "Рамный японский внедорожник, готовый к любым дорогам и испытаниям.", "Внедорожники"),
        CarModel("bmw_x5m", "BMW X5 M Competition", 380000L, 4, Rarity.RARE, "Спортивный кроссовер с высокой динамикой и выразительным выхлопом.", "Внедорожники"),
        CarModel("lexus_lx600", "Lexus LX 600 Luxury", 440000L, 4, Rarity.EPIC, "Флагманский рамный внедорожник с премиальной отделкой салона.", "Внедорожники"),
        CarModel("porsche_cayenne", "Porsche Cayenne Turbo GT", 550000L, 4, Rarity.EPIC, "Рекордсмен треков среди кроссоверов. Точная управляемость и мощь.", "Внедорожники"),
        CarModel("mercedes_g63", "Mercedes-Benz G63 AMG", 750000L, 5, Rarity.EPIC, "Узнаваемый внедорожник премиум-класса. Брутальный дизайн, полный привод и V8 битурбо.", "Внедорожники"),
        CarModel("audi_rs_q8", "Audi RS Q8 Performance", 920000L, 6, Rarity.EPIC, "Флагманский спортивный кроссовер из Ингольштадта с керамическими тормозами.", "Внедорожники"),
        CarModel("lamborghini_urus", "Lamborghini Urus Performante", 2200000L, 7, Rarity.EPIC, "Сверхмощный люксовый кроссовер, сочетающий характер суперкара и практичность.", "Внедорожники"),
        CarModel("bentley_bentayga", "Bentley Bentayga Speed W12", 4200000L, 9, Rarity.LEGENDARY, "Британский люксовый внедорожник ручной сборки с мотором W12.", "Внедорожники"),
        CarModel("mercedes_g63_6x6", "Mercedes-AMG G63 6x6", 8500000L, 10, Rarity.LEGENDARY, "Культовый трёхосный монстр с портальными мостами и шестью ведущими колёсами.", "Внедорожники", 1),
        CarModel("mercedes_g63_brabus_900", "Mercedes-AMG G63 Rocket 900", 14500000L, 12, Rarity.LEGENDARY, "Форсированный до 900 л.с. карбоновый широкофюзеляжный внедорожник.", "Внедорожники", 2),
        CarModel("rolls_cullinan", "Rolls-Royce Cullinan Black Badge", 18000000L, 13, Rarity.LEGENDARY, "Вершина среди представительских внедорожников. Безупречный комфорт.", "Внедорожники"),
        CarModel("rolls_cullinan_mansory", "Rolls-Royce Cullinan Billionaire", 48000000L, 18, Rarity.LEGENDARY, "Эксклюзивная коллекционная версия с индивидуальным салоном ручной работы.", "Внедорожники", 2),
        CarModel("mercedes_maybach_g650_landaulet", "Mercedes-Maybach G650 Landaulet", 65000000L, 20, Rarity.LEGENDARY, "Ультра-редкий кабриолет-внедорожник с V12 и тиражом всего 99 экземпляров.", "Внедорожники", 3),

        // === СУПЕРКАРЫ ===
        CarModel("aura_rs6", "Audi RS6 Avant C8", 650000L, 5, Rarity.EPIC, "Элитный универсал повышенной мощности. Семейный суперкар на каждый день.", "Суперкары"),
        CarModel("audi_r8", "Audi R8 V10 Performance", 950000L, 5, Rarity.EPIC, "Суперкар с атмосферным двигателем V10 и системой полного привода Quattro.", "Суперкары"),
        CarModel("aston_vantage", "Aston Martin Vantage F1 Edition", 1150000L, 6, Rarity.EPIC, "Британское купе с отточенной аэродинамикой и благородным звучанием.", "Суперкары"),
        CarModel("porsha_911", "Porsche 911 Turbo S", 1400000L, 6, Rarity.EPIC, "Икона немецкого автоспорта. Безупречная управляемость и динамика.", "Суперкары"),
        CarModel("porsche_taycan", "Porsche Taycan Turbo S", 1800000L, 6, Rarity.EPIC, "Электрический спорткар с мгновенным ускорением и футуристичным дизайном.", "Суперкары"),
        CarModel("lamborghini_huracan", "Lamborghini Huracan Tecnica", 2050000L, 7, Rarity.EPIC, "Итальянский суперкар с высокооборотистым атмосферным V10.", "Суперкары"),
        CarModel("aston_dbs", "Aston Martin DBS 770 Ultimate", 2300000L, 7, Rarity.EPIC, "Флагманский британский суперкар с твин-турбо V12 и карбоновым обвесом.", "Суперкары"),
        CarModel("mclaren_720s", "McLaren 720S", 2500000L, 7, Rarity.EPIC, "Аэродинамический шедевр из Уокинга. Феноменально быстрый на треке.", "Суперкары"),
        CarModel("mercedes_amg_gt_black", "Mercedes-AMG GT Black Series", 2800000L, 8, Rarity.LEGENDARY, "Экстремальный трековый автомобиль с карбоновым антикрылом и V8.", "Суперкары"),
        CarModel("porsche_gt3_rs", "Porsche 911 GT3 RS Weissach", 3200000L, 8, Rarity.LEGENDARY, "Король трека с системой активной аэродинамики DRS и гоночной подвеской.", "Суперкары"),
        CarModel("lambor_aventa", "Lamborghini Aventador SVJ", 3500000L, 8, Rarity.LEGENDARY, "Флагманский итальянский суперкар с атмосферным V12 и дверями-гильотинами.", "Суперкары"),
        CarModel("ferrari_pista", "Ferrari 488 Pista", 3850000L, 8, Rarity.LEGENDARY, "Трековая версия с технологиями Формулы-1 и облегченным кузовом.", "Суперкары"),
        CarModel("ferrari_f8_tributo", "Ferrari F8 Tributo", 4100000L, 8, Rarity.LEGENDARY, "Классический среднемоторный суперкар из Маранелло с двигателем V8 Biturbo.", "Суперкары"),
        CarModel("ferrari_812", "Ferrari 812 Competizione", 4400000L, 9, Rarity.LEGENDARY, "Ограниченная серия с уникальным переднерасположенным V12 на 830 л.с.", "Суперкары"),
        CarModel("lamborghini_huracan_sto", "Lamborghini Huracan STO", 5200000L, 9, Rarity.LEGENDARY, "Омологированный для дорог болид серии Super Trofeo с карбоновым оперением.", "Суперкары"),
        CarModel("mclaren_765lt", "McLaren 765LT Spider", 6400000L, 10, Rarity.LEGENDARY, "Экстремальная версия Longtail с титановым выхлопом и 765 л.с.", "Суперкары"),
        CarModel("ferrari_daytona_sp3", "Ferrari Daytona SP3", 16500000L, 13, Rarity.LEGENDARY, "Шедевр серии Icona с атмосферным V12 и дизайном прототипов 60-х.", "Суперкары", 2),
        CarModel("lamborghini_sian_fkp", "Lamborghini Sian FKP 37", 24000000L, 14, Rarity.LEGENDARY, "Первый гибрид марки на суперконденсаторах. Выпущено всего 63 купе.", "Суперкары", 2),

        // === ГИПЕРКАРЫ ===
        CarModel("mclaren_p1", "McLaren P1 Hybrid", 4800000L, 9, Rarity.LEGENDARY, "Британский гибридный гиперкар. Технологии Формулы-1 на обычных дорогах.", "Гиперкары"),
        CarModel("lamborghini_revuelto", "Lamborghini Revuelto V12", 5600000L, 9, Rarity.LEGENDARY, "Новейший гибридный флагман мощностью 1015 л.с. на базе V12.", "Гиперкары"),
        CarModel("ferruccio_sf90", "Ferrari SF90 Stradale", 6200000L, 10, Rarity.LEGENDARY, "Гибридный гиперкар нового поколения с тремя электромоторами.", "Гиперкары"),
        CarModel("ferrari_laferrari", "Ferrari LaFerrari", 8500000L, 10, Rarity.LEGENDARY, "Шедевр из Маранелло. Атмосферный V12 и система рекуперации HY-KERS.", "Гиперкары", 1),
        CarModel("porsche_918", "Porsche 918 Spyder", 9000000L, 10, Rarity.LEGENDARY, "Уникальный гибридный гиперкар, опередивший свое время.", "Гиперкары", 1),
        CarModel("mclaren_senna", "McLaren Senna GTR", 10200000L, 11, Rarity.LEGENDARY, "Экстремальный гиперкар, названный в честь легендарного чемпиона Ф-1.", "Гиперкары", 1),
        CarModel("pagani_huayra", "Pagani Huayra Roadster", 11000000L, 11, Rarity.LEGENDARY, "Искусство из карбона и титана. Редкий коллекционный гиперкар.", "Гиперкары", 2),
        CarModel("aston_valkyrie", "Aston Martin Valkyrie AMR Pro", 13500000L, 12, Rarity.LEGENDARY, "Болид, созданный совместно с инженерами Формулы-1.", "Гиперкары", 2),
        CarModel("bugatello_chiron", "Bugatti Chiron Super Sport", 15000000L, 12, Rarity.LEGENDARY, "Король скоростных трасс. 1600 л.с., роскошь и безупречная инженерия.", "Гиперкары", 2),
        CarModel("koenigsegg_regera", "Koenigsegg Regera", 18500000L, 13, Rarity.LEGENDARY, "Шведский мегакар без классической коробки передач с прямой тягой Direct Drive.", "Гиперкары", 2),
        CarModel("pagani_utopia", "Pagani Utopia Coupe", 20000000L, 13, Rarity.LEGENDARY, "Эксклюзивный итальянский гиперкар с механической коробкой передач.", "Гиперкары", 3),
        CarModel("koenigsegg_jesko", "Koenigsegg Jesko Attack", 22000000L, 14, Rarity.LEGENDARY, "Экстремальный шведский гиперкар с активной аэродинамикой нового поколения.", "Гиперкары", 3),
        CarModel("koenigsegg_gemera", "Koenigsegg Gemera V8", 25000000L, 14, Rarity.LEGENDARY, "Четырёхместный мегакар с гибридной силовой установкой на 2300 л.с.", "Гиперкары", 3),
        CarModel("bugatti_bolide", "Bugatti Bolide Extreme", 28000000L, 15, Rarity.LEGENDARY, "Трековый гиперкар. 1850 л.с. в сверхлегком карбоновом монококе.", "Гиперкары", 4),
        CarModel("bugatti_tourbillon", "Bugatti Tourbillon V16", 34000000L, 16, Rarity.LEGENDARY, "Новейшая эра Bugatti с атмосферным V16 и приборной панелью от швейцарских часовщиков.", "Гиперкары", 4),
        CarModel("mclaren_speedtail", "McLaren Speedtail Hyper-GT", 42000000L, 17, Rarity.LEGENDARY, "Трёхместный гипер-гранд-турер с центральной посадкой и скоростью 403 км/ч.", "Гиперкары", 2),
        CarModel("ferrari_f80", "Ferrari F80 Hybrid V6", 52000000L, 18, Rarity.LEGENDARY, "Флагман нового десятилетия из Маранелло с гоночной гибридной установкой на 1200 л.с.", "Гиперкары", 2),
        CarModel("lamborghini_veneno", "Lamborghini Veneno Roadster", 68000000L, 20, Rarity.LEGENDARY, "Радикальная коллекционная редкость. Создано всего 9 родстеров в мире.", "Гиперкары", 3),
        CarModel("aston_valour_victor", "Aston Martin Victor V12", 82000000L, 21, Rarity.LEGENDARY, "Единственный в мире карбоновый монстр с атмосферным V12 и механикой.", "Гиперкары", 3),
        CarModel("pagani_zonda_hp", "Pagani Zonda HP Barchetta", 95000000L, 22, Rarity.LEGENDARY, "Финальный аккорд легенды Zonda. Всего три автомобиля, созданных лично для коллекции.", "Гиперкары", 3),
        CarModel("koenigsegg_cc850", "Koenigsegg CC850 Engage", 115000000L, 24, Rarity.LEGENDARY, "Юбилейный мегакар с уникальной трансмиссией, сочетающей механику и автомат.", "Гиперкары", 3),
        CarModel("bugatti_centodieci", "Bugatti Centodieci White", 140000000L, 25, Rarity.LEGENDARY, "Дань уважения EB110. 1600 л.с. и лимитированный тираж в 10 машин.", "Гиперкары", 3),
        CarModel("pagani_imola_roadster", "Pagani Imola Roadster", 175000000L, 27, Rarity.LEGENDARY, "Открытый гиперкар с экстремальным аэродинамическим пакетом и титановым шасси.", "Гиперкары", 3),
        CarModel("bugatti_mistral", "Bugatti W16 Mistral Gold", 220000000L, 29, Rarity.LEGENDARY, "Прощальный шедевр эпохи W16 — самый быстрый родстер в истории.", "Гиперкары", 4),
        CarModel("koenigsegg_jesko_absolut", "Koenigsegg Jesko Absolut", 280000000L, 31, Rarity.LEGENDARY, "Создан для абсолютного рекорда скорости свыше 530 км/ч.", "Гиперкары", 4),
        CarModel("ferrari_250_gto_1962", "Ferrari 250 GTO 1962", 420000000L, 35, Rarity.LEGENDARY, "Святой Грааль автомобильных коллекционеров. Икона мировых аукционов.", "Гиперкары", 4),
        CarModel("bugatti_voiture_noire", "Bugatti La Voiture Noire", 580000000L, 38, Rarity.LEGENDARY, "Уникальный шедевр в единственном экземпляре из чёрного карбона ручной выкладки.", "Гиперкары", 4),
        CarModel("mercedes_300_slr_uhlenhaut", "Mercedes-Benz 300 SLR Uhlenhaut", 850000000L, 42, Rarity.LEGENDARY, "Самый дорогой автомобиль в истории человечества. Абсолютная легенда.", "Гиперкары", 4),

        // === ЛЮКС ===
        CarModel("bentley_continental", "Bentley Continental GT Speed", 3800000L, 8, Rarity.LEGENDARY, "Роскошное британское купе для комфортных путешествий на высокой скорости.", "Люкс", 1),
        CarModel("bentley_flying_spur", "Bentley Flying Spur Mulliner", 6800000L, 10, Rarity.LEGENDARY, "Представительский седан ручной сборки с отделкой кожей и шпоном.", "Люкс", 1),
        CarModel("maybach_s680", "Mercedes-Maybach S680 V12", 12000000L, 11, Rarity.LEGENDARY, "Вершина немецкого комфорта с величественным и тихим мотором V12.", "Люкс", 2),
        CarModel("rolls_ghost", "Rolls-Royce Ghost Extended", 14500000L, 12, Rarity.LEGENDARY, "Элегантный представительский седан с фирменной плавностью хода.", "Люкс", 2),
        CarModel("bentley_mulsanne", "Bentley Mulsanne Speed", 16000000L, 12, Rarity.LEGENDARY, "Классический британский флагман с мощным двигателем V8 6.75л.", "Люкс", 3),
        CarModel("rolls_spectre", "Rolls-Royce Spectre EV", 21000000L, 14, Rarity.LEGENDARY, "Первое полностью электрическое ультра-люкс купе в истории марки.", "Люкс", 3),
        CarModel("royal_phantom", "Rolls-Royce Phantom VIII", 25000000L, 15, Rarity.LEGENDARY, "Эталон автомобильной роскоши и статуса в мире представительских авто.", "Люкс", 4),
        CarModel("bentley_bacalar", "Bentley Mulliner Bacalar", 45000000L, 17, Rarity.LEGENDARY, "Эксклюзивная баркетта из ателье Mulliner с отделкой из тысячелетнего дерева.", "Люкс", 2),
        CarModel("bentley_batur", "Bentley Mulliner Batur W12", 74000000L, 20, Rarity.LEGENDARY, "Прощальное купе с самым мощным мотором W12 и деталями из 18-каратного золота.", "Люкс", 3),
        CarModel("maybach_exelero", "Maybach Exelero Concept", 130000000L, 25, Rarity.LEGENDARY, "Единственный в мире монументальный супер-гранд-турер длиной почти 6 метров.", "Люкс", 3),
        CarModel("rolls_sweptail", "Rolls-Royce Sweptail One-Off", 260000000L, 30, Rarity.LEGENDARY, "Автомобиль, созданный по индивидуальному заказу с вдохновением от суперяхт.", "Люкс", 4),
        CarModel("rolls_boat_tail", "Rolls-Royce Boat Tail", 480000000L, 36, Rarity.LEGENDARY, "Икона программы Coachbuild с открывающейся кормой для шампанского и часов Bovet.", "Люкс", 4),
        CarModel("rolls_la_rose_noire", "Rolls-Royce La Rose Noire Droptail", 650000000L, 40, Rarity.LEGENDARY, "Шедевр автомобильного искусства с паркетом из 1600 фрагментов чёрного дерева.", "Люкс", 4),

        // === ИВЕНТ / ЛИМИТИРОВАННЫЕ СЕЗОННЫЕ АВТО ===
        CarModel("winter_gt3_ice", "Porsche 911 GT3 RS 'Arctic Frost'", 4200000L, 1, Rarity.LEGENDARY, "Зимняя коллекционная версия с бело-голубой ледяной ливреей.", "Эксклюзив"),
        CarModel("winter_gls_maybach", "Mercedes-Maybach GLS 600 'Winter Edition'", 6500000L, 1, Rarity.LEGENDARY, "Полярный люксовый внедорожник сезонного события.", "Эксклюзив"),
        CarModel("winter_bugatti_frost", "Bugatti Chiron 'Ice Diamond'", 14500000L, 1, Rarity.LEGENDARY, "Ледяной бриллиантовый гиперкар из зимнего календаря.", "Эксклюзив"),
        CarModel("spring_ferrari_roma", "Ferrari Roma 'Spring Blossom'", 4900000L, 1, Rarity.LEGENDARY, "Весенний гранд-турер в перламутровом исполнении.", "Эксклюзив"),
        CarModel("autumn_mclaren_crimson", "McLaren 720S 'Crimson Leaf'", 4400000L, 1, Rarity.LEGENDARY, "Осенний суперкар в глубоком рубиновом цвете.", "Эксклюзив"),
        CarModel("autumn_aston_amber", "Aston Martin DBS 'Amber Autumn'", 6200000L, 1, Rarity.LEGENDARY, "Янтарная лимитированная серия осеннего сезона.", "Эксклюзив"),
        CarModel("summer_cabrio", "Porsche 911 Speedster 'Summer Sunset'", 3500000L, 1, Rarity.LEGENDARY, "Лимитированный летний суперкабриолет. Доступен только во время Сезонного Ивента!", "Эксклюзив"),
        CarModel("cyber_truck_2077", "Cyberpunk Pickup 2077", 4800000L, 1, Rarity.LEGENDARY, "Футуристичный электрический пикап. Доступен только в Сезонном Календаре!", "Эксклюзив"),
        CarModel("hyper_bugatti_gold", "Bugatti Chiron 'Summer Gold Edition'", 12000000L, 1, Rarity.LEGENDARY, "Золотой эксклюзив с уникальной аэродинамикой. Лимитированный выпуск сезона!", "Эксклюзив")
    )

    val properties = listOf(
        // Houses
        PropertyModel("trailer", "Трейлер на окраине", 30000L, 1, PropertyType.HOUSE, "Компактный, зато свой уютный угол и собственная крыша над головой."),
        PropertyModel("studio", "Однокомнатная квартира", 120000L, 2, PropertyType.HOUSE, "Стандартная квартира в спальном районе. Чисто, тихо и аккуратно."),
        PropertyModel("loft_apt", "Апартаменты в стиле лофт", 220000L, 3, PropertyType.HOUSE, "Просторная студия с высокими потолками и панорамными окнами."),
        PropertyModel("townhouse", "Современный Таунхаус", 350000L, 3, PropertyType.HOUSE, "Современный таунхаус в тихом пригороде с ухоженным садом."),
        PropertyModel("penthouse", "Двухуровневый пентхаус", 850000L, 5, PropertyType.HOUSE, "Роскошный пентхаус в самом центре мегаполиса с панорамным видом."),
        PropertyModel("chalet", "Альпийское Шале в горах", 2200000L, 6, PropertyType.HOUSE, "Уединенная резиденция из кедра и камня с каминным залом и спа-зоной."),
        PropertyModel("mansion", "Загородная Вилла", 4500000L, 8, PropertyType.HOUSE, "Огромная вилла с большим бассейном, охраной и личным кинотеатром."),
        PropertyModel("underground_bunker", "Защищенный Комплекс 'Цитадель'", 9500000L, 9, PropertyType.HOUSE, "Автономная резиденция повышенной безопасности с собственной электростанцией."),
        PropertyModel("seaside_estate", "Поместье на Лазурном Берегу", 16000000L, 11, PropertyType.HOUSE, "Историческая усадьба у моря с собственным причалом и теннисным кортом."),
        PropertyModel("palace", "Дворцовый Комплекс", 25000000L, 12, PropertyType.HOUSE, "Величественная архитектура. Мрамор, парк и вертолетная площадка."),
        PropertyModel("sky_residence", "Пентхаус на вершине башни", 55000000L, 14, PropertyType.HOUSE, "Три этажа на высоте 400 метров над деловым центром столицы."),
        PropertyModel("monaco_penthouse", "Пентхаус 'Tour Odéon' в Монако", 85000000L, 16, PropertyType.HOUSE, "Вид на Средиземное море, личный панорамный бассейн и водная горка с террасы."),
        PropertyModel("como_villa", "Историческая Вилла на озере Комо", 115000000L, 18, PropertyType.HOUSE, "Итальянский мрамор, реликтовый парк, собственный причал и винный погреб XVII века."),
        PropertyModel("beverly_megamansion", "Мега-особняк в Беверли-Хиллз", 165000000L, 20, PropertyType.HOUSE, "20 спален, боулинг, галерея суперкаров на 40 машин и приватный спа-комплекс."),
        PropertyModel("scottish_castle", "Средневековый Замок в Шотландии", 220000000L, 22, PropertyType.HOUSE, "Настоящая каменная крепость с тысячей гектаров лесов и охотничьими угодьями."),
        PropertyModel("dubai_palm_villa", "Дворец на Пальме Джумейра", 310000000L, 25, PropertyType.HOUSE, "Частный пляж на километр, подводная гостиная и золотые интерьеры ручной работы."),
        PropertyModel("alpine_private_resort", "Закрытый Горнолыжный Курорт в Альпах", 480000000L, 28, PropertyType.HOUSE, "Личный склон, канатная дорога, вертолётный терминал и резиденция на вершине."),
        PropertyModel("fortune_skyscraper", "Личный Небоскрёб 'Fortune One'", 750000000L, 32, PropertyType.HOUSE, "110 этажей стекла и титана с собственным пентхаусом и смотровой площадкой."),

        // Yachts
        PropertyModel("cutter", "Прогулочный катер Ocean", 150000L, 3, PropertyType.YACHT, "Компактный и маневренный катер для прогулок по рекам и заливам."),
        PropertyModel("yacht_sport", "Спортивный круизер Riva", 290000L, 4, PropertyType.YACHT, "Элегантная итальянская моторная лодка с отделкой из красного дерева."),
        PropertyModel("yacht_catamaran", "Парусный Катамаран Lagoon", 450000L, 4, PropertyType.YACHT, "Просторный двухкорпусный катамаран для комфортных путешествий по океанам."),
        PropertyModel("yacht_comfort", "Комфорт-Яхта Horizon", 1200000L, 6, PropertyType.YACHT, "Яхта среднего класса с просторными каютами и всеми удобствами для отдыха."),
        PropertyModel("yacht_explorer", "Экспедиционная яхта Arctic", 3800000L, 8, PropertyType.YACHT, "Океанское судно ледового класса с запасом хода на 5 000 миль."),
        PropertyModel("superyacht", "Мегаяхта Poseidon", 8000000L, 10, PropertyType.YACHT, "Крупная люксовая суперяхта. Настоящий плавучий пятизвездочный отель."),
        PropertyModel("yacht_tri_deck", "Трёхпалубная яхта Serenity", 22000000L, 13, PropertyType.YACHT, "Резиденция на воде с бассейном, кинозалом и ангаром для водных скутеров."),
        PropertyModel("gigayacht", "Гигаяхта Eclipse", 45000000L, 15, PropertyType.YACHT, "Одна из самых больших частных яхт в мире с двумя вертолетными площадками."),
        PropertyModel("yacht_sunreef_80", "Эко-катамаран Sunreef 80 Power", 18000000L, 12, PropertyType.YACHT, "Солнечные панели в корпусе, огромная терраса и бесшумный океанский ход."),
        PropertyModel("yacht_flying_fox", "Суперяхта Flying Fox 136m", 95000000L, 18, PropertyType.YACHT, "Шесть палуб, двухуровневый спа-центр и 12-метровый бассейн вдоль кормы."),
        PropertyModel("yacht_azzam", "Мегаяхта Azzam 180m", 210000000L, 24, PropertyType.YACHT, "Флагман мирового флота: скорость 30 узлов, салон длиной 29 метров и бронированный корпус."),
        PropertyModel("yacht_submersible", "Яхта-субмарина Migaloo M5", 420000000L, 28, PropertyType.YACHT, "Погружающаяся частная резиденция с глубиной погружения до 250 метров."),
        PropertyModel("yacht_floating_city", "Плавающий Дворец 'Atlantis Sovereign'", 820000000L, 35, PropertyType.YACHT, "Автономный морской город с ангаром для субмарин, садом и тремя вертолётными площадками."),

        // Extra Luxury Estates & Assets
        PropertyModel("nightclub", "Клубный дом 'Neon'", 3000000L, 6, PropertyType.BUSINESS, "Популярное заведение с концертной площадкой и авторской кухней."),
        PropertyModel("art_gallery", "Частная Галерея Искусств", 12000000L, 8, PropertyType.BUSINESS, "Коллекция редких полотен и скульптур мирового уровня."),
        PropertyModel("vineyard_estate", "Винодельческое Поместье в Тоскане", 28000000L, 10, PropertyType.BUSINESS, "Сотни гектаров элитных виноградников и собственное производство."),
        PropertyModel("helicopter_vip", "Личный Вертолёт Airbus ACH160", 38000000L, 11, PropertyType.BUSINESS, "Быстрые перелёты над пробками прямо к вертолётной площадке вашей виллы."),
        PropertyModel("it_corp", "IT-Корпорация 'Apex'", 60000000L, 11, PropertyType.BUSINESS, "Гигант в сфере высоких технологий, разрабатывающий облачные платформы."),
        PropertyModel("gulfstream_g700", "Частный Джет Gulfstream G700", 78000000L, 12, PropertyType.BUSINESS, "Межконтинентальный лайнер с ультрапросторным салоном и дальностью 14 000 км."),
        PropertyModel("football_club", "Европейский Футбольный Клуб", 95000000L, 13, PropertyType.BUSINESS, "Контрольный пакет акций клуба высшей лиги и современный стадион."),
        PropertyModel("swiss_gold_vault", "Швейцарское Хранилище Золота", 130000000L, 14, PropertyType.BUSINESS, "Бронированный бункер в Альпах с тоннами банковских слитков 999.9 пробы."),
        PropertyModel("private_island", "Личный Остров на Мальдивах", 150000000L, 15, PropertyType.BUSINESS, "Собственный тропический остров посреди океана с частной виллой."),
        PropertyModel("bombardier_8000", "Сверхзвуковой Джет Global 8000", 195000000L, 17, PropertyType.BUSINESS, "Рекордная дальность и скорость близкая к звуковому барьеру для элитных перелётов."),
        PropertyModel("private_jet_fleet", "Авиапарк Бизнес-Джетов", 240000000L, 15, PropertyType.BUSINESS, "Флот из трех дальнемагистральных частных самолетов."),
        PropertyModel("classic_car_museum", "Частный Музей Автомобильных Легенд", 290000000L, 20, PropertyType.BUSINESS, "50 редчайших автомобилей XX века в климатическом выставочном зале."),
        PropertyModel("space_station", "Личный Модуль на МКС", 350000000L, 15, PropertyType.BUSINESS, "Собственный исследовательский орбитальный модуль на околоземной орбите."),
        PropertyModel("f1_team", "Собственная Команда Формулы-1", 520000000L, 26, PropertyType.BUSINESS, "Конструкторская база, аэротруба и участие в главном чемпионате автоспорта."),
        PropertyModel("luxury_resort_chain", "Сеть 5★ Курортов 'Imperial'", 680000000L, 30, PropertyType.BUSINESS, "Пятнадцать элитных отелей на Бали, Сейшелах, в Дубае и Куршевеле."),
        PropertyModel("private_archipelago", "Частный Архипелаг в Тихом Океане", 950000000L, 34, PropertyType.BUSINESS, "Семь собственных островов с взлётной полосой, мариной и заповедником."),
        PropertyModel("orbital_space_hotel", "Орбитальный Отель 'Aurelia'", 1_500_000_000L, 40, PropertyType.BUSINESS, "Первый в истории космический курорт с искусственной гравитацией и видом на Землю.")
    )

    val jobs = listOf(
        JobModel(
            key = "car_wash",
            name = "Автомойка",
            description = "Очищайте кузов автомобиля от загрязнений, чтобы получить оплату.",
            minLevel = 1,
            basePay = 250L,
            xpReward = 15,
            cooldownSeconds = 5,
            licenseRequired = null
        ),
        JobModel(
            key = "taxi",
            name = "Служба Такси",
            description = "Нажмите вовремя на тормоз в зелёной зоне реакции!",
            minLevel = 2,
            basePay = 800L,
            xpReward = 40,
            cooldownSeconds = 15,
            licenseRequired = "driver"
        ),
        JobModel(
            key = "mechanic",
            name = "Автомеханик",
            description = "Повторите цветовую комбинацию для точной настройки двигателя!",
            minLevel = 3,
            basePay = 2500L,
            xpReward = 100,
            cooldownSeconds = 40,
            licenseRequired = "driver"
        ),
        JobModel(
            key = "courier",
            name = "Экспресс-Курьер",
            description = "Быстрая доставка ценных грузов. Выбирайте маршрут с умом!",
            minLevel = 5,
            basePay = 8000L,
            xpReward = 250,
            cooldownSeconds = 90,
            licenseRequired = "driver"
        ),
        JobModel(
            key = "investor",
            name = "Финансовый Трейдер",
            description = "Следите за динамикой графика и фиксируйте прибыль в оптимальный момент!",
            minLevel = 7,
            basePay = 25000L,
            xpReward = 600,
            cooldownSeconds = 180,
            licenseRequired = "luxury"
        ),
        JobModel(
            key = "syndicate",
            name = "Руководитель импорта",
            description = "Организация логистики и поставок премиальных автомобилей через таможню.",
            minLevel = 10,
            basePay = 95000L,
            xpReward = 1800,
            cooldownSeconds = 300,
            licenseRequired = "luxury"
        ),
        JobModel(
            key = "detailer",
            name = "Мастер детейлинга",
            description = "Полировка кузова и нанесение защитной керамики на редкие спорткары.",
            minLevel = 4,
            basePay = 4800L,
            xpReward = 160,
            cooldownSeconds = 55,
            licenseRequired = "driver"
        ),
        JobModel(
            key = "security_vip",
            name = "Кортеж сопровождения",
            description = "Управляйте дистанцией и скоростью VIP-кортежа в плотном городском потоке.",
            minLevel = 6,
            basePay = 16000L,
            xpReward = 420,
            cooldownSeconds = 120,
            licenseRequired = "driver"
        ),
        JobModel(
            key = "realtor",
            name = "Элитный брокер",
            description = "Закрывайте сделки по продаже пентхаусов и частных вилл на выгодных условиях.",
            minLevel = 8,
            basePay = 45000L,
            xpReward = 950,
            cooldownSeconds = 210,
            licenseRequired = "luxury"
        ),
        JobModel(
            key = "jeweler",
            name = "Эксперт-геммолог",
            description = "Оценивайте чистоту бриллиантов и подлинность редких хронометров под лупой.",
            minLevel = 12,
            basePay = 160000L,
            xpReward = 2600,
            cooldownSeconds = 360,
            licenseRequired = "luxury"
        ),
        JobModel(
            key = "airline_pilot",
            name = "Капитан бизнес-джета",
            description = "Проведите частный лайнер сквозь воздушные коридоры и выполните мягкую посадку.",
            minLevel = 15,
            basePay = 320000L,
            xpReward = 4500,
            cooldownSeconds = 480,
            licenseRequired = "luxury"
        ),
        JobModel(
            key = "it_architect",
            name = "Архитектор систем ИИ",
            description = "Проектируйте высоконагруженные финтех-кластеры и защищённые блокчейн-узлы.",
            minLevel = 18,
            basePay = 650000L,
            xpReward = 7800,
            cooldownSeconds = 600,
            licenseRequired = "luxury"
        ),
        JobModel(
            key = "barista",
            name = "Бариста в автокафе",
            description = "Соберите кофейные заказы по точному рецепту для спешащих водителей.",
            minLevel = 1,
            basePay = 420L,
            xpReward = 24,
            cooldownSeconds = 10,
            licenseRequired = null
        ),
        JobModel(
            key = "evacuator",
            name = "Служба эвакуации VIP",
            description = "Аккуратно затягивайте редкие спорткары на платформу, удерживая натяжение лебёдки.",
            minLevel = 9,
            basePay = 68000L,
            xpReward = 1350,
            cooldownSeconds = 240,
            licenseRequired = "driver"
        ),
        JobModel(
            key = "art_curator",
            name = "Арт-куратор аукциона",
            description = "Проверяйте подлинность редких картин и антиквариата перед закрытыми торгами.",
            minLevel = 11,
            basePay = 125000L,
            xpReward = 2200,
            cooldownSeconds = 330,
            licenseRequired = "luxury"
        ),
        JobModel(
            key = "racing_engineer",
            name = "Гоночный инженер F1",
            description = "Проведите молниеносный пит-стоп и замените все четыре колеса за считанные секунды.",
            minLevel = 14,
            basePay = 240000L,
            xpReward = 3600,
            cooldownSeconds = 420,
            licenseRequired = "driver"
        ),
        JobModel(
            key = "yacht_captain",
            name = "Капитан мега-яхты",
            description = "Удерживайте курс при сильном течении и аккуратно пришвартуйте яхту в марине Монако.",
            minLevel = 22,
            basePay = 1150000L,
            xpReward = 11500,
            cooldownSeconds = 660,
            licenseRequired = "luxury"
        ),
        JobModel(
            key = "space_director",
            name = "Директор запусков",
            description = "Синхронизируйте все системы ракеты перед стартом и запустите орбитальную миссию.",
            minLevel = 28,
            basePay = 2400000L,
            xpReward = 19000,
            cooldownSeconds = 780,
            licenseRequired = "luxury"
        )
    )

    val factions = listOf(
        FactionModel(
            key = "street_racers",
            name = "Автоклуб 'Форсаж'",
            tag = "RACER",
            description = "Сообщество любителей высокой скорости. Даёт +15% к заработку в службе Такси и 15% скидку на тюнинг.",
            minLevel = 2,
            joinPrice = 8000L
        ),
        FactionModel(
            key = "elite_club",
            name = "Деловой Совет Элиты",
            tag = "ELITE",
            description = "Закрытый клуб крупных предпринимателей. Увеличивает шансы в Апгрейдере на 5% и даёт +15% прибыли в Трейдинге.",
            minLevel = 5,
            joinPrice = 65000L
        ),
        FactionModel(
            key = "custom_mechanics",
            name = "Тюнинг-Ателье 'Мастера'",
            tag = "CUSTOM",
            description = "Инженеры и автоконструкторы. Повышает цену продажи машин на 15% и даёт бесплатный Nitro.",
            minLevel = 3,
            joinPrice = 20000L
        ),
        FactionModel(
            key = "yakuza_syndicate",
            name = "Корпорация 'Рю'",
            tag = "RYU",
            description = "Восточный холдинг со строгой дисциплиной. Повышает выплаты на любой работе на 20% и удваивает XP.",
            minLevel = 6,
            joinPrice = 120000L
        ),
        FactionModel(
            key = "it_monopolists",
            name = "IT-Альянс 'Монолит'",
            tag = "TECH",
            description = "Технологический союз. Сокращает время перезарядки всех работ на 25% и расширяет лимиты.",
            minLevel = 8,
            joinPrice = 250000L
        ),
        FactionModel(
            key = "crypto_cartel",
            name = "Крипто-Картель 'Блокчейн'",
            tag = "CRYPTO",
            description = "Цифровые финансисты нового поколения. Даёт +20% к добыче майнинг-ферм и +10% к доходу от IT-работ.",
            minLevel = 4,
            joinPrice = 45000L
        ),
        FactionModel(
            key = "royal_builders",
            name = "Девелоперы 'Мегаполис'",
            tag = "BUILD",
            description = "Строительная империя элитной недвижимости. Повышает прибыль от сбора со всех бизнесов на 18%.",
            minLevel = 7,
            joinPrice = 180000L
        ),
        FactionModel(
            key = "apex_motorsport",
            name = "Сборная 'Апекс Гран-При'",
            tag = "APEX",
            description = "Профессиональная гоночная команда. Даёт +20% к призовым в драг-рейсе и 15% скидку на тюнинг.",
            minLevel = 10,
            joinPrice = 450000L
        ),
        FactionModel(
            key = "shadow_bankers",
            name = "Синдикат 'Центробанк'",
            tag = "BANK",
            description = "Тайное финансовое братство. Увеличивает проценты по банковскому вкладу на 25% и даёт +15% ко всем работам.",
            minLevel = 12,
            joinPrice = 1200000L
        )
    )

    // Balanced diminishing-ROI economy (with 4h max offline accumulation cap in GameViewModel)
    val businesses = listOf(
        BusinessModel(
            key = "shawarma",
            name = "Кафе быстрого питания",
            category = "Общепит",
            basePrice = 25000L,
            minLevel = 2,
            incomePerMinute = 55L,
            description = "Уютное городское кафе. Стабильный поток гостей обеспечивает уверенный стартовый доход.",
            iconEmoji = "☕"
        ),
        BusinessModel(
            key = "coffee_point",
            name = "Сеть кофеен 'Aroma'",
            category = "Общепит",
            basePrice = 60000L,
            minLevel = 2,
            incomePerMinute = 120L,
            description = "Сеть стильных кофеен в бизнес-центрах города с высокой ежедневной выручкой.",
            iconEmoji = "🥐"
        ),
        BusinessModel(
            key = "carwash",
            name = "Автомойка 'Express Clean'",
            category = "Автобизнес",
            basePrice = 150000L,
            minLevel = 3,
            incomePerMinute = 260L,
            description = "Современная автомойка самообслуживания и премиального ухода за кузовом.",
            iconEmoji = "🧼"
        ),
        BusinessModel(
            key = "tire_service",
            name = "Детейлинг-центр 'Профи'",
            category = "Автобизнес",
            basePrice = 380000L,
            minLevel = 4,
            incomePerMinute = 580L,
            description = "Профессиональная полировка, керамика и сезонное обслуживание премиальных авто.",
            iconEmoji = "🔧"
        ),
        BusinessModel(
            key = "nightclub_neon",
            name = "Развлекательный центр 'Neon'",
            category = "Развлечения",
            basePrice = 900000L,
            minLevel = 5,
            incomePerMinute = 1250L,
            description = "Популярная концертная и лаунж-площадка в центре мегаполиса.",
            iconEmoji = "🎵"
        ),
        BusinessModel(
            key = "logistics_hub",
            name = "Логистический хаб 'ТрансПром'",
            category = "Логистика",
            basePrice = 2000000L,
            minLevel = 6,
            incomePerMinute = 2500L,
            description = "Крупный распределительный центр с собственным парком грузового транспорта.",
            iconEmoji = "🚚"
        ),
        BusinessModel(
            key = "it_company",
            name = "IT-Корпорация 'NextGen Tech'",
            category = "Технологии",
            basePrice = 4500000L,
            minLevel = 7,
            incomePerMinute = 5000L,
            description = "Разработка высоконагруженных облачных сервисов и финансовых платформ.",
            iconEmoji = "💻"
        ),
        BusinessModel(
            key = "private_clinic",
            name = "Частная клиника 'MedLux'",
            category = "Медицина",
            basePrice = 9000000L,
            minLevel = 8,
            incomePerMinute = 9000L,
            description = "Многопрофильный медицинский центр с новейшим диагностическим оборудованием.",
            iconEmoji = "🏥"
        ),
        BusinessModel(
            key = "car_dealership",
            name = "Сеть Автосалонов 'Elite Motors'",
            category = "Автобизнес",
            basePrice = 18000000L,
            minLevel = 10,
            incomePerMinute = 16000L,
            description = "Официальный дилер и импортер редких спортивных и представительских автомобилей.",
            iconEmoji = "🏢"
        ),
        BusinessModel(
            key = "hypermarket_chain",
            name = "Сеть гипермаркетов 'МегаМаркет'",
            category = "Ритейл",
            basePrice = 38000000L,
            minLevel = 11,
            incomePerMinute = 28000L,
            description = "Крупнейшая торговая сеть региона с тысячами ежедневных покупателей.",
            iconEmoji = "🛒"
        ),
        BusinessModel(
            key = "oil_rig",
            name = "Нефтяная Компания 'Черное Золото'",
            category = "Добыча ресурсов",
            basePrice = 80000000L,
            minLevel = 12,
            incomePerMinute = 50000L,
            description = "Добыча и переработка энергетических ресурсов с выходом на мировые рынки.",
            iconEmoji = "🛢️"
        ),
        BusinessModel(
            key = "crypto_datacenter",
            name = "Дата-центр 'NextCompute'",
            category = "Технологии",
            basePrice = 150000000L,
            minLevel = 13,
            incomePerMinute = 82000L,
            description = "Крупный вычислительный кластер для облачных вычислений и нейросетей.",
            iconEmoji = "⚡"
        ),
        BusinessModel(
            key = "sea_port",
            name = "Грузовой Морской Порт",
            category = "Логистика",
            basePrice = 240000000L,
            minLevel = 14,
            incomePerMinute = 115000L,
            description = "Международный контейнерный терминал, обслуживающий торговые маршруты.",
            iconEmoji = "⚓"
        ),
        BusinessModel(
            key = "space_tourism",
            name = "Космодром 'Galaxy Travel'",
            category = "Аэрокосмос",
            basePrice = 380000000L,
            minLevel = 15,
            incomePerMinute = 160000L,
            description = "Орбитальный туризм и коммерческие запуски спутников нового поколения.",
            iconEmoji = "🚀"
        ),
        BusinessModel(
            key = "orbital_energy",
            name = "Орбитальная Солнечная Станция",
            category = "Энергетика",
            basePrice = 600000000L,
            minLevel = 16,
            incomePerMinute = 220000L,
            description = "Масштабный энергетический проект будущего, обеспечивающий чистую энергию.",
            iconEmoji = "🛰️"
        )
    )

    val uniqueAuctionItems = listOf(
        AuctionItem(
            id = "auc_la_voiture_noire",
            name = "Prototype Bugatti 'La Voiture Noire' (1/1)",
            startingBid = 2000000L,
            description = "Единственный экземпляр в мире. Карбоновый монокок и двигатель W16 1500 л.с.",
            category = "Гиперкар (1/1)",
            carKey = "hyper_bugatti_gold"
        ),
        AuctionItem(
            id = "auc_diamond_ocean",
            name = "Легендарный Бриллиант 'Сердце Океана' (1/1)",
            startingBid = 1000000L,
            description = "Редкая королевская драгоценность 56 карат. Музейная редкость.",
            category = "Реликвия (1/1)",
            carKey = null
        ),
        AuctionItem(
            id = "auc_gold_rolex_paul",
            name = "Хронограф Rolex Daytona 'Paul Newman 1968' (1/1)",
            startingBid = 750000L,
            description = "Аутентичные исторические часы легендарного гонщика. Выпуск 1968 года.",
            category = "Часы (1/1)",
            carKey = null
        ),
        AuctionItem(
            id = "auc_cyber_hyperion",
            name = "Концепт-кар Cyber-Hyperion X (1/1)",
            startingBid = 3500000L,
            description = "Футуристичный экспериментальный автомобиль с электрической силовой установкой.",
            category = "Концепт (1/1)",
            carKey = "cyber_truck_2077"
        ),
        AuctionItem(
            id = "auc_aston_valkyrie_one",
            name = "Aston Martin Valkyrie 'Founder Spec' (1/1)",
            startingBid = 6500000L,
            description = "Специальный трековый экземпляр с индивидуальной карбоновой ливреей.",
            category = "Гиперкар (1/1)",
            carKey = "aston_valkyrie"
        ),
        AuctionItem(
            id = "auc_pagani_utopia_one",
            name = "Pagani Utopia 'Atelier Bespoke' (1/1)",
            startingBid = 9000000L,
            description = "Авторский экземпляр из Модены с открытой кулисой КПП и титановым выхлопом.",
            category = "Гиперкар (1/1)",
            carKey = "pagani_utopia"
        ),
        AuctionItem(
            id = "auc_golden_island_key",
            name = "Золотой Ключ от Башни 'Fortune Tower' (1/1)",
            startingBid = 10000000L,
            description = "Эксклюзивные права на главный пентхаус мегаполиса на высоте 500 метров.",
            category = "Недвижимость (1/1)",
            carKey = null
        ),
        AuctionItem(
            id = "auc_bugatti_tourbillon_one",
            name = "Bugatti Tourbillon 'First Prototype' (1/1)",
            startingBid = 16000000L,
            description = "Первый предсерийный прототип нового V16 гиперкара из Мольсема.",
            category = "Гиперкар (1/1)",
            carKey = "bugatti_tourbillon"
        ),
        AuctionItem(
            id = "auc_stradivari_violin",
            name = "Коллекционная скрипка Stradivari 1715 (1/1)",
            startingBid = 12000000L,
            description = "Подлинный шедевр золотого периода мастера с безупречным провенансом.",
            category = "Антиквариат (1/1)",
            carKey = null
        ),
        AuctionItem(
            id = "auc_lunar_meteorite",
            name = "Лунный метеорит 'Selene Alpha' (1/1)",
            startingBid = 22000000L,
            description = "Крупный сертифицированный фрагмент лунной породы в музейном футляре.",
            category = "Реликвия (1/1)",
            carKey = null
        ),
        AuctionItem(
            id = "auc_patek_grandmaster",
            name = "Patek Philippe Grandmaster Chime 6300A (1/1)",
            startingBid = 31000000L,
            description = "Самые дорогие наручные часы в истории мировых аукционов с 20 усложнениями.",
            category = "Часы (1/1)",
            carKey = null
        ),
        AuctionItem(
            id = "auc_faberge_imperial",
            name = "Императорское Яйцо Фаберже 'Зимнее' (1/1)",
            startingBid = 38000000L,
            description = "Резной горный хрусталь с платиновыми снежинками и 1300 бриллиантами.",
            category = "Антиквариат (1/1)",
            carKey = null
        ),
        AuctionItem(
            id = "auc_pink_star_diamond",
            name = "Розовый Бриллиант 'Pink Star' 59.6ct (1/1)",
            startingBid = 65000000L,
            description = "Безупречный ярко-розовый камень высшей категории чистоты IF.",
            category = "Реликвия (1/1)",
            carKey = null
        ),
        AuctionItem(
            id = "auc_jacob_billionaire",
            name = "Jacob & Co. Billionaire Ashoka (1/1)",
            startingBid = 24000000L,
            description = "Ювелирный турбийон, инкрустированный 260 каратами редких изумрудных бриллиантов.",
            category = "Часы (1/1)",
            carKey = null
        )
    )
}

data class AuctionItem(
    val id: String,
    val name: String,
    val startingBid: Long,
    val description: String,
    val category: String,
    val carKey: String?
)

data class JobModel(
    val key: String,
    val name: String,
    val description: String,
    val minLevel: Int,
    val basePay: Long,
    val xpReward: Int,
    val cooldownSeconds: Int,
    val licenseRequired: String? = null
)

data class FactionModel(
    val key: String,
    val name: String,
    val tag: String,
    val description: String,
    val minLevel: Int,
    val joinPrice: Long
)

data class EnergyBoostItem(
    val key: String,
    val name: String,
    val emoji: String,
    val price: Long,
    val energyAmount: Int,
    val fillToMax: Boolean = false,
    val allowOvercharge: Boolean = false,
    val badgeText: String,
    val description: String
)

object EnergyCatalog {
    val items = listOf(
        EnergyBoostItem(
            key = "espresso",
            name = "Двойной Эспрессо",
            emoji = "☕",
            price = 500L,
            energyAmount = 25,
            badgeText = "+25 ⚡",
            description = "Быстрый утренний заряд бодрости перед сменой."
        ),
        EnergyBoostItem(
            key = "energy_drink",
            name = "Энергетик Nitro Volt",
            emoji = "🥤",
            price = 1_500L,
            energyAmount = 60,
            badgeText = "+60 ⚡",
            description = "Мощный тауриновый бустер для активных заработков."
        ),
        EnergyBoostItem(
            key = "steak_lunch",
            name = "Стейк Рибай из ресторана",
            emoji = "🥩",
            price = 4_000L,
            energyAmount = 120,
            badgeText = "+120 ⚡",
            description = "Плотный бизнес-ланч для затяжных карьерных контрактов."
        ),
        EnergyBoostItem(
            key = "vip_dinner",
            name = "VIP Деловой банкет",
            emoji = "🍱",
            price = 8_500L,
            energyAmount = 0,
            fillToMax = true,
            badgeText = "100% ⚡",
            description = "Полностью восстанавливает вашу шкалу энергии до максимума."
        ),
        EnergyBoostItem(
            key = "isotonic_pro",
            name = "Элитный Изотоник X-Pro",
            emoji = "⚡",
            price = 25_000L,
            energyAmount = 50,
            fillToMax = true,
            allowOvercharge = true,
            badgeText = "MAX +50 ⚡",
            description = "Заполняет энергию до максимума и даёт +50⚡ сверх лимита."
        )
    )
}

