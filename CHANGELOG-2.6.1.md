# Signed & Sealed 2.6.1

Compatible with **2.6.0** servers and clients (network protocol remains `2.6`).

## English

**Optional Nostalgic Retro Mode & Client Configuration (`config/signedsealed-client.toml`)**
- Brought back the **OfficeOS 98 / REALDOCS CRT-98** retro presentation suite with a warm, eye-friendly late-90s visual overhaul (sunlit beige CRT monitor casing, soft evening-teal sky with drifting Windows 98–inspired pastel clouds, warm parchment BIOS typography, gentle 6% scanlines, and zero harsh neon glare).
- **All retro features are disabled by default** so vanilla menus and modpacks stay untouched until you opt in!
- New **Windows 98 Display Properties–style Client Config Screen**, accessible via **Mods → Signed & Sealed → Config** (Forge & NeoForge), from the **Start menu inside OfficeOS 98**, or by clicking the bottom-left mod badge on the custom title screen. Includes a **live miniature CRT monitor preview**, one-click *"Enable Full Retro Mode"* / *"Disable All"* presets, and a **"Preview BIOS Intro"** button.
- Independently toggleable options:
  - **OfficeOS 98 Startup Loading Screen** (replaces the Mojang/Forge/NeoForge loader on next launch, with live JVM RAM gauge and real mod progress).
  - **BIOS / CRT Startup Intro** (skippable with Space / ESC / click).
  - **OfficeOS 98 World & Server Loading Screen** (smooth dissolve into gameplay).
  - **Custom Checkpoint Main Menu** (dusk border booth artwork with smooth mouse parallax and dynamic version ribbon).
  - **"Checkpoint Duty" Main Menu Music** with an independent **0–100% volume control** (works with either the custom or vanilla main menu).
  - **Clippy Assistant toggle** in OfficeOS 98 is now persisted across sessions in `signedsealed-client.toml`.

**Real Recorded Sound Effects (CC0 Foley Overhaul)**
- Replaced all 10 synthesized sound effects (`paper`, `page`, `card`, `stamp`, `pen`, `click`, `print`, `shred`, `shutter`, `alarm`) with **24 real-world microphone foley recordings** (CC0 1.0 Public Domain, documented in `CREDITS-SOUNDS.md`).
- Added natural multi-take variations in `sounds.json` (2–3 distinct real recordings per frequent interaction: rustling paper, turning book/passport pages, plastic ID card snaps/taps, wooden & self-inking rubber stamps, pen signature strokes, real office mouse clicks, office printers, crosscut paper shredders, and metallic rolling shutters).
- Mastered every SFX to 44.1 kHz mono OGG Vorbis with consistent loudness and OpenAL 3D spatial attenuation; calibrated the industrial checkpoint horn (`alarm.ogg`) cleanly to the 28-tick (`1.40s`) alarm beacon cycle.

**Bug Fixes & Polish**
- **Barrier Gate Alarm Duration:** Fixed `BarrierService` passing ticks instead of seconds to `AlarmBlock.trigger`, which caused sirens to blare for 160 seconds instead of 8 seconds.
- **Courier Drone Reliability & Security:**
  - Fixed potential item loss if offline mailbox delivery failed (e.g., recipient mailbox full or player lookup miss) — any undelivered cargo now returns safely to the sender along with the drone.
  - Added proper `From` and `Time` metadata and `MAX_BOX` capacity checks to drone mailbox deliveries, plus instant chat notification when delivering to a player in another dimension.
  - Added distance validation to drone and barrier gate packet handlers, and improved offline player lookup via `BureauService.findPlayer`.
- **UI & Localization Fixes (EN / RU / DE):**
  - Fixed raw translation markers appearing in the **Courier Drone** screen (cargo and inventory list) and **Barrier Gate** passage log.
  - Fixed **Parcel** screen discarding unsaved recipient, note, and wax color edits when packing/unpacking items or placing postage stamps.
  - Fixed **Border Guard NPC** default name and default dialogue phrases appearing in Russian on English/German clients (including after world reload).
  - Fixed built-in **Postage Stamp** names and countries not translating in item tooltips, chat messages, parcel tooltips, and editor fields; added missing translations for 6 stamp countries.
  - Fixed custom catalog stamps potentially overwriting preset IDs (`pstamp_save_catalog` now always allocates a fresh custom ID) and added coordinate clamping for placed stamps.
  - Improved dedicated-server localization for vehicle names and contraband items in `VehicleInspect`.
  - Cleared `ClientOffice` client caches cleanly upon disconnecting from a world/server.
- Updated `mods.toml` / `neoforge.mods.toml`, `README.md`, and the complete player & admin guide (`docs/en` and `docs/ru`) to cover all 2.6.0 and 2.6.1 features.

---

## Русский

Полная сетевая совместимость с серверами и клиентами **2.6.0** (сетевой протокол остаётся `2.6`).

