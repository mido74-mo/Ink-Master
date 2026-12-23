"""Authored Mandarin practice additions for v0.2.0 (HSK 5-6, sentences, stories).

The vocabulary and single-character readings/glosses come from the pinned HSK /
Unihan sources; the sentences and stories here were written for this project as
practice content. All stories are flagged unreviewed until a human teacher signs
off on them.
"""

from __future__ import annotations

from typing import Any

# Additional curated Mandarin example sentences. Existing v0.1.0 sentences live in
# build_content.py and keep their original IDs and readings.
NEW_ZH_SENTENCES = [
    ("zh-s-zaoshang", "zh-hsk1", "早上好，我叫小明。", "zǎo shang hǎo, wǒ jiào Xiǎo Míng.", "Good morning, my name is Xiao Ming."),
    ("zh-s-xiexie", "zh-hsk1", "谢谢你，不客气。", "xiè xie nǐ, bù kè qi.", "Thank you. You're welcome."),
    ("zh-s-laoshi", "zh-hsk1", "老师，您好。", "lǎo shī, nín hǎo.", "Hello, teacher."),
    ("zh-s-zheshi", "zh-hsk1", "这是我的书。", "zhè shì wǒ de shū.", "This is my book."),
    ("zh-s-tamen", "zh-hsk1", "他们都是学生。", "tā men dōu shì xué sheng.", "They are all students."),
    ("zh-s-zuotian", "zh-hsk2", "昨天我去商店买东西。", "zuó tiān wǒ qù shāng diàn mǎi dōng xi.", "Yesterday I went to the store to buy things."),
    ("zh-s-gege", "zh-hsk2", "我哥哥喜欢喝茶。", "wǒ gē ge xǐ huan hē chá.", "My older brother likes drinking tea."),
    ("zh-s-tiyu", "zh-hsk2", "我们一起打篮球吧。", "wǒ men yī qǐ dǎ lán qiú ba.", "Let's play basketball together."),
    ("zh-s-yisheng", "zh-hsk2", "医生说我需要多休息。", "yī shēng shuō wǒ xū yào duō xiū xi.", "The doctor says I need to rest more."),
    ("zh-s-lvxing", "zh-hsk3", "暑假我想去南方旅行。", "shǔ jià wǒ xiǎng qù nán fāng lǚ xíng.", "I want to travel south during summer vacation."),
    ("zh-s-diannao", "zh-hsk3", "他用电脑写了一封信。", "tā yòng diàn nǎo xiě le yī fēng xìn.", "He wrote a letter on the computer."),
    ("zh-s-yundong", "zh-hsk3", "每天运动对身体很好。", "měi tiān yùn dòng duì shēn tǐ hěn hǎo.", "Exercising every day is good for your health."),
    ("zh-s-fangjian", "zh-hsk3", "房间里的灯还开着。", "fáng jiān lǐ de dēng hái kāi zhe.", "The light in the room is still on."),
    ("zh-s-jingji", "zh-hsk4", "随着经济发展，人们的生活越来越好。", "suí zhe jīng jì fā zhǎn, rén men de shēng huó yuè lái yuè hǎo.", "As the economy develops, people's lives are getting better and better."),
    ("zh-s-huanjing", "zh-hsk4", "我们应该保护环境，节约用水。", "wǒ men yīng gāi bǎo hù huán jìng, jié yuē yòng shuǐ.", "We should protect the environment and save water."),
    ("zh-s-jiaoliu", "zh-hsk4", "虽然我们认识不久，但是交流得很愉快。", "suī rán wǒ men rèn shi bù jiǔ, dàn shì jiāo liú de hěn yú kuài.", "Although we have not known each other long, we had a very pleasant conversation."),
    ("zh-s-kaoshi", "zh-hsk4", "只要认真复习，考试就不会太难。", "zhǐ yào rèn zhēn fù xí, kǎo shì jiù bù huì tài nán.", "As long as you review carefully, the exam will not be too difficult."),
    ("zh-s-lvyou", "zh-hsk4", "他一边工作，一边照顾家人，很辛苦。", "tā yī biān gōng zuò, yī biān zhào gu jiā rén, hěn xīn kǔ.", "He works while taking care of his family; it is very tiring."),
    ("zh-s-jihui", "zh-hsk4", "这次机会很难得，你一定要好好把握。", "zhè cì jī huì hěn nán dé, nǐ yī dìng yào hǎo hǎo bǎ wò.", "This opportunity is rare; you must make the most of it."),
    ("zh-s-chengshi", "zh-hsk5", "这座城市的夜景非常美丽，吸引了很多游客。", "zhè zuò chéng shì de yè jǐng fēi cháng měi lì, xī yǐn le hěn duō yóu kè.", "The night view of this city is very beautiful and attracts many tourists."),
    ("zh-s-jiankang", "zh-hsk5", "为了保持健康，他每天坚持早起锻炼身体。", "wèi le bǎo chí jiàn kāng, tā měi tiān jiān chí zǎo qǐ duàn liàn shēn tǐ.", "To stay healthy, he insists on getting up early every day to exercise."),
    ("zh-s-jiaoyu", "zh-hsk5", "教育不仅关系到个人的前途，也影响着社会的发展。", "jiào yù bù jǐn guān xì dào gè rén de qián tú, yě yǐng xiǎng zhe shè huì de fā zhǎn.", "Education not only concerns an individual's future but also affects the development of society."),
    ("zh-s-keji", "zh-hsk5", "科学技术的进步给我们的生活带来了巨大的变化。", "kē xué jì shù de jìn bù gěi wǒ men de shēng huó dài lái le jù dà de biàn huà.", "Advances in science and technology have brought great changes to our lives."),
    ("zh-s-wenhua", "zh-hsk5", "中国传统文化历史悠久，值得我们认真研究。", "Zhōng guó chuán tǒng wén huà lì shǐ yōu jiǔ, zhí dé wǒ men rèn zhēn yán jiū.", "Traditional Chinese culture has a long history and is worthy of careful study."),
    ("zh-s-tiaozhan", "zh-hsk5", "面对困难时，我们应该保持冷静，积极寻找解决办法。", "miàn duì kùn nan shí, wǒ men yīng gāi bǎo chí lěng jìng, jī jí xún zhǎo jiě jué bàn fǎ.", "When facing difficulties, we should stay calm and actively look for solutions."),
    ("zh-s-huanbao", "zh-hsk5", "减少浪费、保护资源是每个人应尽的责任。", "jiǎn shǎo làng fèi, bǎo hù zī yuán shì měi gè rén yīng jìn de zé rèn.", "Reducing waste and protecting resources is everyone's responsibility."),
    ("zh-s-mengxiang", "zh-hsk5", "只要坚持努力，梦想总有一天会实现。", "zhǐ yào jiān chí nǔ lì, mèng xiǎng zǒng yǒu yī tiān huì shí xiàn.", "As long as you keep working hard, your dream will come true one day."),
    ("zh-s-jingzheng", "zh-hsk6", "在激烈的市场竞争中，企业必须不断提高产品质量和服务水平。", "zài jī liè de shì chǎng jìng zhēng zhōng, qǐ yè bì xū bù duàn tí gāo chǎn pǐn zhì liàng hé fú wù shuǐ píng.", "In fierce market competition, companies must continuously improve product quality and service levels."),
    ("zh-s-sikao", "zh-hsk6", "独立思考的能力比单纯记住知识更加重要。", "dú lì sī kǎo de néng lì bǐ dān chún jì zhù zhī shi gèng jiā zhòng yào.", "The ability to think independently is more important than simply memorizing knowledge."),
    ("zh-s-chuangxin", "zh-hsk6", "科技创新是推动社会进步的重要动力。", "kē jì chuàng xīn shì tuī dòng shè huì jìn bù de zhòng yào dòng lì.", "Technological innovation is an important driving force for social progress."),
    ("zh-s-wenming", "zh-hsk6", "保护文化遗产需要全社会的共同努力。", "bǎo hù wén huà yí chǎn xū yào quán shè huì de gòng tóng nǔ lì.", "Protecting cultural heritage requires the joint efforts of the whole society."),
    ("zh-s-xingfu", "zh-hsk6", "真正的幸福往往来自平凡生活中的点滴感动。", "zhēn zhèng de xìng fú wǎng wǎng lái zì píng fán shēng huó zhōng de diǎn dī gǎn dòng.", "True happiness often comes from the small moving moments of ordinary life."),
    ("zh-s-hezuo", "zh-hsk6", "只有加强合作、互相理解，才能解决全球性问题。", "zhǐ yǒu jiā qiáng hé zuò, hù xiāng lǐ jiě, cái néng jiě jué quán qiú xìng wèn tí.", "Only by strengthening cooperation and mutual understanding can we solve global problems."),
    ("zh-s-shijian", "zh-hsk6", "珍惜时间的人，往往能在有限的生命里做出更多贡献。", "zhēn xī shí jiān de rén, wǎng wǎng néng zài yǒu xiàn de shēng mìng lǐ zuò chū gèng duō gòng xiàn.", "People who cherish time can often make more contributions in their limited lives."),
    ("zh-s-taodu", "zh-hsk6", "遇到挫折时，与其抱怨，不如冷静分析原因并继续前进。", "yù dào cuò zhé shí, yǔ qí bào yuàn, bù rú lěng jìng fēn xī yuán yīn bìng jì xù qián jìn.", "When you encounter setbacks, rather than complaining, it is better to calmly analyze the cause and keep moving forward."),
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


NEW_ZH_STORIES = [
    _story(
        "zh-st-zhaoshu", "zh-hsk3", "找书", "zhǎo shū",
        [
            ("今天下午，小明在家找书。", "jīn tiān xià wǔ, Xiǎo Míng zài jiā zhǎo shū.", "This afternoon, Xiao Ming is looking for a book at home."),
            ("他想看一本中文书，但是找不到。", "tā xiǎng kàn yī běn Zhōng wén shū, dàn shì zhǎo bù dào.", "He wants to read a Chinese book, but cannot find one."),
            ("后来，他去学校的图书馆，终于找到了那本书。", "hòu lái, tā qù xué xiào de tú shū guǎn, zhōng yú zhǎo dào le nà běn shū.", "Later, he goes to the school library and finally finds that book."),
        ],
    ),
    _story(
        "zh-st-chuntian", "zh-hsk3", "春天来了", "chūn tiān lái le",
        [
            ("春天来了，天气不冷了。", "chūn tiān lái le, tiān qì bù lěng le.", "Spring has come, and the weather is no longer cold."),
            ("公园里的花开了，树也绿了。", "gōng yuán lǐ de huā kāi le, shù yě lǜ le.", "The flowers in the park have bloomed, and the trees have turned green."),
            ("小明和同学们一起去公园，他们一边走，一边唱歌，非常开心。", "Xiǎo Míng hé tóng xué men yī qǐ qù gōng yuán, tā men yī biān zǒu, yī biān chàng gē, fēi cháng kāi xīn.", "Xiao Ming goes to the park with his classmates; they walk and sing, very happy."),
        ],
    ),
    _story(
        "zh-st-gongjiaoche", "zh-hsk4", "坐公交车", "zuò gōng jiāo chē",
        [
            ("星期天早上，我和妈妈坐公交车去火车站。", "Xīng qī tiān zǎo shang, wǒ hé mā ma zuò gōng jiāo chē qù huǒ chē zhàn.", "On Sunday morning, my mother and I take the bus to the train station."),
            ("车上人很多，我给一位老人让了座。", "chē shàng rén hěn duō, wǒ gěi yī wèi lǎo rén ràng le zuò.", "There are many people on the bus, and I give my seat to an elderly person."),
            ("老人笑着说：“谢谢你，年轻人。”", "lǎo rén xiào zhe shuō: “xiè xie nǐ, nián qīng rén.”", "The elderly person smiles and says, \"Thank you, young man.\""),
            ("下车的时候，我们还帮一位阿姨拿了一个大箱子。", "xià chē de shí hou, wǒ men hái bāng yī wèi ā yí ná le yī gè dà xiāng zi.", "When getting off the bus, we also help a woman carry a large suitcase."),
        ],
    ),
    _story(
        "zh-st-dushu", "zh-hsk4", "读书的好处", "dú shū de hǎo chù",
        [
            ("读书是一件很有意思的事情。", "dú shū shì yī jiàn hěn yǒu yì si de shì qing.", "Reading is a very interesting thing."),
            ("通过读书，我们可以了解不同的文化和生活。", "tōng guò dú shū, wǒ men kě yǐ liǎo jiě bù tóng de wén huà hé shēng huó.", "Through reading, we can learn about different cultures and ways of life."),
            ("每天晚上，我都会读半个小时的书。", "měi tiān wǎn shang, wǒ dōu huì dú bàn gè xiǎo shí de shū.", "Every evening, I read for half an hour."),
            ("读书不仅让我学到知识，还让我更加安静和快乐。", "dú shū bù jǐn ràng wǒ xué dào zhī shi, hái ràng wǒ gèng jiā ān jìng hé kuài lè.", "Reading not only lets me gain knowledge, but also makes me calmer and happier."),
        ],
    ),
    _story(
        "zh-st-nanwang", "zh-hsk5", "一次难忘的旅行", "yī cì nán wàng de lǚ xíng",
        [
            ("去年夏天，我和几个朋友一起去了云南旅行。", "qù nián xià tiān, wǒ hé jǐ gè péng you yī qǐ qù le Yún nán lǚ xíng.", "Last summer, I went on a trip to Yunnan with a few friends."),
            ("我们坐了很长时间的火车，终于到了那座美丽的城市。", "wǒ men zuò le hěn cháng shí jiān de huǒ chē, zhōng yú dào le nà zuò měi lì de chéng shì.", "We took a long train ride and finally arrived in that beautiful city."),
            ("在那里，我们看到了高山和大河，还认识了很多热情的人。", "zài nà lǐ, wǒ men kàn dào le gāo shān hé dà hé, hái rèn shi le hěn duō rè qíng de rén.", "There, we saw high mountains and great rivers, and met many warm-hearted people."),
            ("这次旅行虽然很累，但是给我留下了美好的回忆，让我很难忘记。", "zhè cì lǚ xíng suī rán hěn lèi, dàn shì gěi wǒ liú xià le měi hǎo de huí yì, ràng wǒ hěn nán wàng jì.", "Although this trip was tiring, it left me with wonderful memories that are hard to forget."),
        ],
    ),
    _story(
        "zh-st-jianchi", "zh-hsk5", "坚持的力量", "jiān chí de lì liàng",
        [
            ("李明从小就喜欢跑步，但是一开始他跑得并不快。", "Lǐ Míng cóng xiǎo jiù xǐ huan pǎo bù, dàn shì yī kāi shǐ tā pǎo de bìng bù kuài.", "Li Ming has liked running since childhood, but at first he did not run very fast."),
            ("他没有放弃，而是每天早上坚持练习。", "tā méi yǒu fàng qì, ér shì měi tiān zǎo shang jiān chí liàn xí.", "He did not give up; instead, he kept practicing every morning."),
            ("几个月以后，他的身体越来越好，速度也提高了很多。", "jǐ gè yuè yǐ hòu, tā de shēn tǐ yuè lái yuè hǎo, sù dù yě tí gāo le hěn duō.", "A few months later, his health improved and his speed increased a lot."),
            ("在学校的运动会上，他终于取得了好成绩，明白坚持的重要。", "zài xué xiào de yùn dòng huì shàng, tā zhōng yú qǔ dé le hǎo chéng jì, míng bai jiān chí de zhòng yào.", "At the school sports meet, he finally achieved good results and understood the importance of persistence."),
        ],
    ),
    _story(
        "zh-st-shouji", "zh-hsk5", "手机与生活", "shǒu jī yǔ shēng huó",
        [
            ("现在，手机已经成为我们生活中不可缺少的一部分。", "xiàn zài, shǒu jī yǐ jīng chéng wéi wǒ men shēng huó zhōng bù kě quē shǎo de yī bù fen.", "Nowadays, mobile phones have become an indispensable part of our lives."),
            ("我们可以用手机看书、学习、和朋友联系。", "wǒ men kě yǐ yòng shǒu jī kàn shū, xué xí, hé péng you lián xì.", "We can use mobile phones to read, study, and keep in touch with friends."),
            ("但是，如果过度使用手机，也会影响我们的健康和学习。", "dàn shì, rú guǒ guò dù shǐ yòng shǒu jī, yě huì yǐng xiǎng wǒ men de jiàn kāng hé xué xí.", "However, excessive use of mobile phones can also affect our health and studies."),
            ("所以，我们应该学会合理安排时间，不要总是看手机。", "suǒ yǐ, wǒ men yīng gāi xué huì hé lǐ ān pái shí jiān, bù yào zǒng shì kàn shǒu jī.", "Therefore, we should learn to manage our time reasonably and not always look at our phones."),
        ],
    ),
    _story(
        "zh-st-huanbao2", "zh-hsk6", "保护环境，从我做起", "bǎo hù huán jìng, cóng wǒ zuò qǐ",
        [
            ("近年来，随着工业的发展，环境污染问题越来越严重。", "jìn nián lái, suí zhe gōng yè de fā zhǎn, huán jìng wū rǎn wèn tí yuè lái yuè yán zhòng.", "In recent years, with the development of industry, environmental pollution has become increasingly serious."),
            ("空气、河流和土地都受到了不同程度的影响，这引起了人们的广泛关注。", "kōng qì, hé liú hé tǔ dì dōu shòu dào le bù tóng chéng dù de yǐng xiǎng, zhè yǐn qǐ le rén men de guǎng fàn guān zhù.", "Air, rivers, and land have all been affected to varying degrees, which has drawn widespread public attention."),
            ("保护环境不仅是政府的责任，也是每个公民应尽的义务。", "bǎo hù huán jìng bù jǐn shì zhèng fǔ de zé rèn, yě shì měi gè gōng mín yīng jìn de yì wù.", "Protecting the environment is not only the government's responsibility but also the duty of every citizen."),
            ("我们可以从身边的小事做起，比如节约用水、减少浪费、多乘坐公共交通工具。", "wǒ men kě yǐ cóng shēn biān de xiǎo shì zuò qǐ, bǐ rú jié yuē yòng shuǐ, jiǎn shǎo làng fèi, duō chéng zuò gōng gòng jiāo tōng gōng jù.", "We can start with small things around us, such as saving water, reducing waste, and using public transportation more."),
            ("只有大家共同努力，才能创造更加美好的生活环境。", "zhǐ yǒu dà jiā gòng tóng nǔ lì, cái néng chuàng zào gèng jiā měi hǎo de shēng huó huán jìng.", "Only when everyone works together can we create a better living environment."),
        ],
    ),
    _story(
        "zh-st-chuantong", "zh-hsk6", "传统与现代", "chuán tǒng yǔ xiàn dài",
        [
            ("中国有着悠久的历史和灿烂的传统文化。", "Zhōng guó yǒu zhe yōu jiǔ de lì shǐ hé càn làn de chuán tǒng wén huà.", "China has a long history and a splendid traditional culture."),
            ("在现代社会中，许多传统节日和习俗仍然被人们保留下来。", "zài xiàn dài shè huì zhōng, xǔ duō chuán tǒng jié rì hé xí sú réng rán bèi rén men bǎo liú xià lái.", "In modern society, many traditional festivals and customs are still preserved by people."),
            ("与此同时，年轻人也开始用新的方式表达对传统的理解。", "yǔ cǐ tóng shí, nián qīng rén yě kāi shǐ yòng xīn de fāng shì biǎo dá duì chuán tǒng de lǐ jiě.", "At the same time, young people have also begun to express their understanding of tradition in new ways."),
            ("传统与现代并不是完全对立的，它们可以相互结合，共同发展。", "chuán tǒng yǔ xiàn dài bìng bù shì wán quán duì lì de, tā men kě yǐ xiāng hù jié hé, gòng tóng fā zhǎn.", "Tradition and modernity are not completely opposed; they can be combined and develop together."),
            ("我们应该珍惜传统文化，同时积极吸收现代文明的优秀成果。", "wǒ men yīng gāi zhēn xī chuán tǒng wén huà, tóng shí jī jí xī shōu xiàn dài wén míng de yōu xiù chéng guǒ.", "We should cherish traditional culture while actively absorbing the fine achievements of modern civilization."),
        ],
    ),
    _story(
        "zh-st-mengxiang2", "zh-hsk6", "梦想与行动", "mèng xiǎng yǔ xíng dòng",
        [
            ("每个人都有自己的梦想，但是实现梦想并不容易。", "měi gè rén dōu yǒu zì jǐ de mèng xiǎng, dàn shì shí xiàn mèng xiǎng bìng bù róng yì.", "Everyone has their own dreams, but realizing them is not easy."),
            ("有些人只停留在想象中，却不愿意付出实际行动。", "yǒu xiē rén zhǐ tíng liú zài xiǎng xiàng zhōng, què bù yuàn yì fù chū shí jì xíng dòng.", "Some people only stay in their imagination and are unwilling to take real action."),
            ("真正的成功者往往既有明确的目标，又能脚踏实地地努力。", "zhēn zhèng de chéng gōng zhě wǎng wǎng jì yǒu míng què de mù biāo, yòu néng jiǎo tà shí dì de nǔ lì.", "Truly successful people often have clear goals and also work hard in a down-to-earth way."),
            ("在追求梦想的过程中，难免会遇到挫折和困难。", "zài zhuī qiú mèng xiǎng de guò chéng zhōng, nán miǎn huì yù dào cuò zhé hé kùn nan.", "In the process of pursuing dreams, it is inevitable to encounter setbacks and difficulties."),
            ("只要我们保持信心，勇敢面对挑战，就一定能够一步步接近自己的目标。", "zhǐ yào wǒ men bǎo chí xìn xīn, yǒng gǎn miàn duì tiǎo zhàn, jiù yī dìng néng gòu yī bù bù jiē jìn zì jǐ de mù biāo.", "As long as we keep our confidence and face challenges bravely, we will surely move step by step closer to our goals."),
        ],
    ),
]
