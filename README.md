# Parasite Tools

Mod Minecraft Java **26.3 NeoForge**, versione **1.0.5**.
Strumenti vivi che evolvono in base a come li usi, con bonus reali e
difetti reali. Design: occhio, vene e bagliore del colore della
variante. **Niente tentacoli.**

## Seme Parassita

Loot bonus nelle casse (loot modifier `neoforge:add_table`, tabelle
vanilla intatte):

| Struttura | Probabilità |
|---|---|
| Città antiche | 25% |
| Dungeon | 8% |
| Fortezze del Nether | 8% |
| Trial chambers | 6% |
| Mineshaft | 4% |
| Bastioni | 4% |

## Innesto (tavolo di forgiatura)

1. Slot stampo: **Seme Parassita**
2. Slot base: **la tua spada / piccone / ascia** (tag vanilla, anche modded)
3. Slot aggiunta: **frammento di eco**

Ricetta smithing personalizzata: conserva incantamenti, nome, usura e
tutti i componenti dell'attrezzatura originale, aggiunge solo lo stato
parassita **Dormiente** (contatori a zero). Lo strumento resta lo stesso
item; l'aspetto cambia via proprietà item-model `parasite_visual`
(range_dispatch) per ferro/diamante/netherite.

## Progressione

- **25** azioni nel contesto: la variante si blocca per sempre
  (la prima soglia raggiunta vince).
- **75** azioni della variante: **Risvegliato** (stadio 1).
- **200** azioni della variante: **Apex** (stadio 2).

Effetti scalati: variante bloccata ma Dormiente = metà potenza,
Risvegliato = piena, Apex = 1,6× (bonus e difetti).

## Varianti

### Spada
- **Ombra** (uccisioni al buio, luce ≤7): visione notturna impugnandola
  (da Risvegliato), +10/20/32% danno al buio. Difetto: −7,5/15/24%
  danno alla luce piena del sole.
- **Inferno** (uccisioni nel Nether): accende i bersagli, +5/10/16%
  danno, resistenza al fuoco impugnandola (da Risvegliato, non in
  acqua/pioggia). Difetto: bagliore che attira mob ostili entro
  24/32 blocchi, −10/20/32% danno in acqua/pioggia.
- **Sangue** (uccisioni totali): ruba-vita 6/12/19% del danno.
  Difetto: consuma fame impugnandola; da Risvegliato, se non uccidi
  per 5 minuti consuma molta più fame.

### Piccone
- **Profondità** (blocchi sotto Y0): +15/30/48% velocità di scavo
  sotto Y0. Difetto: bagliore attira mob nelle caverne.
- **Nether** (blocchi nel Nether): +17,5/35/56% velocità nel Nether.
  Difetto: −7,5/15/24% velocità fuori dal Nether, bagliore attira mob.
- **Fortuna** (minerali rari rotti): 7,5/15/24% di un drop extra dai
  minerali, +5/10/16% velocità di scavo. Difetto: bagliore attira mob.

### Ascia
- **Selva** (tronchi tagliati): +15/30/48% velocità di scavo/taglio.
- **Inferno** (blocchi nel Nether): come la spada Inferno in combattimento.
- **Sangue** (uccisioni totali): come la spada Sangue.

Da Apex, impugnare qualsiasi strumento parassita consuma fame extra.

## Tooltip e messaggi

Tooltip IT/EN: stadio, variante, progresso verso blocco/prossimo
stadio, bonus e difetto. Messaggio a schermo quando la variante si
blocca e quando sale di stadio.

## Comando debug (solo OP)

- `/parasite seed` — dà un Seme Parassita
- `/parasite add <dark|nether|total|deep|rare|logs> <quantità>` —
  aggiunge uso allo strumento impugnato attraverso la progressione vera

## Test in gioco

1. Metti il jar di `dist/` in `mods` (NeoForge 26.3), avvia un mondo.
2. `/parasite seed`, prendi una spada di ferro (incantala e rinominala
   per verificare la conservazione), un frammento di eco.
3. Tavolo di forgiatura: seme, spada, frammento → spada Dormiente,
   stesso nome/incantamenti/usura, tooltip parassita.
4. `/parasite add dark 25` → variante Ombra bloccata; `add dark 50`
   → Risvegliato; `add dark 125` → Apex. Controlla aspetto, visione
   notturna al buio, tooltip.
5. Ripeti con piccone (`deep`) e ascia (`logs`).

## Limiti noti

- Non provata in gioco nella VM: compilata contro API reali 26.3,
  verifiche statiche sul jar. Test in gioco di Nicola.
- Aspetto per variante/stadio solo per spade/picconi/asce di ferro,
  diamante e netherite (override dei loro item model vanilla);
  strumenti modded innestabili via tag, ma aspetto vanilla + bagliore
  incantamento + particelle colorate.
- Texture pixel-art generate da script, semplificate rispetto ai
  concept: occhio e vene leggibili, niente tentacoli.
- Velocità di scavo via attributo `block_break_speed`: vale per ogni
  blocco mentre la condizione è attiva (profondità/dimensione), non
  solo per il tipo di blocco della variante.
- Multiplayer: logica server-side, test con secondo giocatore da fare.

## Suoni, particelle e obiettivi

- Particelle del colore della variante impugnando lo strumento
  (più intense a ogni stadio; da Dormiente niente).
- Suoni vanilla per variante: uccisioni sempre, colpi e blocchi
  ogni tanto, volume basso. Drop extra Fortuna con tintinnio.
- Albero obiettivi dedicato: 20 obiettivi con loghi dei modelli
  veri (seme, innesto, varianti, stadi, imprese).