**Опциональный ностальгический ретро-режим и клиентские настройки (`config/signedsealed-client.toml`)**
- Возвращён и визуально переработан ретро-режим **OfficeOS 98 / REALDOCS CRT-98** в тёплой, приятной для глаз палитре конца 90-х: тёплый бежевый корпус CRT-монитора, вечернее бирюзовое небо с мягкими плывущими облаками в духе Windows 98, спокойные кремово-янтарные тона BIOS без резкого неона и деликатные scanlines.
- **Все элементы ретро-режима выключены по умолчанию** — стандартный вид игры и модовые сборки не затрагиваются, пока игрок сам не включит нужные опции.
- Новый экран настроек в стиле **«Свойства экрана» Windows 98**: открывается через **Моды → Signed & Sealed → Настройки** (Forge и NeoForge), через меню **«Пуск → Настройки ретро»** в компьютере «КанцОС 98», а также кликом по плашке мода в кастомном главном меню. Внутри есть **живой мини-монитор предпросмотра**, кнопки «Включить весь ретро-режим» / «Выключить всё» и кнопка **«Просмотр BIOS-заставки»**.
- Раздельные переключатели для каждого элемента:
  - **Экран загрузки (OfficeOS 98)** вместо стандартного загрузчика (с живым индикатором ОЗУ и реальным прогрессом модов; вступает в силу при следующем запуске).
  - **Стартовая заставка BIOS / CRT** при входе в меню (пропускается по Space / ESC / клику).
  - **Экран загрузки мира (OfficeOS 98)** при входе в мир или подключении к серверу с плавным растворением в игру.
  - **Кастомное главное меню КПП** (арт вечерней будки инспектора с параллаксом и логотипом).
  - **Музыка «Checkpoint Duty»** в главном меню с отдельной регулировкой громкости **0–100%** (работает как с кастомным, так и со стандартным меню).
  - Настройка **Скрепки-помощника** в «КанцОС 98» теперь сохраняется между запусками в `signedsealed-client.toml`.

**Реальные записанные звуки (CC0-фоли вместо синтеза)**
- Все 10 синтезированных звуковых эффектов (`paper`, `page`, `card`, `stamp`, `pen`, `click`, `print`, `shred`, `shutter`, `alarm`) полностью заменены на **24 реальные микрофонные фоли-записи** под лицензией CC0 1.0 Public Domain (подробный список источников — в `CREDITS-SOUNDS.md`).
- В `sounds.json` добавлены живые вариации (по 2–3 разных дубля на частые действия: шуршание бумаги, перелистывание страниц паспорта и газет, щелчки и постукивания пластиковых ID-карт, тяжёлая резиновая и автоматическая печати, росчерки ручки по бумаге, реальные клики компьютерной мыши, офисный принтер, шредер для бумаги и металлические рольставни КПП).
- Все эффекты сведены по громкости и перекодированы в 44,1 кГц моно OGG Vorbis для корректного 3D-позиционирования OpenAL; промышленный ревун тревоги (`alarm.ogg`) точно откалиброван под 28-тиковый цикл (`1,40 с`) блока сирены.

**Исправления ошибок и полировка**
- **Сирена от шлагбаума:** исправлена передача тиков вместо секунд в `AlarmBlock.trigger` — ранее сирена могла выть 160 секунд вместо 8.
- **Курьер-дрон (надёжность и защита от потери вещей):**
  - Исправлена потенциальная потеря груза при неудачной оффлайн-доставке (например, если почтовый ящик получателя переполнен) — не доставленный груз теперь безопасно возвращается отправителю вместе с дроном.
  - Добавлены поля `From`/`Time` и проверка лимита `MAX_BOX` при доставке дроном в ящик, а также уведомление в чат, если получатель находится в другом измерении.
  - Добавлены проверки дистанции в обработчиках пакетов дрона и шлагбаума, а поиск оффлайн-получателя переведён на `BureauService.findPlayer`.
- **Интерфейс и локализация (RU / EN / DE):**
  - Исправлено отображение служебных маркеров перевода в GUI **Курьер-дрона** и в журнале проездов **Шлагбаума**.
  - В окне **Посылки** несохранённые поля «Кому», «Заметка» и цвет сургуча больше не сбрасываются при упаковке/распаковке предметов и наклейке марок.
  - Исправлен перевод имени и стандартных реплик **Пограничника НПС** для англоязычных и немецкоязычных клиентов (в том числе после перезахода в мир).
  - Исправлен перевод названий и стран исторических **Почтовых марок** в подсказках, чате, посылках и полях редактора; добавлены недостающие переводы для 6 стран.
  - Исправлена возможная перезапись ID пресетов при сохранении марок в общий каталог и добавлено ограничение координат марок.
  - Улучшена локализация названий транспорта и контрабанды на выделенных серверах (`VehicleInspect`).
  - Добавлена очистка клиентских кэшей `ClientOffice` при выходе с сервера/из мира.
- Обновлены `mods.toml` / `neoforge.mods.toml`, `README.md` и полное руководство игрока и админа (`docs/ru` и `docs/en`) под все возможности 2.6.0 и 2.6.1.
