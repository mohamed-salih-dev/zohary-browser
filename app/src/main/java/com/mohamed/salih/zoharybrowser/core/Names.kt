package com.mohamed.salih.zoharybrowser.core

/**
 * Arabic names for the teams, competitions and countries the sports screen shows.
 *
 * API-Football has no Arabic: I asked it for /teams/translations, /leagues/translations and
 * /players/translations and all three answer "endpoint does not exist". So the Arabic here is a
 * local map, Egyptian league first, then the competitions and clubs he is most likely to see.
 * Anything not in the map keeps its English name, so nothing is ever blank and nothing is wrong.
 * Player names are not translated: there is no source for them, and a machine translation of a
 * name is worse than the name.
 */
object Names {

    private val teams = mapOf(
        // ---- Egyptian Premier League (the list the API returns for the league, plus the clubs
        // that came up since) ----
        "Al Ahly" to "الأهلي", "Al Ahly SC" to "الأهلي", "Zamalek SC" to "الزمالك",
        "Zamalek" to "الزمالك", "Pyramids FC" to "بيراميدز", "Pyramids" to "بيراميدز",
        "Ismaily SC" to "الإسماعيلي", "Ismaily" to "الإسماعيلي", "AL Masry" to "المصري",
        "Al Masry" to "المصري", "Enppi" to "إنبي", "ENPPI" to "إنبي",
        "El Geish" to "طلائع الجيش", "Tala'ea El Gaish" to "طلائع الجيش",
        "Petrojet" to "بتروجت", "Smouha SC" to "سموحة", "Smouha" to "سموحة",
        "Al Ittihad" to "الاتحاد", "Ittihad Alexandria" to "الاتحاد السكندري",
        "El Gouna FC" to "الجونة", "El Gouna" to "الجونة",
        "Haras El Hodood" to "حرس الحدود", "Masr" to "مصر", "Ghazl El Mehalla" to "غزل المحلة",
        "Ceramica Cleopatra" to "سيراميكا كليوباترا", "National Bank of Egypt" to "البنك الأهلي",
        "Pharco" to "فاركو", "Future FC" to "فيوتشر", "Modern Sport" to "مودرن سبورت",
        "Zed" to "زد", "ZED FC" to "زد", "Baladiyat El Mahalla" to "بلدية المحلة",
        "Aswan" to "أسوان", "Dakhleya" to "الداخلية", "Wadi Degla" to "وادي دجلة",
        "El Entag El Harby" to "الإنتاج الحربي", "Al Mokawloon" to "المقاولون العرب",
        "Olympic Club" to "الأولمبي", "Suez" to "السويس", "Tanta" to "طنطا",
        // ---- England ----
        "Arsenal" to "أرسنال", "Aston Villa" to "أستون فيلا", "Bournemouth" to "بورنموث",
        "Brentford" to "برينتفورد", "Brighton" to "برايتون", "Chelsea" to "تشيلسي",
        "Crystal Palace" to "كريستال بالاس", "Everton" to "إيفرتون", "Fulham" to "فولهام",
        "Ipswich" to "إبسويتش", "Leicester" to "ليستر سيتي", "Liverpool" to "ليفربول",
        "Manchester City" to "مانشستر سيتي", "Manchester United" to "مانشستر يونايتد",
        "Newcastle" to "نيوكاسل", "Nottingham Forest" to "نوتنجهام فورست",
        "Southampton" to "ساوثهامبتون", "Tottenham" to "توتنهام", "West Ham" to "وست هام",
        "Wolves" to "وولفرهامبتون", "Leeds" to "ليدز يونايتد", "Burnley" to "بيرنلي",
        "Sunderland" to "سندرلاند", "Sheffield United" to "شيفيلد يونايتد",
        "Norwich" to "نورويتش سيتي", "Watford" to "واتفورد", "Middlesbrough" to "ميدلسبره",
        // ---- Spain ----
        "Real Madrid" to "ريال مدريد", "Barcelona" to "برشلونة", "Atletico Madrid" to "أتلتيكو مدريد",
        "Sevilla" to "إشبيلية", "Valencia" to "فالنسيا", "Villarreal" to "فياريال",
        "Real Sociedad" to "ريال سوسيداد", "Athletic Club" to "أتلتيك بيلباو", "Betis" to "بيتيس",
        "Celta" to "سيلتا فيجو", "Girona" to "خيرونا", "Mallorca" to "مايوركا",
        "Osasuna" to "أوساسونا", "Getafe" to "خيتافي", "Rayo Vallecano" to "رايو فاييكانو",
        "Alaves" to "ألافيس", "Espanyol" to "إسبانيول", "Las Palmas" to "لاس بالماس",
        "Leganes" to "ليجانيس", "Valladolid" to "بلد الوليد",
        // ---- Italy ----
        "Inter" to "إنتر", "Milan" to "ميلان", "Juventus" to "يوفنتوس", "Napoli" to "نابولي",
        "Roma" to "روما", "Lazio" to "لاتسيو", "Atalanta" to "أتالانتا", "Fiorentina" to "فيورنتينا",
        "Bologna" to "بولونيا", "Torino" to "تورينو", "Udinese" to "أودينيزي", "Genoa" to "جنوى",
        "Empoli" to "إمبولي", "Verona" to "فيرونا", "Cagliari" to "كالياري", "Lecce" to "ليتشي",
        "Parma" to "بارما", "Como" to "كومو", "Venezia" to "فينيسيا", "Monza" to "مونزا",
        // ---- Germany ----
        "Bayern München" to "بايرن ميونخ", "Borussia Dortmund" to "بوروسيا دورتموند",
        "RB Leipzig" to "لايبزيج", "Bayer Leverkusen" to "باير ليفركوزن",
        "Eintracht Frankfurt" to "آينتراخت فرانكفورت", "Stuttgart" to "شتوتجارت",
        "Wolfsburg" to "فولفسبورج", "Freiburg" to "فرايبورج", "Hoffenheim" to "هوفنهايم",
        "Werder Bremen" to "فيردر بريمن", "Mainz" to "ماينز", "Augsburg" to "أوجسبورج",
        "Union Berlin" to "يونيون برلين", "Borussia Mönchengladbach" to "بوروسيا مونشنغلادباخ",
        "Bochum" to "بوخوم", "Heidenheim" to "هايدنهايم", "St. Pauli" to "سان باولي",
        "Holstein Kiel" to "هولشتاين كيل",
        // ---- France ----
        "Paris Saint Germain" to "باريس سان جيرمان", "Marseille" to "مارسيليا", "Lyon" to "ليون",
        "Monaco" to "موناكو", "Lille" to "ليل", "Nice" to "نيس", "Lens" to "لانس", "Rennes" to "رين",
        "Strasbourg" to "ستراسبورج", "Nantes" to "نانت", "Toulouse" to "تولوز", "Reims" to "ريميس",
        "Montpellier" to "مونبلييه", "Brest" to "بريست", "Le Havre" to "لوهافر",
        "Auxerre" to "أوكسير", "Angers" to "أنجيه", "Saint-Etienne" to "سان إتيان",
        // ---- elsewhere ----
        "Benfica" to "بنفيكا", "Porto" to "بورتو", "Sporting CP" to "سبورتينج لشبونة",
        "Ajax" to "أياكس", "PSV" to "بي إس في", "Feyenoord" to "فينورد",
        "Galatasaray" to "جالاتاسراي", "Fenerbahçe" to "فنربخشة", "Besiktas" to "بشكتاش",
        "Al Hilal" to "الهلال", "Al Nassr" to "النصر", "Al Ahli" to "الأهلي السعودي",
        "Al Shabab" to "الشباب", "Al Ettifaq" to "الاتفاق", "Al Taawoun" to "التعاون",
        "Wydad Casablanca" to "الوداد", "Raja Casablanca" to "الرجاء", "Al Ahly Tripoli" to "الأهلي طرابلس",
        "Coventry" to "كوفنتري", "West Brom" to "وست بروميتش", "Hull City" to "هال سيتي",
        "Millwall" to "ميلوول", "Blackburn" to "بلاكبيرن", "Bristol City" to "بريستول سيتي",
        "Stoke" to "ستوك سيتي", "Swansea" to "سوانزي", "Cardiff" to "كارديف سيتي", "Preston" to "بريستون",
        "QPR" to "كوينز بارك رينجرز", "Sheffield Wednesday" to "شيفيلد وينزداي", "Portsmouth" to "بورتسموث",
        "Derby" to "ديربي", "Luton" to "لوتون تاون", "Wrexham" to "ريكسهام", "Birmingham" to "برمنغهام",
        "Bolton" to "بولتون", "Charlton" to "تشارلتون", "Reading" to "ريدينج",
        "Oxford United" to "أوكسفورد يونايتد", "Athletic Bilbao" to "أتلتيك بلباو",
        "Celta Vigo" to "سيلتا فيجو", "Elche" to "إلتشي", "Levante" to "ليفانتي",
        "Racing Santander" to "راسينج سانتاندير", "Zaragoza" to "ريال سرقسطة",
        "Deportivo La Coruna" to "ديبورتيفو لاكورونيا", "Sporting Gijon" to "سبورتنج خيخون",
        "Malaga" to "ملقا", "Granada" to "جرناطة", "Almeria" to "ألميريا", "Cadiz" to "قادش",
        "Eibar" to "إيبار", "Huesca" to "هويسكا", "Mirandes" to "ميرانديس", "Albacete" to "ألباسيتي",
        "Burgos" to "بورجوس", "Cordoba" to "قرطبة", "Eldense" to "إلدينس", "Ferrol" to "فيرول",
        "Oviedo" to "ريال أوفييدو", "Tenerife" to "تنريفي", "Castellon" to "كاستيون",
        "Cartagena" to "كارتاخينا", "Sassuolo" to "ساسولو", "Salernitana" to "ساليرنيتانا",
        "Frosinone" to "فروزينوني", "Spezia" to "سبيزيا", "Bari" to "باري", "Brescia" to "بريشيا",
        "Cosenza" to "كوزنسا", "Juve Stabia" to "يوفي ستابيا", "Arezzo" to "أريتسو", "Ascoli" to "أسكولي",
        "Benevento" to "بينيفينتو", "Carrarese" to "كاراريزي", "Catanzaro" to "كاتانزارو",
        "Cesena" to "تشيزينا", "Cremonese" to "كريمونيزي", "Hellas Verona" to "هيلاس فيرونا",
        "Mantova" to "مانتوفا", "Modena" to "مودينا", "Padova" to "بادوفا", "Palermo" to "باليرمو",
        "Pisa" to "بيزا", "Sampdoria" to "سامبدوريا", "Sudtirol" to "سودتيرول", "Vicenza Virtus" to "فيتشنزا",
        "Virtus Entella" to "فيرتوس إنتيلا", "Bayern Munich" to "بايرن ميونخ", "Hamburg" to "هامبورج",
        "Schalke" to "شالكه", "Hertha" to "هيرتا برلين", "Koln" to "كولونيا", "Dusseldorf" to "دوسلدورف",
        "Nurnberg" to "نورمبرج", "Hannover" to "هانوفر", "Paderborn" to "بادربورن", "Karlsruher" to "كارلسروه",
        "Magdeburg" to "ماجديبورج", "Darmstadt" to "دارمشتات", "Elversberg" to "إلفرسبيرج",
        "Greuther Furth" to "جرويتر فورت", "Braunschweig" to "براونشفايغ", "Regensburg" to "ريجينسبورج",
        "Ulm" to "أولم", "Munster" to "مونستر", "Bielefeld" to "أرمينيا بيليفيلد", "Aue" to "أويه",
        "PSG" to "باريس سان جيرمان", "Lorient" to "لوريان", "Metz" to "ميتز", "Clermont" to "كليرمون",
        "Caen" to "كان", "Guingamp" to "جانجان", "Grenoble" to "جرينوبل", "Bastia" to "باستيا",
        "Ajaccio" to "أجاكسيو", "Amiens" to "أميان", "Laval" to "لافال", "Dunkerque" to "دونكيرك",
        "Annecy" to "أنسي", "Rodez" to "رودز", "Pau" to "بو", "Red Star" to "النجم الأحمر", "Troyes" to "تروا",
        "Martigues" to "مارتيج", "Paris FC" to "باريس إف سي", "Le Mans" to "لومان", "Boulogne" to "بولوني",
        "Valenciennes" to "فالنسيان", "Al Ittihad Jeddah" to "الاتحاد جدة", "Al Fateh" to "الفتح",
        "Al Fayha" to "الفيحاء", "Al Khaleej" to "الخليج", "Al Riyadh" to "الرياض", "Al Wehda" to "الوحدة",
        "Al Okhdood" to "الأخدود", "Al Raed" to "الرائد", "Al Ta'ee" to "الطائي", "Damac" to "ضمك",
        "Al Kholood" to "الخلود", "Al Qadsiah" to "القادسية", "Al Orobah" to "العروبة",
        "Al Najoom" to "النجوم", "Al Hazem" to "الحزم", "Al Adalah" to "العدالة", "Al Batin" to "الباطن",
        "Al Jabalain" to "الجبيل", "Al Faisaly" to "الفيصلي", "Najran" to "نجران", "Al Hada" to "الهدا",
        "Al Qous" to "القوس", "Al Ain" to "العين", "Al Wasl" to "الوصل", "Shabab Al Ahli" to "شباب الأهلي",
        "Al Jazira" to "الجزيرة", "Al Nasr" to "النصر", "Sharjah" to "الشارقة", "Baniyas" to "بني ياس",
        "Al Ittihad Kalba" to "اتحاد كلباء", "Khor Fakkan" to "خورفكان", "Ajman" to "عجمان",
        "Emirates Club" to "الإمارات", "Al Bataeh" to "البطائح", "Dibba Al Hisn" to "دبا الحصن",
        "Hatta" to "حتا", "Al Urooba" to "العروبة", "Dibba Al-Fujairah" to "دبا الفجيرة",
        "Al Fujairah SC" to "الفجيرة", "Al Dhafra" to "الظفرة", "Dubai City" to "دبي سيتي",
        "Gulf United" to "جلف يونايتد", "Al Sadd" to "السد", "Al Duhail" to "الدحيل", "Al Rayyan" to "الريان",
        "Al Gharafa" to "الغرافة", "Al Arabi" to "العربي", "Qatar SC" to "قطر", "Al Wakrah" to "الوكرة",
        "Umm Salal" to "أم صلال", "Al Ahli Doha" to "الأهلي القطري", "Al Shamal" to "الشمال",
        "Al Khor" to "الخور", "Al Shahaniya" to "الشحانية", "Al Sailiya" to "السيلية",
        "Muaither SC" to "معيذر", "Al Markhiya" to "المرخية", "Al Kharaitiyat" to "الخريطيات",
        "Wydad AC" to "الوداد", "FAR Rabat" to "الجيش الملكي", "Renaissance Berkane" to "نهضة بركان",
        "Hassania Agadir" to "حسنية أكادير", "Difaa EL Jadida" to "الدفاع الجديدي",
        "Ittihad Tanger" to "اتحاد طنجة", "Maghreb Tetouan" to "المغرب التطواني",
        "Olympique Safi" to "أولمبيك أسفي", "Chabab Mohammédia" to "شباب المحمدية",
        "FUS Rabat" to "الفتح الرباطي", "MC Oujda" to "المولودية الوجدية",
        "Ittihad Khemisset" to "اتحاد الخميسات", "Olympique Khouribga" to "أولمبيك خريبكة",
        "Amal Tiznit" to "أمل تزنيت", "Widad Témara" to "وداد تمارة", "COD Meknes" to "الكود المكناسي",
        "Union Touarga" to "اتحاد تواركة", "JS Soualem" to "شباب السوالم",
        "Chabab Ben Guerir" to "شباب بنجرير", "Stade Marocain" to "الملعب المغربي", "Wydad Fès" to "وداد فاس",
        "Olympique Dcheïra" to "أولمبيك الدشيرة", "El Massira" to "المسيرة", "Esperance" to "الترجي",
        "CS Sfaxien" to "الصفاقسي", "Club Africain" to "النادي الإفريقي", "ES Sahel" to "النجم الساحلي",
        "US Monastirienne" to "الاتحاد المنستيري", "Olympique Béja" to "أولمبيك باجة",
        "ES Metlaoui" to "نجم المتلوي", "ES Zarzis" to "نجم جرجيس", "CS Hammam-Lif" to "حمام الأنف",
        "Stade Tunisien" to "الملعب التونسي", "US Ben Guerdane" to "بنقردان", "AS Soliman" to "سليمان",
        "JS Kairouan" to "جمعية القيروان", "CA Bizertin" to "بنزرت", "CR Belouizdad" to "شباب بلوزداد",
        "MC Alger" to "مولودية الجزائر", "USM Alger" to "اتحاد الجزائر", "JS Kabylie" to "شبيبة القبائل",
        "ES Setif" to "وفاق سطيف", "CS Constantine" to "شباب قسنطينة", "MC Oran" to "مولودية وهران",
        "Paradou" to "بارادو", "USM Khenchela" to "اتحاد خنشلة", "JS Saoura" to "شبيبة الساورة",
        "ASO Chlef" to "أولمبيك الشلف", "MC El Bayadh" to "مولودية البيض", "Olympique Akbou" to "أولمبيك أقبو",
        "US Biskra" to "اتحاد بسكرة", "NA Hussein Dey" to "نصر حسين داي", "Fenerbahce" to "فنربخشة",
        "Trabzonspor" to "طرابزون سبور", "Basaksehir" to "باشاك شهير", "Antalyaspor" to "أنطاليا سبور",
        "Konyaspor" to "قونية سبور", "Sivasspor" to "سيواس سبور", "Kayserispor" to "قايسري سبور",
        "Alanyaspor" to "ألانيا سبور", "Rizespor" to "ريزا سبور", "Gaziantep" to "غازي عنتاب",
        "Kasimpasa" to "قاسم باشا", "Samsunspor" to "سامسون سبور", "Eyupspor" to "أيوب سبور",
        "Bodrum" to "بودروم", "Hatayspor" to "هاتاي سبور", "Adana Demirspor" to "أضنة دمير سبور",
        "Goztepe" to "جوزتبه", "Istanbulspor" to "إستانبول سبور", "Ankaragucu" to "أنقرة غوجو",
        "Karagumruk" to "قره غمرك", "Pendikspor" to "بندك سبور", "Bursaspor" to "بورصة سبور",
        "Braga" to "براجا", "Vitoria Guimaraes" to "فيتوريا جيماريش", "Boavista" to "بوافيستا",
        "Famalicao" to "فاماليكاو", "Gil Vicente" to "جيل فيسنتي", "Moreirense" to "موريرينزي",
        "Estoril" to "إستوريل", "Arouca" to "أروكا", "Rio Ave" to "ريو أفي", "Casa Pia" to "كازا بيا",
        "Santa Clara" to "سانتا كلارا", "Estrela" to "إستريلا", "Nacional" to "ناسيونال", "AVS" to "أفس",
        "Farense" to "فارينزي", "Portimonense" to "بورتيمونينزي", "Chaves" to "شافيز",
        "Academica" to "أكاديميكا", "Torreense" to "توريينزي", "Felgueiras 1932" to "فيلجيراس",
        "Leixoes" to "ليشويش", "Penafiel" to "بينافييل", "Alverca" to "ألفيركا",
        "Oliveirense" to "أوليفيرينزي", "Tondela" to "تونديلا", "Pacos Ferreira" to "باكوس فيريرا",
        "Maritimo" to "ماريتيمو", "AZ Alkmaar" to "ألكمار", "Twente" to "توينتي", "Utrecht" to "أوتريخت",
        "Sparta Rotterdam" to "سبارتا روتردام", "Go Ahead Eagles" to "غو أهيد إيغلز", "NEC" to "إن إي سي",
        "Heerenveen" to "هيرينفين", "Fortuna Sittard" to "فورتونا سيتارد", "Groningen" to "خرونينجن",
        "Zwolle" to "زفوله", "Heracles" to "هيراكليس", "Almere City" to "ألميري سيتي",
        "Willem II" to "فيليم الثاني", "RKC Waalwijk" to "فالفايك", "NAC Breda" to "ناك بريدا",
        "Cambuur" to "كامبور", "Excelsior" to "إكسلسيور", "Volendam" to "فولندام", "Vitesse" to "فيتيسي",
        "Club Brugge" to "كلوب بروج", "Anderlecht" to "أندرلخت", "Genk" to "جينك", "Gent" to "خينت",
        "Antwerp" to "أنتويرب", "Standard Liege" to "ستاندرد لييج", "Cercle Brugge" to "سيركل بروج",
        "Union Saint-Gilloise" to "يونيون سان جيلواز", "KV Mechelen" to "مكلين",
        "St. Truiden" to "سينت ترويدن", "Westerlo" to "فيسترلو", "Charleroi" to "شارلروا",
        "Kortrijk" to "كورتريك", "OH Leuven" to "أو إتش لوفين", "Beerschot" to "بيرشوت", "Dender" to "دندر",
        "Zulte Waregem" to "زولتي فاريجيم", "Lommel United" to "لوميل", "Celtic" to "سلتيك",
        "Rangers" to "رينجرز", "Heart Of Midlothian" to "هارتس", "Hibernian" to "هيبرنيان",
        "Aberdeen" to "أبردين", "Dundee United" to "دندي يونايتد", "Motherwell" to "مذرويل",
        "Kilmarnock" to "كيلمارنوك", "St Mirren" to "سانت ميرين", "Ross County" to "روس كاونتي",
        "Dundee" to "دندي", "St Johnstone" to "سانت جونستون", "Olympiacos" to "أولمبياكوس",
        "Panathinaikos" to "باناثينايكوس", "AEK Athens" to "أيك أثينا", "PAOK" to "باوك", "Aris" to "أريس",
        "Panetolikos" to "بانيتوليكوس", "OFI" to "أوفي", "Atromitos" to "أتروميتوس",
        "Asteras Tripolis" to "أستيراس تريبوليس", "Lamia" to "لاميا", "Volos" to "فولوس",
        "Panserraikos" to "بانسيرايكوس", "Levadiakos" to "ليفادياكوس", "Kallithea" to "كاليذيا",
        "Al Wehdat" to "الوحدات", "Al Kuwait" to "الكويت", "Qadsia" to "القادسية الكويتي",
        "Al Salmiya" to "السالمية", "Al Shorta" to "الشرطة", "Al Zawraa" to "الزوراء",
        "Al Quwa Al Jawiya" to "القوة الجوية", "Erbil" to "أربيل", "Al Talaba" to "الطلبة",
        "Al Naft" to "النفط", "Al Karama" to "الكرامة", "Horriya" to "الحرية", "Tishreen" to "تشرين",
        "Al Hidd" to "الحد", "Muharraq" to "المحرق", "Khalidiya" to "الخالدية", "Sitra" to "سترة",
        "Gamba Osaka" to "غامبا أوساكا", "Kashima" to "كاشيما أنتلرز", "Kashiwa Reysol" to "كاشيوا ريسول",
        "Yokohama FC" to "يوكوهاما", "Adelaide United" to "أديلايد يونايتد", "Auckland" to "أوكلاند",
        "Central Coast Mariners" to "سنترال كوست مارينرز", "Melbourne City" to "ملبورن سيتي",
        "Sydney FC" to "سيدني إف سي", "Adelaide United W" to "أديلايد يونايتد للسيدات",
        "Central Coast Mariners W" to "سنترال كوست مارينرز للسيدات",
        "Melbourne City W" to "ملبورن سيتي للسيدات", "Sydney FC W" to "سيدني إف سي للسيدات",
        "TP Mazembe" to "تي بي مازيمبي", "ASEC Mimosas" to "أسيك ميموزا", "AS Kigali" to "إيه إس كيغالي",
        "Rayon Sports" to "رايون سبورتس", "Al Merreikh" to "المريخ", "ZESCO United" to "زيسكو يونايتد",
        "Zanaco" to "زاناكو", "Hearts of Oak" to "هارتس أوف أوك", "Ashanti Gold" to "أشانتي جولد",
        "Medeama" to "ميديما", "Hapoel Tel Aviv" to "هبوعيل تل أبيب", "Maccabi Tel Aviv" to "مكابي تل أبيب",
        "PSIM Yogyakarta" to "بسيم يوجياكرتا", "Persib Bandung" to "برسيب باندونج",
        "Persik Kediri" to "برسيك كيديري", "Bhayangkara FC" to "بايانغكارا",
        "BG Pathum United" to "بي جي باثوم", "Chonburi FC" to "تشونبوري", "Ratchaburi" to "راتشابوري",
        "Sukhothai FC" to "سوخوثاي", "Khon Kaen United" to "خون كاين يونايتد",
        "Nakhon Ratchasima FC" to "ناخون راتشاسيما",
    
        "Al-Nassr" to "النصر", "Al-Wasl FC" to "الوصل", "Al-Hilal" to "الهلال",
        "Al-Ittihad" to "الاتحاد", "Al-Ahli" to "الأهلي", "Al-Shabab" to "الشباب",
    )

