# 6. Mail

[← Passports](05-passports.md) · [Contents](README.md) · [Next: Newspapers →](07-newspapers.md)

## Envelope and letter

1. Craft an **Envelope** (5 paper → 2 envelopes) and **right-click** with it.
2. Write the letter and enter the **recipient**.
3. **Attachments:** up to **3** documents, passports or newspapers. Hold the attachment in your off hand and press "Put in from other hand".
4. **Seal it with wax** (you need Sealing Wax in your inventory). Once sealed, the letter can't be changed.

### Sealing wax and impressions
- **Sealing Wax:** honeycomb + red dye (makes 4).
- If you have an **organization stamp** in your inventory, its impression is pressed into the wax. A personal stamp doesn't work for this.
- If the envelope is opened, the wax is **broken**, and the recipient will see it.
- An unsealed envelope is marked: "anyone could have read it".

## Sending: the mailbox

The **Mailbox** (`III` / `ICI` / ` I `: iron and a chest) is the block that sends and receives letters.

- Walk up to any mailbox with the letter in hand and **right-click** to send it.
- The recipient collects mail **from any mailbox**.
- On login, players get a notice when letters are waiting.

## Several recipients and mailing lists

The recipient field accepts:

| Entry | Who gets it |
|---|---|
| `Alex, Sam` | Several players — names separated by commas |
| `@CityHall` | Every member of the organization |
| `@list_name` | A saved mailing list |
| `@subscribers` | A newspaper's subscribers (only when mailing a newspaper) |

Names and lists are suggested as you type. Mass mailing to many people needs `signedsealed.mail.mass` (OP only by default).

**Mailing lists:** `/seal mail lists` lets you create and rename lists and add people.

## Delivery receipts

The sender is notified when the letter is **picked up** from a mailbox, so you know an important document arrived.

## Alternative: the computer inbox

You can also send documents without envelopes through a [computer](08-office.md#inbox): originals or certified copies, with an optional signature request.

## Mail parcels (`signedsealed:parcel`)

Cardboard parcels let you mail **arbitrary items** (up to **6 slots** and **64 total weight**; shulker boxes, bundles, and nested parcels are disallowed).

1. Hold an empty parcel and **right-click** to open the packing screen.
2. Add items from your inventory, enter a **single recipient**, an optional note, and choose a **wax seal color**.
3. Press **"Seal with wax"** (uses 1 Sealing Wax). The wax seal is HMAC-protected and records who sealed and who broke it.
4. Send the sealed parcel via any **Mailbox** or a **Courier Drone**. The recipient unpacks it with **right-click**.

## Postage stamps & 16×16 designer (`signedsealed:postage_stamp`)

- Right-click a blank stamp (or open **"Postage Stamps"** in OfficeOS 98) to launch the **16×16 pixel-art designer** and a catalog of **12 iconic historical stamps** (*Penny Black*, *Inverted Jenny*, *Sputnik-1*, *Apollo 11*, *First Russian Stamp 1857*, and more).
- Save custom artwork to the **shared server catalog** or print it directly (costs 1 paper).
- Affix up to **6 stamps** onto an envelope or parcel: hold the envelope/parcel in your off hand and right-click with the stamp, or select a stamp directly inside the envelope/parcel GUI and click anywhere on its surface.

## Courier Drone (`signedsealed:courier_drone`)

Deployable animated 3D quadcopter for express air delivery of envelopes and parcels:

1. **Right-click a block** to deploy the drone.
2. Load an envelope or parcel (right-click the drone with the item, or via its GUI) and enter the recipient's name.
3. Launch it: the drone flies into the sky and delivers directly to the recipient if they are online in the same dimension, or drops it into their **mailbox** if offline / in another dimension, then returns to your inventory.
4. `Shift + right-click` an idle drone to pick it back up.
