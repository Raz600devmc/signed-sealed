# 10. Access control, electronic queues & border checkpoints

[← Organizations](09-organizations.md) · [Contents](README.md) · [Next: Forgery →](11-forgery.md)

Both blocks emit a **redstone signal** when access is granted, so you can wire them to doors, pistons or gates.

## Ticket gate

Recipe: ` R ` / ` I ` / `III` — redstone and iron.

It accepts **tickets only**. Walk up and **right-click** with a ticket in hand.

**Settings** (Shift + right-click with an empty hand, owner):

| Setting | Meaning |
|---|---|
| Name | Written into the punch mark on the ticket |
| Filter | Comma-separated words. A ticket matches if any of them appears in its template name, organization or ID. Empty means any ticket |
| Mode | **Punch** (one pass per ticket) · **Keep ticket** · **Check only** |
| Direct fare | Optional: any item-currency ID (default `minecraft:emerald`) and price — allows direct paid entry without a ticket; earnings are stored in the vault |
| Signal | 1–10 seconds |
| Lock and allowed list | As on every block |

The gate refuses tickets that are invalid (revoked, forged, missing from the registry), already punched, not matching the filter, or if the player is listed in the **OfficeOS 98 Wanted DB** (also triggers nearby alarms).

## Document reader

Recipe: `IGI` / `IRI` / `IPI` — iron, glass pane, redstone, paper.

It accepts **passports, ID cards, tickets and documents** (for example passes) and keeps a **log** of the last 12 attempts.

**Settings:**

| Setting | Meaning |
|---|---|
| Accepts | Checkboxes: Passports / ID cards / Tickets / Documents & passes |
| Filter | Comma-separated words, matched against the template, organization, number, holder and subject |
| **Zone** | For example `Warehouse`. Only a **document** whose "Details" tab lists this zone gets through |
| Holder only | The document must be issued to the person presenting it (on by default) |
| Mode | **Check only** · **Punch (single use)** · **Keep the document** |
| Signal | 1–30 seconds |

**Reasons for refusal:**
- the document is invalid, expired or issued to someone else;
- there is no access to the zone;
- it is a copy (the original is needed) or a draft;
- this kind of document isn't accepted, or it doesn't match the filter;
- the player is flagged in the **Wanted DB** (triggers nearby alarms).

## Example: a warehouse pass

1. City hall issues a document from the **Pass** template. In "Details" they set the holder to `Alex`, the zone to `Warehouse` and an expiry date.
2. A reader at the warehouse door accepts "Documents & passes", with zone `Warehouse` and mode "Check only".
3. Alex presents the pass, the reader sends a signal, and the door opens. A pass that belongs to someone else, has expired or was revoked won't work.

---

## Border checkpoints & electronic queues (2.6 — 3.0)

### Border Shutter Window & Intercom (`signedsealed:shutter_window`)
*Papers, Please*–style checkpoint booth window with a rolling steel shutter, two-sided document pass-through tray, and a **built-in Intercom** on the right pillar.
- When open, visitors can place a passport, document, envelope, newspaper or folder onto the counter (visible in 3D); the inspector picks it up from the other side, stamps it, and slides it back.
- `Shift + right-click` the frame/tray empty-handed (owner/allowed) or a **redstone signal** toggles the shutter.
- **Checkpoint Intercom (right-hand pillar):**
  - **Right-click the right pillar (owner/staff):** toggles the intercom ON/OFF (**green** LED = live transmission, **red** = muted).
  - **Right-click the right pillar (visitor):** rings the **checkpoint service bell** to call the inspector (works even when the shutter is closed!).
  - **Optional Simple Voice Chat integration** (zero hard dependency): when Simple Voice Chat (`2.5.0+`) is installed, voices near an active window pass through real-time studio DSP (`310–3200 Hz` speaker bandpass, presence EQ, soft compression, warm analog saturation) and are emitted in open air on the opposite side of the window. Behind a closed shutter with intercom OFF, speech is naturally muffled through steel.
  - **Solo echo self-test & diagnostics:** press **`Shift + right-click` on the right intercom pillar** or run **`/seal intercom test`** to hear your own DSP-processed voice live from the 3D window speaker even in singleplayer (speak via Simple Voice Chat PTT / voice activation). Run **`/seal intercom`** for live diagnostics.