    private val competitions = mapOf(
        "Premier League" to "الدوري الممتاز",
        "Championship" to "دوري الدرجة الأولى",
        "La Liga" to "الدوري الإسباني",
        "Segunda División" to "دوري الدرجة الثانية الإسباني",
        "Serie A" to "الدوري الإيطالي",
        "Serie B" to "دوري الدرجة الثانية الإيطالي",
        "Bundesliga" to "الدوري الألماني",
        "2. Bundesliga" to "دوري الدرجة الثانية الألماني",
        "Ligue 1" to "الدوري الفرنسي",
        "Ligue 2" to "دوري الدرجة الثانية الفرنسي",
        "Primeira Liga" to "الدوري البرتغالي",
        "Eredivisie" to "الدوري الهولندي",
        "UEFA Champions League" to "دوري أبطال أوروبا",
        "UEFA Europa League" to "الدوري الأوروبي",
        "UEFA Conference League" to "دوري المؤتمر الأوروبي",
        "Super Cup" to "كأس السوبر",
        "Egypt Cup" to "كأس مصر",
        "League Cup" to "كأس الرابطة",
        "Saudi Pro League" to "الدوري السعودي",
        "UAE Pro League" to "الدوري الإماراتي",
        "World Cup" to "كأس العالم",
        "Euro Championship" to "كأس أوروبا",
        "Africa Cup of Nations" to "كأس الأمم الإفريقية",
        "CAF Champions League" to "دوري أبطال إفريقيا",
        "CAF Confederation Cup" to "كأس الكونفدرالية",
        "Friendlies" to "مباريات ودية",
        "Club Friendlies" to "مباريات ودية للأندية",
        "A-League" to "الدوري الأسترالي", "A-League Women" to "الدوري الأسترالي للسيدات",
        "Botola Pro" to "الدوري المغربي", "Botola 2" to "دوري الدرجة الثانية المغربي",
        "Jupiler Pro League" to "الدوري البلجيكي", "Segunda Liga" to "دوري الدرجة الثانية البرتغالي",
        "Super Lig" to "الدوري التركي", "Super League Greece" to "الدوري اليوناني",
        "AFC Champions League Elite" to "دوري أبطال آسيا للنخبة", "Emperor Cup" to "كأس الإمبراطور",
        "Thai League 1" to "الدوري التايلاندي", "Thai League 2" to "دوري الدرجة الثانية التايلاندي",
        "QSL Cup" to "كأس قطر", "Premier League U22" to "الدوري الممتاز تحت 22",
        "Division 2" to "دوري الدرجة الثانية", "Division 1" to "دوري الدرجة الأولى",
        "State Cup" to "كأس الدولة", "Premier Division" to "الدوري الممتاز", "Premiership" to "الدوري الممتاز",
        "Pro League" to "الدوري الاحترافي", "Liga 1" to "الدوري الإندونيسي", "Elite One" to "الدوري الممتاز",
        "Championnat National" to "الدوري الوطني", "National Soccer League" to "الدوري الوطني",
        "C-League" to "الدوري الكمبودي", "Division One League" to "دوري الدرجة الأولى",
        "Football League - Lowland League" to "دوري الدرجة الأولى الاسكتلندي",
        "FAW Championship" to "دوري ويلز", "Sudani Premier League" to "الدوري السوداني",
    
    )


