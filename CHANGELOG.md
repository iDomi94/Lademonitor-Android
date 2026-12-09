# Changelog

## 1.17

- **Neues Tool „Datenqualität“** ganz oben in Tools (Server-Modus, ab Server
  0.59.0): zeigt wie die Web-Seite, warum Zahlen fehlen oder schief sein
  könnten – fehlender oder rückwärts laufender km-Stand, fehlende kWh,
  unplausible Werte (SoC gesunken, Verbrauch unter 8 oder über 40 kWh/100 km,
  Preis über 1,50 €/kWh), mögliche Dubletten, hängende offene Vorgänge der
  Quellen und fehlende Stammdaten.
- Ein Tipp auf einen Fund öffnet den Ladevorgang. Dubletten lassen sich
  zusammenführen („Diesen behalten“, mit Rückgängig), hängende Vorgänge
  verwerfen, jede Prüfung als geprüft markieren. Auf einem älteren Server steht
  dort „Benötigt Server 0.59.0 oder neuer“.

## 1.16

- **Neues Tool „Wann du lädst“**: ein Raster aus Wochentag und Uhrzeit zeigt,
  wann du meistens mit dem Laden anfängst. Je dunkler ein Feld, desto öfter.
  Filter für Zeitraum (letzte 12 Monate oder alles), AC/DC und Fahrzeug,
  darunter die drei häufigsten Zeiten. Importierte Ladevorgänge ohne Uhrzeit
  zählen nicht mit und werden genannt. Rechnet auf dem Gerät, auch im
  Local-Only-Modus, und braucht keinen neueren Server.
- **Ladekurve** (Server-Modus, ab Server 0.60.0): in der Detailansicht eines
  Ladevorgangs steht die Ladeleistung, umschaltbar „Über die Zeit“ (mit dem
  Akkustand als zweiter Linie) oder „Über den Akkustand“. Dazu Spitze, Ø und
  woher die Messpunkte stammen.
- **Dashboard: Ladekurve nach Akkustand**, DC und AC getrennt. Jeder Punkt ist
  eine Ladung bei einem Prozent Akkustand, die Linie das Mittel je 5 %. Auf
  einem älteren Server steht dort „Benötigt Server 0.60.0 oder neuer“.

## 1.15

- **Gesamtkosten im Dashboard**: Gutschriften wie die THG-Quote wachsen
  jetzt von einer Nulllinie aus nach links, Kosten nach rechts, beide im
  selben Maßstab. Der Betrag einer Gutschrift steht in Grün.

## 1.14

- **Gutschriften für Ladeanbieter**: unter „Grundgebühren & Gutschriften“
  lässt sich jetzt ein Rabatt oder Gutschein eintragen, z. B. 5 € von EnBW.
  Er wird wie eine Grundgebühr nach kWh umgelegt, nur abgezogen, und senkt so
  Gesamtkosten, Preis je kWh und Kosten je 100 km.
- **Verteilen auf**: einmalige Beträge zählen auf eine Ladung (die nächste
  Ladung des Anbieters ab dem Datum), eine Anzahl Monate oder einen Zeitraum
  bis zum Enddatum.
- In der Liste steht eine Gutschrift als „− 2,00 € Gutschrift“ unter dem
  Preis, im Dashboard als „davon … Gutschriften“.
- Braucht Lademonitor-Server 0.56.0. Auf älteren Servern bleibt die Auswahl
  sichtbar, ist aber gesperrt. Im Local-Only-Modus geht es immer.
  Datenbank-Migration 12 → 13.

## 1.13

- **„Lädt gerade“ wie die übrigen Ladevorgänge**: Fahrzeug, Anbieter und
  Ort, SoC und Kilometerstand, der Ladebalken mit den roten Markierungen aus
  den Ladebalken-Einstellungen und rechts kWh, Gesamtpreis und Preis je kWh.
  Die roten Markierungen erscheinen auch auf der Karte im Dashboard.
- **Preisschätzung** (mit ~ gekennzeichnet): der letzte Preis des Anbieters
  am erkannten Ladeort, sonst dein Durchschnittspreis („Ø-Preis geschätzt“).
  Braucht Lademonitor-Server 0.55.0, auf älteren Servern steht dort ein
  Hinweis.

## 1.12

