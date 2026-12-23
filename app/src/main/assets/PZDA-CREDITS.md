# Credits

PZDA's code and its own writing (English and Mongolian glosses, Korean definitions,
example sentences, grammar explanations, drills, topics) are MIT-licensed; see
[LICENSE](LICENSE). The sources below keep their own licenses.

## Word lists: 국립국어원 「한국어 학습용 어휘 목록」 (2003)

The TOPIK 1–2, 3–4 and 5–6 word lists are grades A, B and C of the
*Korean Vocabulary List for Learners* published by the National Institute of
Korean Language (국립국어원). It is released under the **Korea Open Government
License (공공누리), Type 1**: source attribution required; commercial use and
changes allowed.

> 이 저작물은 공공누리 제1유형에 따라 국립국어원의 공공저작물
> 「한국어 학습용 어휘 목록」(2003)을 이용하였으며, 해당 저작물은
> 국립국어원 누리집(https://www.korean.go.kr)에서 무료로 내려받을 수 있습니다.
>
> This work uses 「한국어 학습용 어휘 목록」 (2003) by the National Institute of
> Korean Language, under the Korea Open Government License Type 1. It can be
> downloaded free from https://www.korean.go.kr.

The list has grades, not TOPIK levels. Reading grade A as TOPIK 1–2, B as 3–4
and C as 5–6 is **PZDA's estimate**. PZDA took the headwords, parts of speech,
frequency ranks and hanja hints from the list. Everything else on a card was
written for PZDA.

## Grammar patterns

The TOPIK 1–2 and 3–4 grammar lists follow the patterns a 2011 study found in
past TOPIK beginner and intermediate tests. The TOPIK 5–6 list follows Li Ting
(2012), 「중국인 고급 TOPIK 응시자를 위한 문법 교육 방안 연구」 (Busan University of
Foreign Studies), which collected the advanced patterns of TOPIK tests 16–25;
PZDA uses the list as published by TOPIK Guide. The explanations, examples and
drills are PZDA's own writing.

## Hanja

- **훈음 (meaning and reading)**: 교육부 「한문 교육용 기초 한자 1800」 (2000 revision),
  as listed on Korean Wiktionary,
  [부록:한문 교육용 기초 한자 1800](https://ko.wiktionary.org/wiki/부록:한문_교육용_기초_한자_1800).
  Wiktionary text is under [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/).
  The `hun` field of `assets/js/data/hanja.js` is shared under the same license.
- **Pinyin and simplified forms**: the [Unicode Unihan database](https://www.unicode.org/charts/unihan.html)
  (`kMandarin`, `kSimplifiedVariant`), © Unicode, Inc., under the
  [Unicode License v3](https://www.unicode.org/license.txt).
- The short English and Mongolian character meanings are PZDA's own writing.

## Fonts

Loaded at runtime from Google Fonts; none are bundled in this repository. All are
under the [SIL Open Font License 1.1](https://openfontlicense.org):
Hahmlet, Jost, Gowun Dodum, Noto Sans, Noto Serif (and Noto Sans KR / Noto Serif KR
where installed).

## Test tooling

[jsdom](https://github.com/jsdom/jsdom) (MIT), used only by the tests.