    /** Leagues whose English name is used by more than one country: the country decides the name. */
    private val byCountry = mapOf(
        "Premier League|Egypt" to "الدوري المصري الممتاز",
        "Premier League|England" to "الدوري الإنجليزي الممتاز",
        "Pro League|Saudi-Arabia" to "الدوري السعودي",
        "Saudi Pro League|Saudi-Arabia" to "الدوري السعودي",
        "Premier League|Saudi-Arabia" to "الدوري السعودي",
        "LaLiga|Spain" to "الدوري الإسباني",
        "La Liga|Spain" to "الدوري الإسباني",
        "Primera Division|Spain" to "الدوري الإسباني",
        "Serie A|Italy" to "الدوري الإيطالي",
        "Bundesliga|Germany" to "الدوري الألماني",
        "Ligue 1|France" to "الدوري الفرنسي",
        "Ligue 1|Tunisia" to "الدوري التونسي",
        "Ligue 1|Congo" to "الدوري الكونغولي",
        "Ligue 1|Congo-DR" to "الدوري الكونغولي الديمقراطي",
        "Ligue 1|Ivory-Coast" to "الدوري الإيفواري",
        "Ligue 1|Senegal" to "الدوري السنغالي",
        "Premier League|Syria" to "الدوري السوري",
        "Premier League|Bahrain" to "الدوري البحريني",
        "Premier League|Ghana" to "الدوري الغاني",
        "Premier League|Ethiopia" to "الدوري الإثيوبي",
        "Championship|England" to "دوري البطولة الإنجليزي",
        "Championship|Northern-Ireland" to "دوري البطولة الأيرلندي الشمالي",
        "Premiership|Scotland" to "الدوري الاسكتلندي الممتاز",
        "Super League|Greece" to "الدوري اليوناني",
        "Super League|Zambia" to "الدوري الزامبي",
        "Super League|Malaysia" to "الدوري الماليزي",
        "Pro League|Trinidad-And-Tobago" to "الدوري الترينيدادي",
        "Premier Division|Antigua-And-Barbuda" to "الدوري الممتاز (أنتيغوا وبربودا)",
        "Division 1|United-Arab-Emirates" to "دوري الدرجة الأولى الإماراتي",
        "Division 2|Saudi-Arabia" to "دوري الدرجة الثانية السعودي",
        "Elite One|Cameroon" to "الدوري الكاميروني الممتاز",
        "National Soccer League|Rwanda" to "الدوري الرواندي",
        "Division One League|Ghana" to "دوري الدرجة الأولى الغاني",
        "Premier League U22|Hong-Kong" to "الدوري الممتاز تحت 22 (هونج كونج)",
        "Super Cup|Albania" to "كأس السوبر الألباني",
        "State Cup|Israel" to "كأس الدولة الإسرائيلي",
        "Super Cup|Egypt" to "كأس السوبر المصري",
        "Primera División|Costa-Rica" to "الدوري الكوستاريكي",
        "Primière Division|Mali" to "الدوري المالي",
        "Primera Division|Costa-Rica" to "الدوري الكوستاريكي",
        "AFC Champions League Elite|World" to "دوري أبطال آسيا للنخبة",
        "CAF Champions League|World" to "دوري أبطال أفريقيا"
    )

