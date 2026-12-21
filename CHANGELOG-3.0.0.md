# Signed & Sealed 3.0.0 — Global Republic Bureaucracy Update

**Forge 1.20.1 & NeoForge 1.21.1** · Network protocol `3.0`

---

## English

### Complete 3D Model & Texture Overhaul
- **All 12 existing office & checkpoint blocks + Courier Drone** rebuilt with cohesive, high-detail 256×256 pixel-art textures and crisp beveled 3D `.obj` geometry (`printer`, `shredder`, `mailbox`, `ticket_gate`, `id_reader`, `archive_shelf`, `filing_cabinet`, `scanner`, `computer`, `shutter_window`, `alarm`, `inspector_desk`, `barrier_gate`, `courier_drone`).
- **5 brand-new 3D blocks & entities** crafted in the exact same studio aesthetic: **Parcel Locker**, **Press Newsstand**, **Queue Ticket Kiosk**, **LED Queue Display**, and **Wall Document Frame**.

### 34 Real CC0 Foley Sound Effects
- **10 new real-world CC0 foley audio recordings** added to the 24 sounds from 2.6.1: motorized barrier (`barrier`), ID reader beep OK/deny (`reader_ok` / `reader_deny`), mechanical turnstile click (`turnstile`), steel locker latch (`locker`), quadcopter hum (`drone_hum`), intercom PTT click on/off (`intercom_on` / `intercom_off`), brass checkpoint service bell (`intercom_bell`), and cash register chime (`cash`).
- Zero vanilla placeholder sounds left in checkpoint, mail, or office blocks; full CC0 attribution in `CREDITS-SOUNDS.md`.

### Checkpoint Intercom + Optional Simple Voice Chat DSP
- **Shutter Window Intercom**: clicking the intercom button on the right pillar toggles live audio transmission with a glowing status LED (`green` = active, `red` = muted). Visitors on the outside can ring the checkpoint service bell even when the shutter is closed!
- **Optional Simple Voice Chat Integration (`compileOnly`, zero hard dependency)**: when Simple Voice Chat is installed, voices passing through an active Shutter Window Intercom are processed in real time by `IntercomAudioDsp` (310–3200 Hz vintage speaker bandpass + presence EQ + soft compression + warm analog saturation) and emitted directly into open air on the opposite side of the window (plus muffled audio through closed shutters when intercom is OFF).
- **Solo Self-Test & Diagnostics**: press **`Shift+Right-Click`** on the intercom pillar or run **`/seal intercom test`** to hear your own DSP-processed voice live through the 3D window speaker even in singleplayer, plus **`/seal intercom`** for live connection/status diagnostics and subtle on-screen TX feedback.

### New Republic Infrastructure Blocks & Entities
- **Parcel Locker (Почтомат — `parcel_locker`)**: full **2×2×1** multi-block steel cabinet with 12 visible compartments, auto-assigned registry codes (`#POST-01`, `#POST-02`, ...), interactive 3×4 PIN keypad + one-click genuine **Passport unlock**, Cash-on-Delivery (COD) checkout & vault earnings collection, owner/trusted permissions, and **physical 3D Courier Drone delivery** (with a new **Player / Parcel Locker** destination switcher in the Drone GUI — drones physically fly to the locker, hover, and deposit the parcel into a free cell)!
- **Press Newsstand (`newsstand`)**: full **2×2×1** multi-block street press kiosk with striped overhead awning, slanted racks rendering large live front pages of the stocked published newspaper, configurable item-currency price, revenue vault, and creative/op unlimited circulation mode.
- **Electronic Queue System (`queue_terminal` + `queue_display`)**: human-height **1×2×1** floor kiosk printing numbered queue tickets (`A-01`..`99`), plus dynamically **resizable LED Queue Display** (`1×1`, `2×1`, `3×1`, or `2×2` hall board with live 3-row call history!) with full `Shift+Right-Click` Config GUI (size, channel, window, custom header title, 4 LED color themes, reset) and "Next!" call right from the **Inspector's Desk**!
- **Wall Document Frame (`doc_frame`)**: display diplomas, licenses, decrees, passports, or newspapers on walls with 3 switchable handcrafted frame styles (Walnut & Brass, Steel & Chrome, Mahogany & Gold) × 2 sizes (`Shift+Right-Click`) and crisp live 3D rendering.

