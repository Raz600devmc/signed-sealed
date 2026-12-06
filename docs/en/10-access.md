# 10. Access control: ticket gates and document readers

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
| Signal | 1–10 seconds |
| Lock and allowed list | As on every block |

The gate refuses tickets that are invalid (revoked, forged, missing from the registry), already punched, or not matching the filter.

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
- this kind of document isn't accepted, or it doesn't match the filter.

## Example: a warehouse pass

1. City hall issues a document from the **Pass** template. In "Details" they set the holder to `Alex`, the zone to `Warehouse` and an expiry date.
2. A reader at the warehouse door accepts "Documents & passes", with zone `Warehouse` and mode "Check only".
3. Alex presents the pass, the reader sends a signal, and the door opens. A pass that belongs to someone else, has expired or was revoked won't work.

---

## Border checkpoints (2.6)

### Border Shutter Window (`signedsealed:shutter_window`)
*Papers, Please*–style checkpoint booth window with a rolling steel shutter and two-sided document pass-through tray.
- When open, visitors can place a passport, document, envelope, newspaper or folder onto the counter (visible in 3D); the inspector picks it up from the other side, stamps it, and slides it back.
- `Shift + right-click` with an empty hand (owner/allowed) or a **redstone signal** toggles the shutter.

### Checkpoint Alarm (`signedsealed:alarm`)
Wall-mounted flashing red beacon and siren horn. Toggled by right-click, redstone, or automatically by a Border Guard NPC / Barrier Gate. Emits light (`14`), loops a siren sound, and outputs redstone (`15`) to chain alarms or lock down nearby shutters.

### Inspector's Desk (`signedsealed:inspector_desk`)
Wooden desk with an upright **4-slot stamp rack** (showing each stamp's real ink color in 3D), a **6-slot paper blotter**, and built-in border verdict stamps (**ENTRY** / **EXIT** / **DENIED**).
- Right-click with a stamp or paper to place it straight onto the desk.
- Right-click empty-handed to manage items, configure lock/access, or **quick-stamp** the top document on the desk with one click.

### Customizable Border Guard NPC (`signedsealed:border_guard`)
Right-click a block to post a guard facing you. Travelers right-click the guard with a passport, ID card, ticket or document for inspection.
- **Configuration** (`Shift + right-click` empty-handed, 4 tabs):
  - **Post:** custom name/title, 4 uniform skins, stationary/invulnerable toggles, co-admin access (`@Organization`), dismiss button.
  - **Rules:** accepted document types, filter, pass zone, required stamp/visa, authenticity & expiry checks, holder-only mode, and check / punch / keep modes.
  - **Dialogue:** editable greeting, approval, denial, and forgery alert phrases.
  - **Actions & Log:** auto-open nearby ticket gates, doors, barrier gates, and shutters on approval; trigger nearby alarms and close shutters on denial/forgery; inspection log.

### Checkpoint Barrier Gate & Vehicle Inspection (`signedsealed:barrier_gate`)
Motorized barrier pedestal with an animated 3D striped boom arm (**2–5 blocks wide**) and solid collision that stops vanilla mounts (horses, donkeys, camels, boats, minecarts) and modded vehicles (cars, trucks, planes via `IItemHandler` capability).
- Auto-scans approaching mounted players, checks driver documents, and searches driver inventory, passengers, and vehicle trunks/saddlebags for configurable **contraband**.
- Opens via redstone, manual owner toggle, or an adjacent Border Guard NPC; can trigger nearby alarms on forgery or contraband detection.
- `Shift + right-click` empty-handed (owner) opens settings and the passage log.
