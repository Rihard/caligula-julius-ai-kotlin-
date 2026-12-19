---
name: photo-to-text
description: "Transcribe a screen/document photo to a text file."
version: 1.0.0
author: rihard + Hermes Agent
license: MIT
platforms: [windows, macos, linux]
metadata:
  hermes:
    category: software-development
    tags: [ocr, vision, transcription, photos]
---

# photo-to-text

Извлечение текста с фото экрана/документа и запись в текстовый файл рядом с фото.

## When to Use

Пользователь даёт фото (обычно `photos/IMG_*.jpg`) и просит: «напиши рядом текстовый файл с содержимым текста на фото».

**Это НЕ port-code-from-photos** — там перенос кода в Kotlin. Здесь только транскрипция → файл. Не грузи скилл переноса, не переименовывай пакеты, не делай заглушки.

## Процедура

### 1. Проверить файл

```bash
ls -la photos/ && file photos/<name>.jpg
```

Убедиться, что фото существует и посмотреть размер (для больших фото 4000+ px vision может таймаутить).

### 2. Распознать текст

Один вызов `vision_analyze` на фото:

- **Промпт:** «Transcribe ONLY the <editor pane / document / screen>, verbatim, every line from line 1 to the last visible line. Include package declaration, imports, comments and code. No skipping, no summarizing. Preserve exact identifiers and Russian text.»
- Указывать область (editor pane, а не весь экран с деревом проекта и тулбарами) — иначе модель транскрибирует весь UI.
- **Таймаут** (бывает на фото 4600+ px): повторить без региона — полный кадр обычно проходит; crop через PIL не обязателен.
- Артефакты IDE не транскрибировать: тулбары, дерево проекта, статус-бар, inlay hints, бейджи «N Usages».

### 3. Записать файл

- Имя: тот же basename, расширение `.txt` — `photos/IMG_20261217_172651.jpg` → `photos/IMG_20261217_172651.txt`.
- `write_file` с полным текстом.

### 4. Отчитаться

Кратко: что на фото (файл, пакет), и честно отметить ненадёжные места:
- свёрнутые блоки (`import ...`, gutter-прыжки строк);
- строки, обрезанные краем экрана;
- строки, скрытые фолдом (их на фото нет — не догадываться).

## Чеклист

- [ ] Фото существует, размер проверен
- [ ] vision_analyze с промптом «verbatim, every line»
- [ ] `.txt` записан рядом с фото тем же именем
- [ ] Оговорки (фолд, обрезка) перечислены в ответе
