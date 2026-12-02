# Localization

Settings → General → Language supports **System**, **English**, **한국어**, and **简体中文** (`zh-Hans`). Korean device locales use Korean, Chinese device locales use Simplified Chinese, and other device locales fall back to English. Changing the app language does not restart Codex, clear drafts, translate messages, change file contents, or change custom instructions. Recognition in the main chat requests the selected language (or the actual device locale for System); installed speech services determine availability.

UI strings are explicitly translated with `t(source)` in JavaScript and `Texts.t(source)` in Java. Korean source labels are the catalog keys. The native catalogs are `app/src/main/assets/translations-en.json` and `translations-zh-Hans.json`; their web copies are `MobileCodexEnglish` and `MobileCodexChinese` in `web/translations.js`. Keep each web copy identical to its JSON catalog, and keep Chinese keys and named placeholders in sync with English. Static text/attributes in the packaged HTML are captured before rendering. There is no general text replacement over user/model messages, filenames, terminal output, or editors.

Use named placeholders for messages with dynamic values. Do not translate protocol identifiers, model responses, or data received from tools. Tests cover catalog parity, missing keys, switching languages with existing drafts, and preserving user content. Native accessibility descriptions use Android resource locale selection.

Japanese is a potential future translation, not a selectable language yet. To add a language: provide a complete reviewed catalog, extend both locale selectors/resolvers, translate Android accessibility resources, and test long labels and input composition on a real device. Do not display an option backed by an incomplete translation.

README.md is the English entry point; README.ko.md is Korean. Keep installation, signing, and feature descriptions aligned.

The Chinese catalog contains all 1,257 existing UI messages. Chinese accessibility labels and consent descriptions are in `res/values-zh/phone_use_strings.xml`; usage widgets also follow the selected language. Web tests cover Chinese device locales, explicit choices, persistence through the native bridge, failed saves, catalog parity and placeholder preservation. Native tests cover persisted Chinese choices and resource selection. APK/device verification still requires an Android build environment.