### Unified Economy: Tolls, Fares, Visa Fees & Cash on Delivery (COD)
- Any item ID (default `minecraft:emerald`, works with modded coins) can be set as a fee on:
  - **Barrier Gate** — passage toll + revenue vault.
  - **Ticket Gate** — direct fare payment without a ticket + revenue vault.
  - **Border Guard NPC** — visa / border entry fee + revenue vault.
  - **Mail Parcels & Parcel Lockers** — tamper-proof HMAC-signed Cash on Delivery (COD) that automatically pays the sender upon unsealing/pickup!
  - **Press Newsstand** — per-copy newspaper sales + revenue vault.

### OfficeOS 98 Pro Suite & Law Enforcement
- **Wanted DB (`База розыска`)**: issue and clear warrants with reason and optional fine. **Barrier Gates, Border Guard NPCs, ID Readers, and Ticket Gates automatically flag wanted citizens and trigger nearby Alarm Beacons!**
- **Citizen Dossier (`Досье граждан`)**: unified lookup of online/wanted status, organizations, registry documents, and timestamped officer notes.
- **Checkpoint Teletype Wire (`Телетайп КПП`)**: live dispatch feed across all computers with urgent red broadcast alerts.
- **Minesweeper 98 (`Сапёр 98`)**: authentic built-in Windows 98 9×9 Minesweeper with red LED mine/time counters, smiley reset, flags, and guaranteed safe first click.

### Quality-of-Life 3.0
- **Batch Photocopying (1–16 copies)** in the Printer + crisp official red **`КОПИЯ / COPY`** stamp watermark in `DocRenderer`.
- **Clipboard Sharing (`SSDOC1:` / `SSNEWS1:`)**: one-click Export/Import codes for Document Templates and Newspaper Layouts.
- **Automatic Draft Recovery**: unsaved documents and newspaper layouts auto-save locally (`config/signedsealed_drafts/`) with a one-click Restore button.
- **Multi-Party Contract Completion Notice**: when all signatories sign a remote signature request, every party receives a `[Contract In Force]` confirmation along with their certified copy.
- **4 New Advancements**: *Self-Service Post*, *Morning Edition*, *Take a Number*, and *Wall of Honor*.
- Full **English, Russian, and German** localization (0 missing keys).

---

## Русский

### Глобальное обновление моделей и текстур
- **Все 12 существующих блоков и Курьер-дрон** получили новые детальные 256×256 пиксель-арт текстуры и 3D `.obj`-модели в едином стиле.
- **5 новых 3D-блоков и сущностей**, выполненных в том же стиле: **Почтомат**, **Киоск прессы**, **Терминал электронной очереди**, **LED-табло очереди** и **Настенная рамка для документов**.

### 34 реальных звука (CC0 Foley)
- К 24 звукам из 2.6.1 добавлено **10 новых реальных записей CC0**: привод шлагбаума, сигналы считывателя (доступ/отказ), щелчок турникета, замок ячейки почтомата, гул дрона, включение/выключение интеркома, звонок вызова инспектора и звон кассы.

### Интерком КПП + студийный DSP для Simple Voice Chat
- **Окно КПП (`ShutterWindow`)**: правый блок-интерком с живым светодиодом (зелёный = связь открыта, красный = выключен) и кнопкой звонка вызова инспектора со стороны посетителя.
- **Опциональная интеграция с Simple Voice Chat** (без обязательной зависимости!): при активном интеркоме голос проходит через цифровой фильтр `IntercomAudioDsp` (полосовой фильтр 310–3200 Гц, речевая чёткость, мягкий компрессор и тёплое аналоговое насыщение) и воспроизводится в открытом воздухе с противоположной стороны окна КПП (а при закрытой ставне и выключенном интеркоме — приглушается через металл).
- **Эхо-проверка в одиночку и диагностика**: **`Shift+ПКМ`** по правой колонке интеркома или команда **`/seal intercom test`** позволяют даже в одиночной игре услышать свой обработанный голос прямо из 3D-динамика окна, а **`/seal intercom`** показывает статус подключения Simple Voice Chat и ближайшего окна КПП.