- **Neues App-Symbol und Logo**: eine Ladesäule, per Kabel mit einem Auto
  verbunden, auf dem eine Batterie den Ladestand zeigt – dasselbe Motiv wie
  in der iOS-App, der Weboberfläche und Home Assistant. Gilt für das
  Startbildschirm-Symbol, den Erststart-Bildschirm und das Store-Bild.
- **Themensymbole**: Ab Android 13 färbt das System das Symbol auf Wunsch
  passend zum Hintergrundbild ein.

## 1.11

- **Anmelden schlug bei bestätigter E-Mail-Adresse fehl** („No JsonAdapter
  for class java.lang.Long annotated @ServerDate …“). Datumsfelder, die leer
  sein dürfen, konnte die App gar nicht lesen – betroffen war vor allem das
  Bestätigungsdatum der E-Mail-Adresse in der Login-Antwort.
- **Verständlichere Fehlermeldungen**: statt technischer Texte mit Klassen-
  und Paketnamen steht dort jetzt, was los ist (Server nicht erreichbar,
  Server antwortet nicht, Antwort passt nicht zur App-Version, Fehler auf dem
  Server). Die Details landen nur noch im Geräte-Log.
- **Reifen offline**: Reifenwechsel und Profilmessungen lassen sich jetzt
  auch ohne Netz eintragen, ändern und löschen. Die Eingabe wartet in der
  Reifen-Ansicht unter „Wartet auf Upload“ und geht beim nächsten Abgleich
  mit dem Server hoch. Ohne Netz zeigt die Ansicht den zuletzt geladenen
  Stand.
- **Keine doppelten Einträge mehr nach einem Funkloch**: Kam ein neuer
  Ladevorgang (oder ein anderer neuer Eintrag) beim Server an, die Antwort
  aber nicht zurück, lud die App ihn beim nächsten Abgleich noch einmal hoch.
  Ab Server 0.51.0 erkennt der Server die Wiederholung; mit einem älteren
  Server ändert sich nichts. Gleiches Verhalten wie iOS 1.18.0.

## 1.10

- **Dashboard: Ø Verbrauch passt jetzt auch bei kurzen Zeiträumen** wie
  „Monat bis jetzt“. Er ist der nach km gewichtete Durchschnitt der Werte,
  die auch in der Liste stehen. Vorher zählten nur die kWh ab der zweiten
  Ladung im Zeitraum, egal wie voll der Akku danach war – zwei Ladungen mit
  19,4 und 20,6 kWh/100 km ergaben so 29,5.
- Preis je 100 km = Ø Verbrauch × Ø Preis je kWh (inkl. Grundgebühren).
- Gefahrene Kilometer zählen ab dem letzten Kilometerstand vor dem Zeitraum
  (wie im Rückblick), bei mehreren Fahrzeugen je Fahrzeug addiert.
- Der Monatsverbrauch im Diagramm berücksichtigt beim ersten Ladevorgang im
  Zeitraum jetzt auch dessen Vorgänger. Gleiches Verhalten wie iOS 1.16.1
  und Server 0.49.1.
- **THG-Quote eintragen**: neue Kostenkategorie „THG-Quote“ (Fahrzeug →
  Kosten). Sie zählt als Gutschrift negativ für das Kalenderjahr ihres
  Datums, gleichmäßig auf die Monate verteilt – 300 € sind 25 € pro Monat in
  Gesamtkosten, Kosten je km und Jahresübersicht. Wurde das Auto erst im
  Laufe des Jahres gekauft oder geleast, verteilt sie sich auf die Monate ab
  dann. „Jährlich“ trägt sie für jedes Folgejahr ein.
- Neue Funktionen, die einen neueren Server brauchen, bleiben auf einem
  älteren Server sichtbar, sind aber gesperrt („Benötigt Server 0.50.0 oder
  neuer“). Die App liest die Server-Version bei jedem Abgleich, im
  Nur-lokal-Modus ist nichts gesperrt. Gleiches Verhalten wie iOS 1.17.0.

## 1.9

- **Kosten auf längere Zeiträume verteilen**: im Kostenformular „Auf
  längeren Zeitraum verteilen“, Dauer in Monaten oder Jahren. Reifen für
  800 € auf 4 Jahre zählen dann mit 16,67 € je Monat in Gesamtkosten, Kosten
  je km und Jahresübersicht – Monat für Monat ab dem Kaufdatum, statt alles
  im Kaufmonat. Bei jährlichen Zahlungen wird jede Zahlung für sich verteilt
  (Versicherung auf 12 Monate). Die Liste zeigt Monatsanteil und was davon
  bisher in die Kosten eingeflossen ist.
