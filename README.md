# BSTC अभ्यास (BSTC Abhyas)

Offline Android practice app for the Rajasthan Pre D.El.Ed. (BSTC) exam 2027, General course: 200 questions, 600 marks,
3 hours, +3 for a right answer and no negative marking. Plain Android framework Java built with Maven.

It started as a copy of `../cet-android` and is separate from it: own package (`com.bstcabhyas`), signing key and saved
data, so both apps can be installed on one phone.

## Screenshots

| Today | Subject | Practice | Notes |
| --- | --- | --- | --- |
| <img src="docs/screenshots/home.webp" width="200" alt="Today: exam countdown, daily goal and what to study next"> | <img src="docs/screenshots/topic.webp" width="200" alt="Topics of one subject and the ways to practise"> | <img src="docs/screenshots/answer.webp" width="200" alt="A practice question with its explanation"> | <img src="docs/screenshots/reader.webp" width="200" alt="A chapter of the notes"> |

| Tests | Result | Revision | Progress |
| --- | --- | --- | --- |
| <img src="docs/screenshots/mocks.webp" width="200" alt="List of mock tests"> | <img src="docs/screenshots/analysis.webp" width="200" alt="Result and analysis of a mock test"> | <img src="docs/screenshots/revision.webp" width="200" alt="Past mistakes and flashcards"> | <img src="docs/screenshots/progress.webp" width="200" alt="Progress by subject"> |

The progress and scores shown are sample data.

## Build

```
cd app
./build-apk.sh            # tests + signed APK in app/dist/BSTC-Abhyas.apk
./build-apk.sh --install  # also installs on a phone connected with USB debugging
```

Needs JDK 11+, Maven, and Android SDK platform 30 with build-tools 30.0.3.
The signing key is created on the first build in `~/.config/bstc-abhyas`. Keep a copy: without it an update cannot be
installed over the old app, and saved progress would be lost.

## Install on a phone

Copy `app/dist/BSTC-Abhyas.apk` to the phone and open it (allow "install unknown apps" for the file manager), or turn on
USB debugging and run `./build-apk.sh --install` in `app/`.

## Content

All content comes from `~/Documents/Learning/BSTC`:

```
<venv>/bin/python tools/pack_bank.py   # questions, mocks, flashcards and pictures (needs Pillow and Google Chrome)
python3 tools/pack_notes.py            # the five notes books
```

- `assets/bank.tsv`: 4,295 practice questions, 4,000 in twenty mocks, 2,197 in eleven past papers, and flashcards made from direct practice questions. The packer stops when a question has no
  explanation, no answer or not exactly four options.
- `assets/pics/`: pictures of questions and options, two pixels per dp.
- `assets/notes/`: chapter HTML with the PDFs' stylesheet, fonts and diagrams. `tools/notes_topics.tsv` links chapters
  to topics.
- Past papers: 2026 (both shifts), 2025 (both shifts), 2024 and 2016 to 2021. 2021 has 198 questions, as two
  could not be found, and 2016 has 199, as one is cut off in the only copy. `Tools/past_build.py` in the content folder joins the typed questions with the official answer
  keys and the recorded corrections; 2019 to 2021 have no usable official key and were solved twice by hand
  (`Questions/past/src`). Eleven questions (cancelled, or with no right option) have no answer and are never scored.
  `exam/PastPaper.java` names the papers; numbers 201 and up are saved in the learner's progress, so never change
  them.
- Question ids are the keys of saved progress. Do not renumber questions, and do not rebuild the mocks, once the app is
  in use.

## Exam date

`Plan.EXPECTED_EXAM` is 20 May 2027, a guess from the 2026 date. The learner can change it in Settings; the countdown,
phases, mock dates and daily goal follow it.

## Screens

Home (आज) · Subjects (विषय) → Topic → Practice · Notes → chapter reader · Mocks (मॉक) → twenty mocks or past papers → live paper → result ·
Revision (रिवीजन) · Progress (प्रगति) → Settings. Progress stays in the app's private files; nothing leaves the phone
unless the learner shares the progress report.

Past papers have no date and are counted apart from the mocks: they change neither the mock plan nor readiness. Their
questions reach practice and revision only after the paper is submitted.

Font: Mukta (SIL Open Font License, `app/licenses/Mukta-OFL.txt`).
