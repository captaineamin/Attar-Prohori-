package com.example.soul

/**
 * Curated, bilingual (English & Bangla) core curriculum covering all 8 Unstoppable Soul tracks.
 * Admin can extend this catalog with additional Firestore-backed courses at any time.
 */
object SoulCatalogSeed {

    fun defaultCourses(): List<SoulCourseDoc> = listOf(
        SoulCourseDoc(
            id = "course_self_discipline",
            courseId = "course_self_discipline",
            domain = SoulDomain.FAILURE_COMEBACK.code,
            titleEn = "Self-Discipline & Self-Control Training",
            titleBn = "আত্মনিয়ন্ত্রণ ও শৃঙ্খলা প্রশিক্ষণ",
            summaryEn = "Rebuild consistency after setbacks using small daily anchors, focus blocks, and accountability.",
            summaryBn = "ব্যর্থতার পর ছোট ছোট দৈনিক অভ্যাসের মাধ্যমে আবার দৃঢ় আত্মনিয়ন্ত্রণ ও ধারাবাহিকতা গড়ে তুলুন।",
            level = "FOUNDATION",
            estimatedMinutes = 45,
            lessons = listOf(
                lesson("l1", "Reset Without Self-Blame", "নিজেকে দোষ না দিয়ে নতুন শুরু", "Failure is data, not identity. Map what failed separately from who you are.", "ব্যর্থতা একটি অভিজ্ঞতা, আপনার পরিচয় নয়। ভুলগুলো আলাদা করে লিখে নিন।", "Write 1 lesson learned from your latest setback and 1 tiny step for tomorrow.", "সর্বশেষ ব্যর্থতা থেকে ১টি শিক্ষা ও আগামীকালের ১টি ছোট কাজ লিখুন।", 10),
                lesson("l2", "The 20-Minute Anchor Habit", "২০ মিনিটের দৈনিক অ্যাংকর অভ্যাস", "Discipline grows from repeatable low-friction blocks started at the same hour daily.", "প্রতিদিন একই সময়ে ২০ মিনিটের ছোট কিন্তু স্থায়ী অভ্যাস আত্মবিশ্বাস ফেরায়।", "Schedule one distraction-free 20-minute focus block in SOLDIER today.", "আজ SOLDIER-এ ২০ মিনিটের একটি ফোকাস ব্লক চালু করুন।", 12),
                lesson("l3", "Guarding Your Energy & Triggers", "শক্তি ও মনোযোগের সুরক্ষা", "Design your environment so good choices require less willpower.", "পরিবেশ এমনভাবে সাজান যেন ভালো সিদ্ধান্ত নিতে কম কষ্ট হয়।", "Turn on App Block or Study Lock during your two weakest hours.", "দিনের যে ২ ঘণ্টা সবচেয়ে বেশি মনোযোগ ভাঙে তখন App Block চালু করুন।", 11),
                lesson("l4", "7-Day Comeback Commitment", "৭ দিনের ঘুরে দাঁড়ানোর প্রতিশ্রুতি", "Consistency beats intensity. Track completion rather than perfection.", "নিখুঁত হওয়ার চেয়ে প্রতিদিন চালিয়ে যাওয়াই বড় সাফল্য।", "Write a 7-day promise and review it each night before sleep.", "৭ দিনের একটি ছোট প্রতিশ্রুতি লিখে প্রতি রাতে মিলিয়ে নিন।", 12)
            )
        ),
        SoulCourseDoc(
            id = "course_emotional_resilience",
            courseId = "course_emotional_resilience",
            domain = SoulDomain.EMOTIONAL_RELATIONSHIP.code,
            titleEn = "Emotional Resilience & Recovery",
            titleBn = "মানসিক সহনশীলতা ও আবেগ পুনরুদ্ধার",
            summaryEn = "Process heartbreak, loneliness, and emotional pain with calm breathing, boundaries, and clarity.",
            summaryBn = "ভালোবাসায় বিচ্ছেদ, একাকিত্ব ও মানসিক কষ্ট শান্তভাবে মোকাবিলা করার কার্যকর অনুশীলন।",
            level = "FOUNDATION",
            estimatedMinutes = 50,
            lessons = listOf(
                lesson("l1", "Naming What Hurts", "কষ্টের নামকরণ ও গ্রহণ", "Unspoken emotions intensify. Putting words to grief lowers overwhelm.", "না-বলা কষ্ট মনের ভেতরে ভার বাড়ায়। অনুভূতি লিখে ফেললে চাপ কমে।", "Journal 5 honest lines about what feels heavy right now—privately.", "এখন যা ভারী লাগছে তা নিয়ে ব্যক্তিগত ডায়েরিতে ৫ লাইন লিখুন।", 12),
                lesson("l2", "Calm the Storm First", "প্রথমে মনকে শান্ত করা", "Before reacting or texting in anger/pain, pause with slow box breathing.", "রাগ বা কষ্টের মুহূর্তে তাৎক্ষণিক সিদ্ধান্ত না নিয়ে শ্বাস-প্রশ্বাসে বিরতি দিন।", "Practice 4-4-4-4 breathing for 2 minutes whenever waves of sadness hit.", "কষ্ট বা রাগ এলে ২ মিনিট ৪-৪-৪-৪ শ্বাস-প্রশ্বাস অনুশীলন করুন।", 10),
                lesson("l3", "Healthy Boundaries & Release", "স্বাস্থ্যকর সীমারেখা ও ছেড়ে দেওয়া", "Letting go of what harms your dignity opens space for healing and peace.", "যা আপনার আত্মমর্যাদা ও শান্তি নষ্ট করে তা থেকে সম্মানজনক দূরত্ব রাখা জরুরি।", "Mute one trigger account or conversation for 14 days.", "১৪ দিনের জন্য মানসিক চাপ বাড়ানো ১টি অ্যাকাউন্ট বা চ্যাট মিউট করুন।", 14),
                lesson("l4", "Rebuilding Safe Connection", "নিরাপদ সম্পর্ক ও সহায়তা গড়া", "You do not have to carry heavy pain alone—trusted mentors and family matter.", "একাকীত্ব সবসময় নিজে বহন করতে হয় না; বিশ্বস্ত মানুষ বা পরামর্শদাতার সাহায্য নিন।", "Reach out to one trusted elder, friend, or verified counselor this week.", "এই সপ্তাহে ১ জন বিশ্বস্ত অভিভাবক, বন্ধু বা যাচাইকৃত পরামর্শদাতার সাথে কথা বলুন।", 14)
            )
        ),
        SoulCourseDoc(
            id = "course_addiction_recovery",
            courseId = "course_addiction_recovery",
            domain = SoulDomain.ADDICTION_RECOVERY.code,
            titleEn = "Addiction Recovery Education",
            titleBn = "পর্নোগ্রাফি ও আসক্তি মুক্তি শিক্ষা",
            summaryEn = "Confidential, shame-free recovery steps to rewire urges, eliminate triggers, and rebuild dignity.",
            summaryBn = "লজ্জা নয়, বাস্তব কৌশল ও গোপনীয়তার সাথে পর্নোগ্রাফি ও ক্ষতিকর অভ্যাস থেকে বেরিয়ে আসার পূর্ণ গাইড।",
            level = "PRACTICE",
            estimatedMinutes = 60,
            lessons = listOf(
                lesson("l1", "Understanding the Dopamine Loop", "ডোপামিন লুপ বোঝা", "Compulsive habits follow Trigger → Urge → Action → Regret. Breaking the trigger breaks the chain.", "আসক্তি চলে ট্রিগার → তাড়না → কাজ → অনুশোচনা চক্রে। ট্রিগার ভাঙলে চক্র ভাঙে।", "List your top 3 triggers (late night, boredom, isolation) and block one today.", "আপনার ৩টি প্রধান ট্রিগার (রাত জাগা, একাকিত্ব, অলসতা) লিখে আজ ১টি বন্ধ করুন।", 15),
                lesson("l2", "The 10-Minute Urge Surf", "১০ মিনিট তাড়না সামলানো", "Every urge peaks and falls like a wave. Changing location buys freedom.", "প্রতিটি তাড়না ঢেউয়ের মতো ওঠে ও নামে। স্থান পরিবর্তন করলে তা দ্রুত কমে।", "When an urge hits: leave your phone, splash cold water, walk for 5 minutes.", "তাড়না এলে ফোন রেখে ঠান্ডা পানি দিয়ে মুখ ধুয়ে ৫ মিনিট হাঁটুন।", 15),
                lesson("l3", "Digital Shield & Late-Night Curfew", "ডিজিটাল শিল্ড ও রাতের কারফিউ", "Willpower is weakest at midnight. Automated shields protect you when you are tired.", "রাতে ক্লান্ত অবস্থায় আত্মনিয়ন্ত্রণ দুর্বল থাকে—তখন অটো-শিল্ড আপনাকে রক্ষা করে।", "Enable SOLDIER Night Curfew, DNS Filter & Reels/Shorts Guard right now.", "এখনই Night Curfew, DNS ফিল্টার ও Reels/Shorts ব্লকার চালু করুন।", 15),
                lesson("l4", "Relapse Recovery Without Despair", "পিছলে গেলে হতাশ না হয়ে ফিরে আসা", "One slip does not erase progress. Seek forgiveness, analyze the leak, restart immediately.", "একবার পিছলে গেলে সব শেষ নয়। তওবা করে, ফাঁকফোকর বন্ধ করে সঙ্গে সঙ্গে আবার শুরু করুন।", "If struggling alone, submit a confidential anonymous request to a verified scholar.", "একা কষ্ট হলে গোপনীয়/অ্যানোনিমাস অপশন দিয়ে একজন যাচাইকৃত আলেমের পরামর্শ নিন।", 15)
            )
        ),
        SoulCourseDoc(
            id = "course_islamic_life_guidance",
            courseId = "course_islamic_life_guidance",
            domain = SoulDomain.SPIRITUAL_MORAL.code,
            titleEn = "Islamic Life Guidance",
            titleBn = "ইসলামী জীবন পরিচালনা ও আত্মশুদ্ধি",
            summaryEn = "Strengthen heart tranquility, Salah consistency, patience (Sabr), gratitude (Shukr), and moral character.",
            summaryBn = "অন্তরের প্রশান্তি, নামাজের ধারাবাহিকতা, সবর, শোকর ও সুন্দর নৈতিক চরিত্র গঠনের দিকনির্দেশনা।",
            level = "FOUNDATION",
            estimatedMinutes = 48,
            lessons = listOf(
                lesson("l1", "Protecting the Five Daily Anchors", "পাঁচ ওয়াক্ত নামাজের প্রশান্তি", "Salah anchors the day, calms anxiety, and teaches unshakeable self-control.", "নামাজ দিনের ছন্দ ঠিক রাখে, অস্থিরতা কমায় ও আত্মনিয়ন্ত্রণ শেখায়।", "Enable Prayer Silence & complete all five prayers on time for 3 days.", "৩ দিন সময়মতো ৫ ওয়াক্ত নামাজ পড়ার লক্ষ্য নিন এবং Prayer Silence চালু করুন।", 12),
                lesson("l2", "Tawbah & Mercy Over Despair", "হতাশার বিপরীতে রহমত ও তওবা", "No matter how heavy the past, sincere return restores peace and dignity.", "অতীত যত কঠিনই হোক, আন্তরিক প্রত্যাবর্তন মনে নতুন শান্তি ও সম্মান ফিরিয়ে আনে।", "Take 3 quiet minutes for istighfar and sincere dua after Maghrib.", "মাগরিবের পর ৩ মিনিট নীরবে ইস্তেগফার ও আন্তরিক দোয়া করুন।", 12),
                lesson("l3", "Sabr, Shukr & Emotional Balance", "সবর, শোকর ও মানসিক ভারসাম্য", "Patience in hardship paired with daily gratitude protects against hopelessness.", "কঠিন সময়ে সবর ও নিয়ামতের জন্য শোকর হতাশার বিরুদ্ধে ঢাল হিসেবে কাজ করে।", "Write 3 blessings you often overlook at the end of today.", "আজ দিনের শেষে প্রায়ই ভুলে যাওয়া ৩টি নিয়ামতের কথা লিখুন।", 12),
                lesson("l4", "Character in Private & Public", "গোপনে ও প্রকাশ্যে চরিত্র রক্ষা", "True strength is honoring your values when nobody else is watching.", "কেউ না দেখলেও নিজের নৈতিকতা ও ঈমান ধরে রাখাই প্রকৃত শক্তি।", "Choose one habit of honesty, kindness, or lowered gaze to practice this week.", "এই সপ্তাহে সততা, দয়া বা দৃষ্টি সংযমের একটি অভ্যাস বেছে নিন।", 12)
            )
        ),
        SoulCourseDoc(
            id = "course_confidence_growth",
            courseId = "course_confidence_growth",
            domain = SoulDomain.PERSONAL_GROWTH.code,
            titleEn = "Personal Development & Confidence Building",
            titleBn = "ব্যক্তিত্ব উন্নয়ন ও আত্মবিশ্বাস বৃদ্ধি",
            summaryEn = "Silence self-doubt with kept promises, clear communication, posture, and structured daily routines.",
            summaryBn = "নিজের দেওয়া কথা রক্ষা, সময় ব্যবস্থাপনা ও কার্যকর অভ্যাসের মাধ্যমে স্থায়ী আত্মবিশ্বাস গড়ুন।",
            level = "PRACTICE",
            estimatedMinutes = 44,
            lessons = listOf(
                lesson("l1", "Confidence Comes From Kept Promises", "প্রতিশ্রুতি রক্ষা থেকেই আত্মবিশ্বাস", "Every small promise you keep to yourself rebuilds inner self-trust.", "নিজের কাছে দেওয়া প্রতিটি ছোট প্রতিশ্রুতি রক্ষা করলে আত্মবিশ্বাস বাড়ে।", "Set 1 realistic promise for today and complete it before 9 PM.", "আজকের জন্য ১টি বাস্তবসম্মত কাজ ঠিক করে রাত ৯টার আগে শেষ করুন।", 10),
                lesson("l2", "Time Blocking & Priority Clarity", "সময় ব্যবস্থাপনা ও অগ্রাধিকার", "Replace busy scrolling with 3 clear daily MITs (Most Important Tasks).", "অপ্রয়োজনীয় স্ক্রলিং কমিয়ে প্রতিদিন ৩টি সবচেয়ে জরুরি কাজ ঠিক করুন।", "Write tomorrow's top 3 priorities tonight in 3 minutes.", "রাত ঘুমানোর আগে ৩ মিনিটে আগামীকালের শীর্ষ ৩টি কাজ লিখুন।", 12),
                lesson("l3", "Breaking Comparison Traps", "তুলনার ফাঁদ থেকে মুক্তি", "Measure yourself against who you were yesterday, not curated feeds.", "অন্যের সাজানো জীবনের সাথে নিজেকে তুলনা না করে গতকালের নিজের সাথে মাপুন।", "Take a 24-hour break from short-video feeds and notice your peace.", "২৪ ঘণ্টার জন্য শর্ট-ভিডিও ফিড বন্ধ রেখে মনের পরিবর্তন লক্ষ্য করুন।", 10),
                lesson("l4", "Speaking Clearly & Calmly", "শান্ত ও স্পষ্টভাবে কথা বলা", "Speak slower, listen attentively, and state needs respectfully.", "ধীরে কথা বলুন, মনোযোগ দিয়ে শুনুন ও সম্মানের সাথে নিজের মত প্রকাশ করুন।", "Practice one honest, respectful conversation today.", "আজ ১টি সৎ ও সম্মানজনক আলোচনা অনুশীলন করুন।", 12)
            )
        ),
        SoulCourseDoc(
            id = "course_halal_income",
            courseId = "course_halal_income",
            domain = SoulDomain.FINANCIAL_HALAL.code,
            titleEn = "Career Skills & Halal Income Education",
            titleBn = "কর্মদক্ষতা ও হালাল আয় শিক্ষা",
            summaryEn = "Move from financial stress to stability through ethical skills, budgeting, job prep, and honest enterprise.",
            summaryBn = "আর্থিক সংকট মোকাবিলায় হালাল দক্ষতা, বাজেট পরিকল্পনা, চাকরির প্রস্তুতি ও নৈতিক উদ্যোক্তা গাইড।",
            level = "PRACTICE",
            estimatedMinutes = 56,
            lessons = listOf(
                lesson("l1", "Honest Cashflow & Debt Map", "স্বচ্ছ আয়-ব্যয় ও ঋণের হিসাব", "Clarity lowers panic. List every income, expense, and obligation honestly.", "ভয় কমাতে সব আয়, ব্যয় ও ঋণের তালিকা স্বচ্ছভাবে লিখুন।", "Write your exact monthly needs vs. non-essential spending.", "মাসিক আবশ্যক খরচ ও অপ্রয়োজনীয় খরচের একটি সহজ তালিকা করুন।", 14),
                lesson("l2", "Choosing One Marketable Halal Skill", "একটি চাহিদাসম্পন্ন হালাল দক্ষতা বাছাই", "Depth beats scattering. Pick one skill aligned with ethics and real market demand.", "সবদিকে ছড়িয়ে না পড়ে নৈতিক ও চাহিদাসম্পন্ন ১টি দক্ষতায় গভীরভাবে শিখুন।", "Pick 1 skill (tech, design, teaching, trade, writing) and study 45 min daily.", "১টি হালাল দক্ষতা বেছে নিয়ে প্রতিদিন ৪৫ মিনিট অনুশীলন করুন।", 14),
                lesson("l3", "Job Readiness & Honest Portfolio", "চাকরির প্রস্তুতি ও বাস্তব কাজ", "Proof of work builds trust faster than degrees alone.", "শুধু সার্টিফিকেট নয়, বাস্তব কাজের নমুনা মানুষের আস্থা দ্রুত অর্জন করে।", "Create or polish 1 small sample project, CV update, or service offer.", "আজ আপনার সিভি, প্রোফাইল বা ১টি ছোট কাজের নমুনা আপডেট করুন।", 14),
                lesson("l4", "Barakah in Ethical Entrepreneurship", "নৈতিক ব্যবসা ও বরকতের নীতি", "Honesty, transparent pricing, fulfilling promises, and avoiding haram earn lasting barakah.", "সততা, ন্যায্য মূল্য, ওয়াদা রক্ষা ও হারাম বর্জন দীর্ঘস্থায়ী বরকত আনে।", "Define 1 ethical rule you will never compromise in your income.", "আয়ের ক্ষেত্রে কখনো ছাড় দেবেন না এমন ১টি নৈতিক নীতি লিখে রাখুন।", 14)
            )
        ),
        SoulCourseDoc(
            id = "course_family_relationship",
            courseId = "course_family_relationship",
            domain = SoulDomain.EMOTIONAL_RELATIONSHIP.code,
            titleEn = "Family & Relationship Guidance",
            titleBn = "পারিবারিক শান্তি ও সম্পর্ক পরিচালনা",
            summaryEn = "Heal family conflict, honor parents, communicate with empathy, and resolve tension constructively.",
            summaryBn = "পারিবারিক অশান্তি কমানো, মা-বাবার সাথে সুন্দর আচরণ ও সম্মানজনক যোগাযোগের কার্যকর শিক্ষা।",
            level = "PRACTICE",
            estimatedMinutes = 40,
            lessons = listOf(
                lesson("l1", "Listening Before Defending", "আগে শোনা, পরে উত্তর দেওয়া", "Most conflicts escalate because both sides want to win rather than understand.", "বোঝার বদলে জেতার চেষ্টা থেকেই বেশিরভাগ ঝগড়া বাড়ে।", "In your next disagreement, listen completely without interrupting.", "পরবর্তী আলোচনায় কথা না কেটে পুরোটা মনোযোগ দিয়ে শুনুন।", 10),
                lesson("l2", "Soft Speech With Parents & Family", "মা-বাবা ও পরিবারের সাথে নম্র ভাষা", "A calm tone defuses tension and brings warmth back home.", "নম্র ও শান্ত কণ্ঠস্বর ঘরের উত্তেজনা কমিয়ে ভালোবাসা ফিরিয়ে আনে।", "Offer one unasked act of service or kind sentence at home today.", "আজ ঘরে কাউকে একটি সদয় কথা বলুন বা স্বেচ্ছায় সাহায্য করুন।", 10),
                lesson("l3", "Setting Boundaries Respectfully", "সম্মানজনক সীমারেখা নির্ধারণ", "You can be firm about respect without turning cruel or hateful.", "কঠোর না হয়েও সম্মানের সাথে নিজের সীমারেখা পরিষ্কার রাখা যায়।", "Write one calm sentence expressing a boundary without blame.", "দোষারোপ ছাড়াই নিজের প্রয়োজন জানানোর ১টি শান্ত বাক্য লিখুন।", 10),
                lesson("l4", "Seeking Trusted Mediation Early", "প্রয়োজনে বিশ্বস্ত মধ্যস্থতাকারীর সহায়তা", "Unresolved conflict benefits from wise, verified local scholars or family counselors.", "জটিল পারিবারিক বিষয়ে অভিজ্ঞ ও যাচাইকৃত আলেম বা পরামর্শদাতার সহায়তা নিন।", "Bookmark local verified scholars in your union/district if needed.", "প্রয়োজনে আপনার ইউনিয়ন বা জেলার যাচাইকৃত আলেমের তালিকা দেখুন।", 10)
            )
        ),
        SoulCourseDoc(
            id = "course_purpose_discovery",
            courseId = "course_purpose_discovery",
            domain = SoulDomain.DEPRESSION_PURPOSE.code,
            titleEn = "Purpose Discovery & Life Planning",
            titleBn = "জীবনের উদ্দেশ্য ও ভবিষ্যৎ পরিকল্পনা",
            summaryEn = "Rediscover meaning, overcome hopelessness, build a 90-day roadmap, and connect with safe support when heavy.",
            summaryBn = "হতাশা ও উদ্দেশ্যহীনতা কাটিয়ে ৯০ দিনের জীবন পরিকল্পনা তৈরি ও প্রয়োজনে নিরাপদ পেশাদার সহায়তা গ্রহণ।",
            level = "MASTERY",
            estimatedMinutes = 52,
            lessons = listOf(
                lesson("l1", "When Life Feels Heavy", "যখন জীবন খুব ভারী মনে হয়", "Persistent hopelessness is a sign you deserve care—not weakness. Reaching out is courage.", "দীর্ঘমেয়াদি হতাশা দুর্বলতা নয়; এটি যত্ন ও সহায়তার প্রয়োজনের সংকেত। সাহায্য চাওয়াই সাহস।", "If feeling unsafe or severely depressed, contact a doctor or helpline immediately.", "খুব ভেঙে পড়লে বা অনিরাপদ বোধ করলে দ্রুত চিকিৎসক বা হেল্পলাইনে যোগাযোগ করুন।", 12),
                lesson("l2", "Finding Your Contribution", "নিজের শক্তি ও অবদান খুঁজে পাওয়া", "Purpose emerges where your strengths meet someone else's real need.", "আপনার সামর্থ্য যখন অন্যের কোনো উপকারে আসে, তখনই জীবনের অর্থ স্পষ্ট হয়।", "Write 2 things you care about and 2 ways you can help others.", "আপনার পছন্দের ২টি বিষয় ও অন্যকে সাহায্য করার ২টি উপায় লিখুন।", 12),
                lesson("l3", "Building a Simple 90-Day Map", "৯০ দিনের সহজ রোডম্যাপ", "Focus on three clear pillars: Faith & Mind, Skills & Work, Family & Health.", "৩টি মূল স্তম্ভে ফোকাস করুন: ঈমান ও মন, দক্ষতা ও কাজ, পরিবার ও স্বাস্থ্য।", "Write 1 achievable 90-day goal for each pillar.", "প্রতিটি স্তম্ভের জন্য ১টি করে অর্জনযোগ্য ৯০ দিনের লক্ষ্য লিখুন।", 14),
                lesson("l4", "Weekly Check-In & Mentorship", "সাপ্তাহিক পর্যালোচনা ও পরামর্শ", "Steady reflection turns hope into real progress over months.", "সাপ্তাহিক আত্মপর্যালোচনা আশাকে বাস্তব অগ্রগতিতে রূপান্তর করে।", "Review your progress every Friday and adjust calmly.", "প্রতি শুক্রবার নিজের অগ্রগতি শান্তভাবে পর্যালোচনা করুন।", 14)
            )
        )
    )

    private fun lesson(
        id: String,
        titleEn: String,
        titleBn: String,
        summaryEn: String,
        summaryBn: String,
        practiceEn: String,
        practiceBn: String,
        minutes: Int
    ): Map<String, Any> = mapOf(
        "lessonId" to id,
        "titleEn" to titleEn,
        "titleBn" to titleBn,
        "summaryEn" to summaryEn,
        "summaryBn" to summaryBn,
        "practiceEn" to practiceEn,
        "practiceBn" to practiceBn,
        "minutes" to minutes
    )
}
