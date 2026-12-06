# Signed & Sealed 2.6.0

## English

**Border Shutter Window**
- New *Papers, Please*-style checkpoint booth window with a rolling steel shutter (open/closed) and a two-sided document pass-through tray.
- When open, players can place a passport, document, envelope, newspaper or folder into the tray — it renders in 3D right on the counter so the inspector on the other side can pick it up, stamp it and slide it back.
- Sneak + right-click (empty hand) or a redstone signal opens/closes the shutter with a custom metallic shutter sound.
- Recipe: iron ingots, glass panes and iron bars.

**Checkpoint Alarm**
- New wall-mounted flashing red beacon and industrial siren horn.
- Toggle by right-clicking (with owner access protection), trigger via redstone, or trigger automatically from a Border Guard NPC.
- Emits light (`14`), plays a looping siren sound, and outputs a redstone signal (`15`) that can chain alarms or automatically close nearby shutter windows.
- Recipe: iron ingots, redstone and a note block.

**Inspector's Desk**
- New wooden desk with a 4-slot upright stamp rack, ink pad and 6-slot paper blotter.
- Stamps stand upright in 3D showing each stamp's actual ink color; documents, passports, envelopes and newspapers stack visibly on the blotter with the top sheet rendered in 3D.
- Right-click with a stamp or paper to place it directly; right-click empty-handed to open the desk screen where you can pick up items, configure lock/access, or **quick-stamp** the top document on the desk with any stored stamp in one click.
- Recipe: planks and a chest.

**Customizable Border Guard NPC**
- New placeable Border Guard NPC (crafted from gold, iron and paper). Right-click a block to post them facing you.
- Players right-click the guard with a passport, ID card, ticket, document or pass for inspection.
- **Full 4-tab configuration UI** (owner/members Sneak + right-click empty-handed):
  - **Post:** custom name/title, 4 uniform skins (Olive Border Guard, Navy Customs, Dark Security, Desert Khaki), stationary/invulnerable toggles, co-admin access list (`@Org` supported), and a dismiss button that returns the item.
  - **Rules:** accepted document types, text filter, pass zone, required stamp/visa filter, authenticity/forgery check, expiry date check, holder-only mode, and check / punch-once / keep modes.
  - **Dialogue:** fully editable greeting, approval, denial and forgery alert phrases.
  - **Actions & Log:** automatic nearby turnstile/door/shutter opening on approval, automatic nearby alarm & shutter lockdown on denial or forgery, configurable duration (1–30 s), and an inspection log with pass counter.

**Other**
- **Checkpoint Barrier Gate & Vehicle Inspection (`signedsealed:barrier_gate`):** animated 3D striped boom arm (2–5 blocks wide) with real collision blocking vanilla mounts (horses, donkeys, camels, boats, minecarts) AND modded vehicles (cars, trucks, planes via Forge/NeoForge item handler capabilities). Auto-scans approaching vehicles, checks driver/passenger documents and vehicle trunks/saddlebags for configurable contraband, logs passages, triggers nearby alarms, and opens via Redstone or Border Guard NPCs.
- **3D Courier Drone (`signedsealed:courier_drone`):** deployable animated 3D quadcopter with spinning rotors that visibly carries your Envelope or 3D Parcel underneath, flies into the sky and delivers directly to online players (or to their mailbox if offline/in another dimension), then returns to your inventory.
- **Real-World Postage Stamps & 16×16 Stamp Designer (`signedsealed:postage_stamp`):** includes 12 iconic historical stamps (*Penny Black*, *Inverted Jenny*, *Sputnik-1*, *Treskilling Yellow*, *Apollo 11*, *Mt. Fuji & Sakura*, *Eiffel Tower*, *Basel Dove*, *British Guiana 1c*, *German Posthorn*, *First Russian Stamp 1857*, *Air Mail*) plus an interactive 16×16 pixel-art editor with server-wide custom catalog (accessible by right-clicking a stamp or via OfficeOS 98). Affix stamps onto Envelopes & Parcels!
- **Mail Parcels (`signedsealed:parcel`):** full 3D models (empty, tied with twine + dynamically colored 3D wax seal, and tampered/broken) — pack arbitrary items (up to 6 slots / 64 weight, anti-nesting), choose wax seal color (tamper-evident HMAC protection showing who sealed and who broke the seal), affix postage stamps, send through any mailbox or Courier Drone, and unpack with right-click.
- **Advancements:** full Signed & Sealed advancement tab with 12 milestones (*Bureaucrat*, *Papers, Please*, *Counterfeiter*, *Postmaster*, *Parcel Delivery*, *Editor-in-Chief*, *Border on Lockdown*, *Archivist*, *Approved & Stamped*, *Red Alert!* and more).
- **Clippy Paperclip Assistant in OfficeOS 98:** animated retro paperclip helper offering contextual newcomer tips and a humorous Easter egg when carrying forgery gear (toggleable anytime from the bubble or taskbar).
- **Permanent deletion of annulled registry entries:** admins can now permanently delete any already-annulled document or passport in the Admin Panel Registry tab, or purge all annulled entries at once with confirmation.
- Network protocol bumped to `2.6` (clients and servers must both be on `2.6.x`).
- Full English, Russian and German translations for all new blocks, items, entity, advancements and UI screens.

---

## Русский

