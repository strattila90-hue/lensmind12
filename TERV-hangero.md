# Hangerő-szabályzás – hibajavítás és új dizájn

## A hiba oka
1. **A görgethető panel elvette az érintést.** A távirányító egy `ScrollView`-ban van. Ha a hangerő gombot
   nyomva tartva az ujj kicsit is elmozdult, a panel görgetésnek vette, a gomb `ACTION_CANCEL`-t kapott,
   és az ismétlés leállt. Rövid koppintásnál ilyenkor egyáltalán nem ment ki jel.
2. **Késleltetett első jel.** A gomb csak felengedéskor küldött, nyomva tartásnál pedig 420 ms-ig semmi
   nem történt. Lassúnak, „nem reagál”-nak tűnt.
3. **Akadozó ismétlés.** A `ConsumerIrManager.transmit()` blokkol, amíg a jel kimegy (Sony-nál ~120 ms),
   és a UI szálon futott. Nyomva tartásnál a felület akadt, az ismétlés egyenetlen lett.

## Javítás
- `requestDisallowInterceptTouchEvent(true)` lenyomáskor: a panel nem veheti el a gombot.
- Ismétlő gombok (hangerő, csatorna, fényerő) **lenyomáskor azonnal** küldenek, 400 ms után 180 ms-onként ismételnek.
- Az IR küldés külön szálon fut. Ha nyomva tartásnál az előző jel még megy, az újat kihagyja: nem torlódik fel,
  elengedéskor azonnal leáll.

## Új dizájn (TV mód)
```
            [ BE / KI ]
 ┌───────┐  ┌─────────┐  ┌───────┐
 │   +   │  │ Némítás │  │   +   │
 │HANGERŐ│  ├─────────┤  │CSATORNA│
 │   −   │  │ Főmenü  │  │   −   │
 └───────┘  └─────────┘  └───────┘
        [ TV márka ]
          [ kurzor ]
          [ Vissza ]
```
- Új `RockerKey`: függőleges billenőgomb, mint a valódi távirányítókon. Felső fele +, alsó fele −.
- Az ujj a két fél között átcsúsztatható. A lenyomott fél felizzik, a LED-pöttyök minden küldésnél felvillannak.
- A csatornaváltó ugyanez a billenőgomb (zöld), a Némítás és a Főmenü középre került.

## Ellenőrzés telefonon
1. Rövid koppintás a HANGERŐ + / − részre: egy lépés.
2. Nyomva tartás: azonnal egy lépés, majd egyenletes ismétlés. Elengedésre azonnal leáll.
3. Nyomva tartás közben kicsit mozdítsd el az ujjad: az ismétlés nem szakad meg.
4. Nyomva tartva csúsztasd az ujjad a + részről a − részre: irányt vált.
