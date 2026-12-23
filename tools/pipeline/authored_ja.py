"""Authored Japanese curated content and stories for v0.2.0.

The vocabulary, kanji metadata and example sentences come from the pinned
OpenJLPT source; strokes come from KanjiVG. The small kana-level word and
sentence sets and the nine advanced-level stories here were written for this
project as practice content. Every story is flagged unreviewed until a human
teacher signs off on it.
"""

from __future__ import annotations

from typing import Any

# Existing v0.1.0 kana characters keep their IDs, readings and meanings.
JA_KANA = [
    ("a-h", "あ", "a", "hiragana a"),
    ("i-h", "い", "i", "hiragana i"),
    ("u-h", "う", "u", "hiragana u"),
    ("e-h", "え", "e", "hiragana e"),
    ("o-h", "お", "o", "hiragana o"),
    ("a-k", "ア", "a", "katakana a"),
    ("i-k", "イ", "i", "katakana i"),
    ("u-k", "ウ", "u", "katakana u"),
    ("e-k", "エ", "e", "katakana e"),
    ("o-k", "オ", "o", "katakana o"),
]

# Existing v0.1.0 N5 kanji keep their IDs, levels, readings and meanings.
JA_N5 = [
    ("ichi", "一", "いち · ichi", "one"),
    ("ni", "二", "に · ni", "two"),
    ("san", "三", "さん · san", "three"),
    ("nichi", "日", "にち · nichi", "sun, day"),
    ("tsuki", "月", "つき · tsuki", "moon"),
    ("yama", "山", "やま · yama", "mountain"),
    ("kawa", "川", "かわ · kawa", "river"),
    ("kuchi", "口", "くち · kuchi", "mouth"),
    ("hito", "人", "ひと · hito", "person"),
    ("dai", "大", "だい · dai", "big"),
]

# Kana-level curated words. The readings use the same "kana · romaji" style as
# the rest of the pack. All ten texts are in OpenJLPT too, so the builder skips
# the duplicate OpenJLPT entries and keeps these curated IDs.
JA_KANA_WORDS = [
    ("asa", "ja-kana", "あさ", "あさ · asa", "morning"),
    ("ie", "ja-kana", "いえ", "いえ · ie", "house"),
    ("umi", "ja-kana", "うみ", "うみ · umi", "sea"),
    ("eki", "ja-kana", "えき", "えき · eki", "station"),
    ("okane", "ja-kana", "おかね", "おかね · okane", "money"),
    ("pan", "ja-kana", "パン", "パン · pan", "bread"),
    ("terebi", "ja-kana", "テレビ", "テレビ · terebi", "television"),
    ("kasa", "ja-kana", "かさ", "かさ · kasa", "umbrella"),
    ("sakana", "ja-kana", "さかな", "さかな · sakana", "fish"),
    ("neko", "ja-kana", "ねこ", "ねこ · neko", "cat"),
]

# Existing v0.1.0 curated words are preserved; their texts are skipped when
# merging OpenJLPT. 山川 and 三人 are not in OpenJLPT, so they stay curated only.
JA_WORDS = [
    ("ja-w-ichinichi", "ja-n5", "一日", "いちにち · ichinichi", "one day"),
    ("ja-w-otona", "ja-n5", "大人", "おとな · otona", "adult"),
    ("ja-w-yamakawa", "ja-n5", "山川", "やまかわ · yamakawa", "mountains and rivers"),
    ("ja-w-sannin", "ja-n5", "三人", "さんにん · sannin", "three people"),
]

JA_KANA_SENTENCES = [
    ("ja-s-kana-ohayou", "ja-kana", "おはよう。", "おはよう。 · ohayou.", "Good morning."),
    ("ja-s-kana-arigatou", "ja-kana", "ありがとう。", "ありがとう。 · arigatou.", "Thank you."),
    ("ja-s-kana-koreie", "ja-kana", "これはいえです。", "これはいえです。 · kore wa ie desu.", "This is a house."),
    ("ja-s-kana-umikirei", "ja-kana", "うみはきれいです。", "うみはきれいです。 · umi wa kirei desu.", "The sea is beautiful."),
    ("ja-s-kana-terebi", "ja-kana", "テレビをみます。", "テレビをみます。 · terebi o mimasu.", "I watch television."),
]

JA_SENTENCES = [
    ("ja-s-people", "ja-n5", "一人、二人、三人。", "ひとり、ふたり、さんにん。 · hitori, futari, sannin.", "One person, two people, three people."),
    ("ja-s-nature", "ja-n5", "山、川、口、人。", "やま、かわ、くち、ひと。 · yama, kawa, kuchi, hito.", "Mountain, river, mouth, person."),
]


def _story(
    story_id: str,
    level_id: str,
    title: str,
    title_reading: str,
    paragraphs: list[tuple[str, str, str]],
) -> dict[str, Any]:
    return {
        "id": story_id,
        "levelId": level_id,
        "title": title,
        "titleReading": title_reading,
        "paragraphs": [
            {"text": text, "reading": reading, "translation": translation}
            for text, reading, translation in paragraphs
        ],
        "reviewedBy": None,
        "reviewedOn": None,
    }


