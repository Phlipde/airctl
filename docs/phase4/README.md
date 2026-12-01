# Phase 4 – Automatisierung und Spezialfunktionen (Stand 2026-12-01)

Checkliste aus `docs/prd/11-roadmap-tests-fragen.md`. Exit-Kriterium: Sicherheits-, Datenschutz- und Hardwaretests abgeschlossen; keine Funktion wird nur simuliert. Umfang vom Nutzer gewählt (2026-12-01): automatische Profile und Akku-Alterung.

- [ ] Tasker-Integration – nicht gewählt (hätte anderen Apps die Steuerung geöffnet)
- [ ] Home-Assistant-Integration – nicht gewählt (bräuchte Netzwerk und Zugangsdaten)
- [x] Automatische Profile mit transparenten Triggern (`protocol/AutoRule.kt`, `AutoRuleTest`, `ui/RulesCard.kt`): „Beim Verbinden“ oder „Akku ≤ 30/20/10 %“ (einmal je Entladung, Rauschen re-armiert nicht) → Klangmodus oder Preset; jede Ausführung im Log und als „Zuletzt: …“ auf der Karte; sendet nur, was abweicht, und nur bestätigte Befehle (kein eigener EQ)
- [ ] Multipoint-Priorisierung – **entfällt**: kein Befehl in der Hersteller-App gefunden (Suche in `research/decompiled`, 2026-12-01)
- [ ] Earbuds-Finder – **entfällt**: kein Suchton-Befehl in der Hersteller-App gefunden (nur Airoha-Bibliothek eines anderen Chips)
- [x] Langfristige Akku-Degradationsanalyse (`DischargeLog.kt`, `DischargeLogTest`, `ui/AgingCard.kt`): jede fertige Entladung (≥ 30 min, ≥ 3 %) dauerhaft in `files/discharges.csv`; Trend erst ab 60 Tagen mit je 5 Entladungen ≥ 1 h im ersten und letzten Monat, sonst „noch zu wenig“; Hinweis, dass ANC/Lautstärke/Temperatur stärker wirken

Gerätetest am S25 offen.