    /** How a country reads as an adjective, so "الدوري الإنجليزي الممتاز" counts as saying England. */
    private val adjectives = mapOf(
        "Egypt" to "مصري", "England" to "إنجليزي", "Spain" to "إسباني", "Italy" to "إيطالي",
        "Germany" to "ألماني", "France" to "فرنسي", "Saudi-Arabia" to "سعودي",
        "United-Arab-Emirates" to "إماراتي", "Qatar" to "قطري", "Morocco" to "مغربي",
        "Tunisia" to "تونسي", "Algeria" to "جزائري", "Turkey" to "تركي", "Portugal" to "برتغالي",
        "Netherlands" to "هولندي", "Belgium" to "بلجيكي", "Greece" to "يوناني", "Scotland" to "اسكتلندي",
        "Northern-Ireland" to "أيرلندي", "Wales" to "ويلزي", "Indonesia" to "إندونيسي",
        "Cambodia" to "كمبودي", "Sudan" to "سوداني", "Australia" to "أسترالي", "Japan" to "ياباني",
        "Thailand" to "تايلاندي", "Bahrain" to "بحريني", "Syria" to "سوري", "Ghana" to "غاني",
        "Ethiopia" to "إثيوبي", "Zambia" to "زامبي", "Malaysia" to "ماليزي", "Rwanda" to "رواندي",
        "Congo" to "كونغولي", "Congo-DR" to "كونغولي", "Ivory-Coast" to "إيفواري", "Senegal" to "سنغالي",
        "Cameroon" to "كاميروني", "Benin" to "بنيني", "Mali" to "مالي", "Israel" to "إسرائيلي",
        "Albania" to "ألباني", "Trinidad-And-Tobago" to "ترينيدادي", "Costa-Rica" to "كوستاريكي",
        "Antigua-And-Barbuda" to "أنتيغوا", "Hong-Kong" to "هونج كونج", "Kuwait" to "كويتي",
        "Jordan" to "أردني", "Iraq" to "عراقي", "Lebanon" to "لبناني", "Libya" to "ليبي"
    )