### Electronic Queue System (`signedsealed:queue_terminal` + `signedsealed:queue_display`)
A full ticket-queue system for city halls, banks, ministries, and border waiting rooms:

- **Queue Ticket Kiosk (`queue_terminal`, `1×2×1` multi-block):**
  - Visitors **right-click** to print a numbered paper ticket (`A-01`, `A-02`, ... `99`); the server tracks the holder's name.
  - `Shift + right-click` (owner) cycles the queue channel (`A`, `B`, `C`, `D`).
- **Resizable LED Queue Display (`queue_display`):**
  - **`Shift + right-click` empty-handed** (owner/allowed) opens the config screen: **4 sizes** (**`1×1`**, **`2×1`**, **`3×1`**, **`2×2`** hall board with a live 3-row call history!), queue channel, window number, custom header title, **4 LED color themes**, reset (`00`), lock, and allowed list.
  - **Calling the next ticket (3 ways):**
    1. **Right-click the LED Display** (owner/allowed).
    2. Click **`🔔 Call Next`** inside the display's config screen.
    3. Click **"Next! (Queue)"** right inside the **Inspector's Desk** (automatically links to the nearest display within 12 blocks).
  - Calling advances all displays on that channel, rings the service bell, flashes the LED board, and sends a chat + actionbar alert to players in the hall and directly to the ticket holder.

### Checkpoint Alarm (`signedsealed:alarm`)
Wall-mounted flashing red beacon and siren horn. Toggled by right-click, redstone, or automatically by a Border Guard NPC / Barrier Gate / Reader / Ticket Gate on forgery, contraband, or a **Wanted DB** match. Emits light (`14`), loops a siren sound, and outputs redstone (`15`) to chain alarms or lock down nearby shutters.

### Inspector's Desk (`signedsealed:inspector_desk`)
Wooden desk with an upright **4-slot stamp rack** (showing each stamp's real ink color in 3D), a **6-slot paper blotter**, built-in border verdict stamps (**ENTRY** / **EXIT** / **DENIED**), and a **"Next! (Queue)"** button for electronic queue dispatch.
- Right-click with a stamp or paper to place it straight onto the desk.
- Right-click empty-handed to manage items, configure lock/access, call the next queue ticket, or **quick-stamp** the top document on the desk with one click.

### Customizable Border Guard NPC (`signedsealed:border_guard`)
Right-click a block to post a guard facing you. Travelers right-click the guard with a passport, ID card, ticket or document for inspection.
- **Configuration** (`Shift + right-click` empty-handed, 4 tabs):
  - **Post:** custom name/title, 4 uniform skins, stationary/invulnerable toggles, co-admin access (`@Organization`), dismiss button.
  - **Rules & Visa Fee:** accepted document types, filter, pass zone, required stamp/visa, authenticity & expiry checks, holder-only mode, check / punch / keep modes, optional **visa / entry fee** in any item currency + revenue vault, and automatic **Wanted DB** enforcement.
  - **Dialogue:** editable greeting, approval, denial, and forgery alert phrases.
  - **Actions & Log:** auto-open nearby ticket gates, doors, barrier gates, and shutters on approval; trigger nearby alarms and close shutters on denial/forgery/wanted; inspection log.

### Checkpoint Barrier Gate, Vehicle Inspection & Tolls (`signedsealed:barrier_gate`)
Motorized barrier pedestal with an animated 3D striped boom arm (**2–5 blocks wide**) and solid collision that stops vanilla mounts (horses, donkeys, camels, boats, minecarts) and modded vehicles (cars, trucks, planes via `IItemHandler` capability).
- Auto-scans approaching mounted players, checks driver documents and the **Wanted DB**, collects an optional **passage toll** (any item currency + revenue vault), and searches driver inventory, passengers, and vehicle trunks/saddlebags for configurable **contraband**.
- Opens via redstone, manual owner toggle, or an adjacent Border Guard NPC; can trigger nearby alarms on forgery, contraband, or wanted status.
- `Shift + right-click` empty-handed (owner) opens settings, cash vault, and the passage log.