JA_STORIES = [
    # --- JLPT N3 -----------------------------------------------------------
    _story(
        "ja-st-asagohan", "ja-n3", "朝ごはん", "あさごはん",
        [
            (
                "毎朝、私は六時に起きます。朝ごはんはパンと魚とサラダです。",
                "まいあさ、わたしはろくじにおきます。あさごはんはパンとさかなとサラダです。",
                "Every morning, I get up at six. Breakfast is bread, fish, and salad.",
            ),
            (
                "母は台所でスープを作ります。とてもおいしいです。",
                "はははだいどころでスープをつくります。とてもおいしいです。",
                "My mother makes soup in the kitchen. It is very delicious.",
            ),
            (
                "食べたあとで、私は自分のテーブルをふきます。それから学校へ行きます。",
                "たべたあとで、わたしはじぶんのテーブルをふきます。それからがっこうへいきます。",
                "After eating, I wipe my own table. Then I go to school.",
            ),
        ],
    ),
    _story(
        "ja-st-shumatsu", "ja-n3", "週末の買い物", "しゅうまつのかいもの",
        [
            (
                "土曜日の午後、私は友達とスーパーへ行きました。",
                "どようびのごご、わたしはともだちとスーパーへいきました。",
                "On Saturday afternoon, I went to the supermarket with a friend.",
            ),
            (
                "店内はとても広くて、たくさんの人がいました。私たちはやさいと果物を買いました。",
                "てんないはとてもひろくて、たくさんのひとがいました。わたしたちはやさいとくだものをかいました。",
                "The store was very spacious, and there were many people. We bought vegetables and fruit.",
            ),
            (
                "重かったので、友達が半分持ってくれました。家に帰ってから、一緒に料理をしました。",
                "おもかったので、ともだちがはんぶんもってくれました。いえにかえってから、いっしょにりょうりをしました。",
                "Because it was heavy, my friend carried half for me. After returning home, we cooked together.",
            ),
        ],
    ),
    _story(
        "ja-st-amenohi", "ja-n3", "雨の日", "あめのひ",
        [
            (
                "朝から雨がふっていたので、私はかさを持って出かけました。",
                "あさからあめがふっていたので、わたしはかさをもってでかけました。",
                "Because it had been raining since morning, I went out with an umbrella.",
            ),
            (
                "駅に着いたとき、かぜが強くなりました。電車が遅れていました。",
                "えきについたとき、かぜがつよくなりました。でんしゃがおくれていました。",
                "When I arrived at the station, the wind became strong. The train was delayed.",
            ),
            (
                "電車の中で、私は本を読んで待ちました。雨の音を聞きながら、ゆっくり過ごしました。",
                "でんしゃのなかで、わたしはほんをよんでまちました。あめのおとをききながら、ゆっくりすごしました。",
                "Inside the train, I read a book while waiting. Listening to the sound of the rain, I spent the time slowly.",
            ),
        ],
    ),
    # --- JLPT N2 -----------------------------------------------------------
    _story(
        "ja-st-ryokou", "ja-n2", "旅行の計画", "りょこうのけいかく",
        [
            (
                "来月、家族と北海道へ旅行することになりました。",
                "らいげつ、かぞくとほっかいどうへりょこうすることになりました。",
                "Next month, it has been decided that I will travel to Hokkaido with my family.",
            ),
            (
                "私はガイドブックを読んで、行きたい場所を選びました。父はホテルを予約しました。",
                "わたしはガイドブックをよんで、いきたいばしょをえらびました。ちちはホテルをよやくしました。",
                "I read a guidebook and chose the places I want to visit. My father reserved the hotel.",
            ),
            (
                "母は「寒いので、あたたかい服を持って行きなさい」と言いました。私は荷物をまとめ始めました。",
                "ははは「さむいので、あたたかいふくをもっていきなさい」といいました。わたしはにもつをまとめはじめました。",
                "My mother said, \"It will be cold, so take warm clothes.\" I began to pack my luggage.",
            ),
        ],
    ),
    _story(
        "ja-st-kaigi", "ja-n2", "会議の準備", "かいぎのじゅんび",
        [
            (
                "明日の会議のために、今日は資料を準備しなければなりません。",
                "あしたのかいぎのために、きょうはしりょうをじゅんびしなければなりません。",
                "For tomorrow's meeting, I have to prepare the materials today.",
            ),
            (
                "友達と分担して、私は説明の部分を直すことにしました。",
                "ともだちとぶんたんして、わたしはせつめいのぶぶんをなおすことにしました。",
                "I split the work with a friend and decided to fix the explanation part.",
            ),
            (
                "準備が終わったら、みんなで内容を確認します。質問があれば、いつでも聞いてください。",
                "じゅんびがおわったら、みんなでないようをかくにんします。しつもんがあれば、いつでもきいてください。",
                "When preparations are done, we will check the contents together. If you have questions, please ask at any time.",
            ),
        ],
    ),
    _story(
        "ja-st-dokusho", "ja-n2", "読書の時間", "どくしょのじかん",
        [
            (
                "私は毎晩、寝る前に三十分だけ本を読みます。",
                "わたしはまいばん、ねるまえにさんじゅっぷんだけほんをよみます。",
                "Every night, I read a book for only thirty minutes before going to bed.",
            ),
            (
                "最近読んだ小説は、とても楽しい話でした。主人公が困難を乗り越えるのを見て、感動しました。",
                "さいきんよんだしょうせつは、とてもたのしいはなしでした。しゅじんこうがこんなんをのりこえるのをみて、かんどうしました。",
                "The novel I recently read was a very enjoyable story. I was moved to see the main character overcome difficulties.",
            ),
            (
                "本を読むと、知らない世界を知ることができます。だから、私は読書が好きです。",
                "ほんをよむと、しらないせかいをしることができます。だから、わたしはどくしょがすきです。",
                "Reading books lets me learn about unknown worlds. That is why I like reading.",
            ),
        ],
    ),
    # --- JLPT N1 -----------------------------------------------------------
    _story(
        "ja-st-kankyou", "ja-n1", "環境を守るために", "かんきょうをまもるために",
        [
            (
                "近年、地球の環境問題はますます深刻になっています。",
                "きんねん、ちきゅうのかんきょうもんだいはますますしんこくになっています。",
                "In recent years, global environmental problems have become increasingly serious.",
            ),
            (
                "工場や車が出す排気ガスは、空気を汚染し、気候にも影響を与えています。",
                "こうじょうやくるまがだすはいきガスは、くうきをおせんし、きこうにもえいきょうをあたえています。",
                "Exhaust gases emitted by factories and cars pollute the air and affect the climate as well.",
            ),
            (
                "私たちは電気や水を無駄にしないよう心がけ、資源を大切にしなければなりません。",
                "わたしたちはでんきやみずをむだにしないようこころがけ、しげんをたいせつにしなければなりません。",
                "We must be mindful not to waste electricity and water, and to value resources.",
            ),
            (
                "小さな行動でも、みんなが協力すれば、未来の地球を守ることができるでしょう。",
                "ちいさなどうこうでも、みんながきょうりょくすれば、みらいのちきゅうをまもることができるでしょう。",
                "Even small actions, if everyone cooperates, will surely protect the Earth of the future.",
            ),
        ],
    ),
    _story(
        "ja-st-gijutsu", "ja-n1", "技術と人間", "ぎじゅつとにんげん",
        [
            (
                "科学技術の進歩によって、私たちの生活は大きく変わりました。",
                "かがくぎじゅつのしんぽによって、わたしたちのせいかつはおおきくかわりました。",
                "Advances in science and technology have greatly changed our lives.",
            ),
            (
                "便利な道具が増える一方で、人と人の関係が薄くなったという指摘もあります。",
                "べんりなどうぐがふえるいっぽうで、ひととひとのかんけいがうすくなったというしてきもあります。",
                "While convenient tools increase, some point out that relationships between people have become weaker.",
            ),
            (
                "技術を正しく使うためには、私たち自身が考える力を育てることが必要です。",
                "ぎじゅつをただしくつかうためには、わたしたちじしんがかんがえるちからをそだてることがひつようです。",
                "In order to use technology correctly, it is necessary for us to develop our own ability to think.",
            ),
            (
                "道具に頼りすぎず、人間らしい判断を大切にしたいものです。",
                "どうぐにたよりすぎず、にんげんらしいはんだんをたいせつにしたいものです。",
                "We should not rely too much on tools, and should value human judgment.",
            ),
        ],
    ),
    _story(
        "ja-st-dentou", "ja-n1", "伝統を受け継ぐ", "でんとうをうけつぐ",
        [
            (
                "日本の伝統文化には、長い歴史と深い意味があります。",
                "にほんのでんとうぶんかには、ながいれきしとふかいみがあります。",
                "Traditional Japanese culture has a long history and deep meaning.",
            ),
            (
                "茶道や書道は、単に技術を学ぶだけでなく、心を落ち着かせる修行でもあります。",
                "さどうやしょどうは、たんにぎじゅつをまなぶだけでなく、こころをおちつかせるしゅぎょうでもあります。",
                "Tea ceremony and calligraphy are not merely learning techniques; they are also practices that calm the mind.",
            ),
            (
                "若い世代が関心を持ち続けるように、学校でも教える機会を増やすべきです。",
                "わかいせだいがかんしんをもちつづけるように、がっこうでもおしえるきかいをふやすべきです。",
                "So that younger generations continue to take an interest, opportunities to teach it at school should be increased.",
            ),
            (
                "伝統を守ることは、過去を閉じ込めることではなく、未来へつなぐことだと思います。",
                "でんとうをまもることは、かこをとじこめることではなく、みらいへつなぐことだおもいます。",
                "I believe preserving tradition is not about locking away the past, but about connecting it to the future.",
            ),
        ],
    ),
]
