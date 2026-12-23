# Translating EloraFox

Most of the app is translated already: the texts from Firefox by Mozilla's translators, and those from IronFox by
IronFox's. What is left is the text that EloraFox adds itself, about 120 short texts. Until a text is translated, the
app shows it in English.

## Add a language

1. Make its files. The code is Android's: `fr`, `de`, or with a region `pt-rBR`, `zh-rCN`.

   ```sh
   python3 elorafox/translate/translate.py new fr
   ```

2. Open the new files in `elorafox/fenix-overlay/app/src/main/res/values-fr/`. Each text waits in a comment:

   ```xml
   <!-- TODO <string name="elora_mode_basic">Basic</string> -->
   ```

   Translate it and take the comment marks and `TODO` away:

   ```xml
   <string name="elora_mode_basic">Simple</string>
   ```

3. Look for mistakes:

   ```sh
   python3 elorafox/translate/translate.py check
   ```

Run `new` again after an update: it adds only the texts that are new, and leaves the rest as it is. If an English text
changed, its translation is not marked, so say so in the commit that changes it.

## Rules

- Keep `%1$s`: the app puts a word there. It may move within the sentence.
- Write `\'` for an apostrophe and `&amp;` for &. `\n` starts a new line.
- Don't translate EloraFox, uBlock Origin, JavaScript, WebGL and other names.
- Keep it short. Titles have one line on small phones.

## For developers

- Text goes in `elorafox_*.xml` in `res/values`, never in the code. `check` finds most text written in the code.
- Never build a sentence from pieces: use one text with `%1$s`. For counts, use `<plurals>` (the script must first learn them).
- Add a comment above a text whose place in the app isn't clear from its name.
- Lay out with start and end, not left and right, so that Arabic, Hebrew and Persian work.