- Wird im Server-Modus synchronisiert (braucht Server 0.49.0). Room-Migration
  11 -> 12. Gleiches Verhalten wie in der iOS-App 1.16.0.

## 1.8

- **€/100 km je Ladevorgang**: der Wert war um den Faktor 100 zu klein
  (0,06 statt 6,23 €/100km). Behoben.

## 1.7 (2026-11-01)

- **Einführung beim ersten Start**: ein paar Seiten zu den wichtigsten
  Funktionen (Ladevorgänge erfassen, Dashboard, Kosten und Erinnerungen rund
  ums Auto, Tools) und zum Schluss der Unterschied zwischen „Nur lokal“,
  eigenem Server und Lademonitor-Cloud – danach geht es wie bisher zur
  Moduswahl. Überspringen geht jederzeit, die Moduswahl führt über
  „Einführung ansehen“ wieder zurück.
- Unter Einstellungen → Hilfe → „Einführung erneut ansehen“ lässt sie sich
  jederzeit wieder öffnen; die letzte Seite markiert dann den Modus, den du
  gerade nutzt. Wer die App schon eingerichtet hat, sieht sie einmalig
  nach dem Update. Gleicher Inhalt wie in der iOS-App 1.14.0.
- **€/100 km je Ladevorgang**: in der Liste steht neben dem Verbrauch jetzt
  auch, was die Strecke seit dem vorherigen Ladevorgang je 100 km gekostet
  hat („17,8 kWh/100km · 6,23 €/100km“). Live gerechnet aus Verbrauch und
  effektivem Preis je kWh inklusive Grundgebühr-Anteil; ohne Preis oder
  Verbrauch bleibt der Wert weg. Wie in der iOS-App 1.15.0.

## 1.6 (2026-10-29)

- **Sonnenanteil beim Laden zuhause**: neues optionales Feld „Davon aus dem
  Netz (kWh)“ beim Ladevorgang (`grid_energy_kwh`), der Rest der geladenen
  Energie kam kostenlos von PV-Anlage oder Hausakku. Die Detailansicht zeigt
  die Aufteilung („☀ Sonne/Hausakku 78 % (12,4 kWh) · Netz 22 % (3,5 kWh)“),
  die Liste ein kleines „☀ 78 %“ neben AC/DC, das Dashboard den Sonnenanteil
  des Zeitraums unter „Gesamt kWh“. Der Netzbezug darf nicht größer als die
  geladene Energie sein.
- Automatisch gefüllt wird das Feld von Home Assistant (Integration ab 0.7.0)
  über Lademonitor-Server ab 0.41.0; `price_total` sind dann die gemessenen
  Kosten des Netzanteils. Im Server-Modus wird der Wert in beide Richtungen
  synchronisiert, im „Nur lokal"-Modus lokal gespeichert (Room 10 → 11, neue
  Spalte per Migration, keine Daten gehen verloren).

## 1.5 (2026-10-27)

- **Mehrverbrauch nach Tempo und Temperatur.** Neues Feld „Ø km/h seit
  Laden“ beim Ladevorgang (Durchschnittsgeschwindigkeit aus dem
  Bordcomputer), synchronisiert und auch im Local-Only-Modus. Im Server-Modus
  (ab Lademonitor-Server 0.47.0) zeigt die Detailansicht den Verbrauch
  aufgeteilt in dein Normal, Tempo, Temperatur und Rest. Room-Migration 9 → 10.
- **Ø Preis je Anbieter.** Neuer Abschnitt im Dashboard unter den
  Kuchendiagrammen: jeder Anbieter einzeln, der günstigste zuerst, mit
  Durchschnittspreis je kWh inklusive Grundgebühren, Anzahl der Vorgänge, kWh
  und Kosten. Lädt man bei einem Anbieter AC und DC, stehen beide Preise
  getrennt darunter. Vorgänge ohne Preis zählen wie im Ø Preis/kWh oben mit
  0 € und werden je Anbieter genannt. Folgt Zeitraum- und Fahrzeugfilter,
  funktioniert auch im Local-Only-Modus.

## 1.4 (2026-10-27)