    private val countries = mapOf(
        "Egypt" to "مصر", "England" to "إنجلترا", "Spain" to "إسبانيا", "Italy" to "إيطاليا",
        "Germany" to "ألمانيا", "France" to "فرنسا", "Portugal" to "البرتغال",
        "Netherlands" to "هولندا", "Saudi-Arabia" to "السعودية", "United-Arab-Emirates" to "الإمارات",
        "Turkey" to "تركيا", "Brazil" to "البرازيل", "Argentina" to "الأرجنتين", "Morocco" to "المغرب",
        "Tunisia" to "تونس", "Algeria" to "الجزائر", "Qatar" to "قطر", "Scotland" to "اسكتلندا",
        "Belgium" to "بلجيكا", "Greece" to "اليونان", "Mexico" to "المكسيك", "USA" to "أمريكا",
        "Japan" to "اليابان", "South-Korea" to "كوريا الجنوبية", "Australia" to "أستراليا",
        "Ghana" to "غانا", "Cameroon" to "الكاميرون", "Thailand" to "تايلاند",
        "Costa-Rica" to "كوستاريكا", "Hong-Kong" to "هونج كونج", "World" to "العالم",
        "Africa" to "إفريقيا", "Europe" to "أوروبا", "Asia" to "آسيا", "Jordan" to "الأردن",
        "Kuwait" to "الكويت", "Bahrain" to "البحرين", "Oman" to "عمان", "Iraq" to "العراق",
        "Syria" to "سوريا", "Lebanon" to "لبنان", "Libya" to "ليبيا", "Sudan" to "السودان",
        "Cambodia" to "كمبوديا", "Benin" to "بنين", "Wales" to "ويلز", "Indonesia" to "إندونيسيا",
        "Congo" to "الكونغو", "Congo-DR" to "الكونغو الديمقراطية", "Ivory-Coast" to "ساحل العاج",
        "Senegal" to "السنغال", "Rwanda" to "رواندا", "Antigua-And-Barbuda" to "أنتيغوا وبربودا",
        "Ethiopia" to "إثيوبيا", "Mali" to "مالي", "Trinidad-And-Tobago" to "ترينيداد وتوباجو",
        "Israel" to "إسرائيل", "Albania" to "ألبانيا", "Malaysia" to "ماليزيا", "Zambia" to "زامبيا",
        "Northern-Ireland" to "أيرلندا الشمالية",
    
    )