**Окно КПП со ставней**
- Новое пограничное окошко в стиле *Papers, Please* с опускающейся металлической ставней (открыто/закрыто) и двусторонним лотком передачи документов.
- Когда окно открыто, посетитель может положить паспорт, документ, конверт, газету или папку в лоток — предмет виден в 3D прямо на полке, а инспектор с другой стороны забирает его, ставит печать и кладёт обратно.
- `Shift + ПКМ` пустой рукой (или редстоун-сигнал) опускает и поднимает ставню со звуком металлической шторы.
- Рецепт: железные слитки, стеклянные панели и железные прутья.

**Тревожная сигнализация**
- Новый настенный маячок с красным фонарём в защитной клетке и рупором сирены.
- Включается ПКМ (с защитой владельца), редстоуном или автоматически от Пограничника НПС.
- Светится в темноте (`14`), циклично включает звук сирены и выдаёт сигнал редстоуна (`15`) — можно связывать несколько сирен или автоматически захлопывать окна КПП.
- Рецепт: железные слитки, редстоун и нотный блок.

**Стол инспектора**
- Новый рабочий стол с подставкой на 4 печати, штемпельной подушкой и зоной на 6 бумаг.
- Печати стоят вертикально на столешнице в 3D с реальным цветом чернил; документы, паспорта, конверты и газеты лежат стопкой на бюваре с отображением верхней страницы.
- ПКМ с печатью или бумагой сразу кладёт предмет на стол; ПКМ пустой рукой открывает интерфейс стола, где можно забирать предметы, настраивать доступ и **в один клик проштамповать** верхний документ любой печатью со стола.
- Рецепт: доски и сундук.

**Настраиваемый Пограничник НПС**
- Новый НПС для КПП (крафт: золото, железо, бумага). ПКМ по блоку выставляет пограничника лицом к игроку.
- Игроки предъявляют ему паспорт, удостоверение, билет, документ или пропуск через ПКМ.
- **Полный 4-вкладочный интерфейс настройки** (владелец/участники через `Shift + ПКМ` пустой рукой):
  - **Пост:** имя/должность, 4 формы (оливковая, синяя таможня, тёмная охрана, пустынная хаки), фиксация на месте, неуязвимость, список доступа (`@Организация`), кнопка снятия с поста.
  - **Правила:** виды документов, фильтр, зона пропуска, обязательная печать/виза, проверка подлинности и подделок, проверка срока действия, режим «только владелец», режим (проверять / компостировать / забирать).
  - **Реплики:** полностью настраиваемые фразы приветствия, одобрения, отказа и тревоги при подделке.
  - **Реакции и журнал:** авто-открытие ближайших турникетов/дверей/окон КПП при одобрении, запуск ближайших сигнализаций и закрытие ставней при отказе/подделке, длительность сигнала 1–30 с и журнал последних проверок.

**Прочее**
- **Шлагбаум КПП с проверкой транспорта (`signedsealed:barrier_gate`):** анимированная 3D-стрела (2–5 блоков) с физической коллизией, останавливающая ванильный транспорт (лошадей, ослов, верблюдов, лодки, вагонетки) и автомобили/технику из модов. Автоматически проверяет подъехавший транспорт, документы водителя/пассажиров и досматривает багажник/инвентарь на настраиваемую контрабанду, ведёт журнал проездов, включает сирену и открывается от редстоуна или Пограничника НПС.
- **3D Курьер-дрон (`signedsealed:courier_drone`):** летающий квадрокоптер с вращающимися винтами, который несёт на подвесе реальную 3D-посылку или письмо, взлетает и доставляет груз прямо к получателю в сети (или в его почтовый ящик, если он оффлайн), после чего возвращается отправителю.
- **Реальные почтовые марки и редактор марок 16×16 (`signedsealed:postage_stamp`):** 12 культовых марок из реальной жизни (*Чёрный пенни*, *Перевёрнутая Дженни*, *Спутник-1*, *Жёлтый трёхскиллинговик*, *Аполлон-11*, *Фудзи и Сакура*, *Эйфелева башня*, *Базельская голубка*, *Британская Гвиана*, *Немецкий почтовый рожок*, *Первая русская марка 1857*, *Авиапочта*) + пиксель-арт редактор 16×16 с общим каталогом марок игроков (открывается ПКМ по марке или в «КанцОС 98»). Марки клеятся на конверты и посылки!
- **Посылки почтой (`signedsealed:parcel`):** полноценные 3D-модели (пустая коробка, запечатанная с бечёвкой и 3D-сургучом нужного цвета, и вскрытая) — отправка любых предметов в картонной коробке через почтовый ящик или Курьер-дрон, GUI упаковки на 6 слотов с лимитом веса (64) и защитой от вложенности, сургучная пломба с проверкой целостности и фиксацией вскрытия, наклейка почтовых марок, распаковка ПКМ.
- **Ачивки (достижения Minecraft):** собственная вкладка достижений *Signed & Sealed* с 12 наградами («Бюрократ», «Papers, Please», «Фальшивомонетчик», «Почтмейстер», «Служба доставки», «Главред», «Граница на замке», «Архивариус», «Печать одобрена», «Боевая тревога!» и др.).
- **Скрепка-помощник в «КанцОС 98»:** анимированная ретро-скрепка с контекстными подсказками для новичков и пасхалкой («Похоже, вы пытаетесь подделать паспорт. Помочь?»), полностью отключаемая в облачке или на панели задач.
- **Удаление аннулированных записей реестра:** в панели администрации (вкладка «Реестр») у аннулированных паспортов и документов появилась кнопка «Удалить навсегда» (с подтверждением), а также кнопка «Очистить аннулированные» для массовой уборки тестовых записей.
- Сетевой протокол обновлён до `2.6` (клиент и сервер должны быть на `2.6.x`).
- Полный перевод на русский, английский и немецкий языки.