- **Gesamtpreis beim Bearbeiten.** Ein neu eingetragener Gesamtpreis bleibt
  jetzt stehen, der Preis je kWh wird daraus berechnet. Bisher hat der alte
  kWh-Preis den Gesamtpreis beim Speichern wieder überschrieben. Im
  Server-Modus braucht es dafür zusätzlich Lademonitor-Server 0.46.1.

## 1.3 (2026-10-23)

- **„Lädt gerade“.** Ein laufender Ladevorgang erscheint ganz oben im
  Dashboard und als grün markierter Eintrag über der Ladevorgangsliste – mit
  Beginn, Start-SoC und aktuellem SoC samt Ladebalken, bisher geladenen kWh
  (gemessen oder geschätzt), AC/DC, km-Stand, Außentemperatur und dem
  Zeitpunkt des letzten Berichts. Nur im Server-Modus und ab
  Lademonitor-Server 0.45.0; Quellen sind MyŠkoda, VW-Datenportal, Renault
  und Home Assistant (ab Lademonitor-HA 0.9.0).
- **Kein ungewolltes Abmelden mehr.** Der verschlüsselte Speicher für die
  Anmeldung ließ sich direkt nach einem Neustart oder einem App-Update (und auf
  manchen Geräten zufällig) kurz nicht öffnen. Die App las dann keine Anmeldung
  und zeigte den Login, obwohl sie noch gültig war. Jetzt wird erneut versucht,
  die Anmeldung bleibt im Speicher, und beim Zurückholen der App in den
  Vordergrund wird sie wieder aufgenommen.
- Eine Server-Antwort „nicht angemeldet“ auf eine noch laufende Anfrage mit
  einer älteren Anmeldung (z. B. direkt nach einem Passwortwechsel) meldet
  nicht mehr ab.

## 1.2 (2026-10-14)

Angleichung an die iOS-App:

- **Karte**: Ladevorgänge werden je nach Zoom zu Zahlen-Clustern
  zusammengefasst (dieselbe Rechnung wie in iOS und im Web), zu prüfende
  orange markiert. Ein Tipp zoomt in das Cluster hinein; liegen die Vorgänge
  praktisch am selben Punkt (dieselbe Wallbox), öffnet sich stattdessen eine
  Liste. Neuer Knopf „Auf aktuellen Standort zoomen“ mit blauem Standortpunkt.
- **Einstellungen** gegliedert wie in iOS: die Verwaltung steht oben und
  enthält jetzt auch **Kosten** und **Erinnerungen** (mit mehreren Fahrzeugen
  erst die Auswahl). Modus, Konto und Server-Adresse liegen gebündelt unter
  „Server & Verbindung“ und sind auch im lokalen Modus erreichbar.
- **Fällige Erinnerungen** im Dashboard öffnen die Liste aller Fahrzeuge statt
  nur des einen; neue Erinnerungen fragen dort zuerst nach dem Fahrzeug.
- **Kurzbefehl „Fällige Erinnerungen“** am App-Symbol (sobald es Erinnerungen
  gibt) – Gegenstück zum gleichnamigen Siri-Kurzbefehl der iOS-App.
- Der Code wird jetzt bei jedem Pull Request auf GitHub gebaut.

## 1.1 (2026-10-11)

- **Rückblick** (Tools): Jahres- und Monatsrückblick mit Umschalter Jahr/Monat,
  Fahrzeugfilter, großen Zahlen mit ± % zur Vorperiode, Ersparnis gegenüber
  dem Verbrenner (Euro und CO₂), Rekorden, Verteilung Zuhause/Arbeit/unterwegs
  und AC/DC sowie kWh je Monat. Lokal gerechnet nach den Regeln von
  `GET /api/stats/review` (Server 0.36.0), auch im Local-Only-Modus.
- **Vergleichsfahrzeug** in den Einstellungen (Kraftstoff, l/100 km, €/l,
  Strommix). Das Verbrenner-Tool startet mit diesen Werten und bietet
  „Als Vergleichsfahrzeug speichern“ an. Im Server-Modus über
  `/api/combustion-vehicle` synchronisiert; ältere Server werden still
  übersprungen.
- **Jahresrückblick per Mail**: neuer Schalter neben dem Monatsbericht in den
  Benachrichtigungen (Server ab 0.36.0, Standard an).