    // ---- venues, then everything else by transliteration ----
    private val venues = mapOf(
        "Cairo International Stadium" to "استاد القاهرة الدولي",
        "Borg El Arab Stadium" to "استاد برج العرب",
        "30 June Air Defence Stadium" to "استاد الدفاع الجوي",
        "Al Salam Stadium" to "استاد السلام",
        "Alexandria Stadium" to "استاد الإسكندرية",
        "Old Trafford" to "أولد ترافورد",
        "Anfield" to "أنفيلد",
        "Etihad Stadium" to "ملعب الاتحاد",
        "Emirates Stadium" to "ملعب الإمارات",
        "Stamford Bridge" to "ستامفورد بريدج",
        "Tottenham Hotspur Stadium" to "ملعب توتنهام",
        "Villa Park" to "فيلا بارك",
        "London Stadium" to "ملعب لندن",
        "St. James' Park" to "سانت جيمس بارك",
        "Goodison Park" to "جوديسون بارك",
        "Santiago Bernabéu" to "سانتياغو برنابيو",
        "Camp Nou" to "كامب نو",
        "Metropolitano" to "المتروبوليتانو",
        "San Siro" to "سان سيرو",
        "Allianz Arena" to "أليانز أرينا",
        "Allianz Stadium" to "أليانز ستاديوم",
        "Parc des Princes" to "بارك دي برينس",
        "Signal Iduna Park" to "سيجنال إيدونا بارك",
        "Mestalla" to "ميستايا",
        "Stadio Olimpico" to "الملعب الأولمبي",
        "Wembley Stadium" to "ملعب ويمبلي",
        "King Abdullah Sports City" to "مدينة الملك عبدالله الرياضية",
        "Mrsool Park" to "ملعب مرسول بارك",
        "Jassim Bin Hamad Stadium" to "ملعب جاسم بن حمد",
        "Mohammed Bin Zayed Stadium" to "ملعب محمد بن زايد"
    )