### Новая инфраструктура Республики
- **Почтомат (`parcel_locker`)**: полноценный многоблочный **2×2×1** шкаф с 12 видимыми стальными ячейками, автонумерацией (`#POST-01`, `#POST-02`, ...), цифровой клавиатурой ПИН-кода, моментальной выдачей по подлинному **паспорту**, наложенным платежом (COD), кассой и **физической 3D-доставкой Курьер-дроном** (новый переключатель «Игрок / Почтомат» в меню дрона — дрон реально летит к выбранному почтомату, зависает и загружает посылку в ячейку)!
- **Киоск прессы (`newsstand`)**: полноценный уличный многоблочный **2×2×1** ларёк с полосатым козырьком, широкой витриной и крупным живым 3D-рендером первой полосы газеты, настраиваемой ценой в любом предмете-валюте, кассой и безлимитным тиражом для админов.
- **Электронная очередь (`queue_terminal` + `queue_display`)**: напольный терминал в рост человека (**1×2×1**) выдаёт талоны (`A-01`..`99`), а **настраиваемое LED-табло** поддерживает 4 размера (**`1×1`**, **`2×1`**, **`3×1`**, **`2×2`** с историей 3 последних вызовов!), меню настроек (`Shift+ПКМ`: размер, канал, окно, свой заголовок, 4 цвета LED, сброс) и кнопку **«Следующий! (Очередь)»** в **Столе инспектора**.
- **Настенная рамка (`doc_frame`)**: 3 стиля багета (Орех и латунь, Сталь и хром, Красное дерево и золото) × 2 размера (`Shift+ПКМ`) для дипломов, лицензий, указов, паспортов и газет.

### Единая экономика: Пошлины, билеты, визовые сборы и наложенный платёж (COD)
- Поддержка любого ID предмета-валюты (по умолчанию `minecraft:emerald`, совместимо с любыми модами на монеты):
  - **Шлагбаум КПП** — пошлина за проезд + касса.
  - **Турникет** — оплата прохода напрямую без билета + касса.
  - **Пограничник НПС** — визовый сбор / пошлина + касса.
  - **Посылки и Почтомат** — защищённый HMAC наложенный платёж (COD) с автоматической выплатой отправителю!
  - **Киоск прессы** — продажа газет + касса.

### КанцОС 98 Pro: Розыск, Досье, Телетайп и Сапёр 98
- **База розыска**: ордера с причиной и штрафом — **шлагбаумы, пограничники, считыватели и турникеты автоматически задерживают разыскиваемых и включают сирены!**
- **Досье граждан**: статус онлайн/розыск, организации, документы в реестре и служебные заметки сотрудников.
- **Телетайп КПП**: общая лента сводок по всем компьютерам и срочные красные оповещения.
- **Сапёр 98**: классический встроенный «Сапёр» 9×9 с красными LED-счётчиками, смайликом и безопасным первым ходом.

### Удобство и QoL 3.0
- **Пакетное копирование (1–16 копий)** в принтере + яркий красный штамп **`КОПИЯ`** на листе.
- **Экспорт/импорт через буфер обмена (`SSDOC1:` / `SSNEWS1:`)** для шаблонов документов и макетов газет.
- **Автосохранение черновиков** с кнопкой восстановления в редакторе документов и вёрстке газет.
- Уведомление **`[Контракт вступил в силу]`** всем сторонам при полном подписании многостороннего договора.
- **4 новых достижения** и 100% локализация на **русский, английский и немецкий** языки.