    /** A stadium name in Arabic: the map first, then transliteration so nothing stays English. */
    fun venue(english: String): String = venues[english] ?: Translit.arabic(english)

    /** A city name in Arabic. */
    fun city(english: String): String = Translit.arabic(english)

    /** A player or coach name in Arabic letters. */
    fun player(english: String): String = Translit.arabic(english)

    fun team(english: String): String = teams[english] ?: Translit.arabic(english)

    fun country(english: String): String = countries[english] ?: Translit.arabic(english)

    /** "Premier League" in Egypt and in England are two different competitions. */
    fun competition(name: String, country: String): String {
        val ar = byCountry[name + "|" + country] ?: competitions[name] ?: Translit.arabic(name)
        // a continental competition has no country to add
        if (country.isBlank() || country == "World") return ar
        val c = countries[country] ?: Translit.arabic(country)
        // the rule: a competition is never shown without its country. If the Arabic name does not
        // already say the country (or its adjective), the country goes in brackets.
        val adj = adjectives[country]
        val says = ar.contains(c) || (adj != null && ar.contains(adj))
        return if (says) ar else ar + " (" + c + ")"
    }

    /** True when the team has an Arabic name here, used to report coverage honestly. */
    fun hasTeam(english: String): Boolean = teams.containsKey(english)
}
