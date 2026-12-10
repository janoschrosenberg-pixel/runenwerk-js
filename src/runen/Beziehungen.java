package runen;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.SwingUtilities;

/**
 * Beziehungen zwischen SQL-Tabellen als Grafik (Leertaste s b): die gewaehlte Tabelle in der Mitte mit allen Spalten
 * (PK, FK, Typ), links die Tabellen, auf die sie verweist, rechts die Tabellen, die auf sie verweisen; Linien mit Pfeil
 * zur Zieltabelle verbinden die Schluesselspalten. ENTER macht die gewaehlte Nachbartabelle zur Mitte.
 */
final class Beziehungen {
    private final Editor ed;

    /** Fremdschluessel je Konto (einmal geladen, r laedt neu) */
    private final Map<String, List<Db.Fk>> fks = new HashMap<>();
    /** Spalten je Konto und Tabelle */
    private final Map<String, List<Db.Spalte>> spalten = new HashMap<>();

    /** Zustand eines Beziehungs-Tabs */
    static final class Ansicht {
        final String konto;
        String fokus;
        final Deque<String> verlauf = new ArrayDeque<>();
        /** -1 links (Ziele), 0 Mitte, 1 rechts (Verweisende) */
        int seite;
        int wahl;
        boolean alleSpalten;
        int mitteOben;

        Ansicht(String konto, String fokus) {
            this.konto = konto;
            this.fokus = fokus;
        }
    }

    /** Nachbartabelle mit ihren Fremdschluesseln zur Mitte */
    record Nachbar(String tabelle, List<Db.Fk> fks) {}

    static final String[][] TASTEN = {{"h/l", "Seite", "Seite"}, {"j/k", "Tabelle", "Tab."}, {"ENTER", "in die Mitte", "Mitte"}, {"BACKSPACE", "zurueck", "zur."},
            {"t", "Tabelle waehlen", "waehlen"}, {"a", "alle Spalten", "Spalten"}, {"y", "JOIN kopieren", "JOIN"}, {"r", "neu laden", "neu"}, {"q", "schliessen", "zu"}};

    Beziehungen(Editor ed) {
        this.ed = ed;
    }

    // ================================================================ Laden
    /** Leertaste s b: Konto der SQL-Datei, Fremdschluessel laden, Tabelle waehlen (die unter dem Cursor vorgewaehlt) */
    void starten() {
        Doc d = ed.d();
        String k = ed.wz.konto(d);
        if (k == null) {
            ed.fehler("kein Datenbankkonto (db.account.NAME in config.txt, F6 waehlt eins in einer SQL-Datei)");
            return;
        }
        String wort = d.er == null ? wortBeiCursor(d) : null;
        laden(k, false, () -> waehlen(k, wort, null));
    }

    private static String wortBeiCursor(Doc d) {
        int a = d.cursor, e = d.cursor;
        while (a > 0 && teil(d.at(a - 1))) a--;
        while (e < d.t.length() && teil(d.at(e))) e++;
        String w = d.t.substring(a, e).replace("\"", "");
        return w.contains(".") ? w.substring(w.lastIndexOf('.') + 1) : w;
    }

    private static boolean teil(char c) {
        return Character.isLetterOrDigit(c) || c == '_' || c == '$' || c == '#' || c == '.' || c == '"';
    }

    private void laden(String k, boolean neu, Runnable danach) {
        if (!neu && fks.containsKey(k)) {
            danach.run();
            return;
        }
        ed.meldung = "[" + k + "] Beziehungen werden geladen ...";
        ed.wz.db.beziehungen(k, l -> SwingUtilities.invokeLater(() -> {
            fks.put(k, l);
            spalten.keySet().removeIf(s -> s.startsWith(k + "\t"));
            ed.meldung = "[" + k + "] " + l.size() + " Fremdschluessel";
            danach.run();
            ed.neuMalen.run();
        }), f -> SwingUtilities.invokeLater(() -> {
            ed.fehler("[" + k + "] Beziehungen: " + f);
            ed.neuMalen.run();
        }));
    }

    /** alle Tabellen: aus den Metadaten der Vervollstaendigung, sonst aus den Fremdschluesseln */
    private List<String> tabellen(String k) {
        java.util.TreeSet<String> t = new java.util.TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        Map<String, List<String>> m = ed.wz.metadaten(k);
        if (m != null) t.addAll(m.keySet());
        for (Db.Fk f : fks.getOrDefault(k, List.of())) {
            t.add(f.von());
            t.add(f.nach());
        }
        return new ArrayList<>(t);
    }

    private void waehlen(String k, String vorwahl, Ansicht a) {
        if (ed.wz.metadaten(k) == null) {
            // alle Tabellen (auch ohne Fremdschluessel) kommen aus den Metadaten: erst laden, dann waehlen
            ed.wz.metadatenLaden(k, () -> {
                if (tabellen(k).isEmpty()) ed.fehler("[" + k + "] keine Tabellen gefunden");
                else waehlen(k, vorwahl, a);
            });
            return;
        }
        List<String> l = tabellen(k);
        if (l.isEmpty()) {
            ed.fehler("[" + k + "] keine Tabellen gefunden");
            return;
        }
        // Tabellen mit Beziehungen zuerst
        Map<String, Integer> zahl = new HashMap<>();
        for (Db.Fk f : fks.getOrDefault(k, List.of())) {
            zahl.merge(f.von().toUpperCase(), 1, Integer::sum);
            if (!f.nach().equalsIgnoreCase(f.von())) zahl.merge(f.nach().toUpperCase(), 1, Integer::sum);
        }
        List<String> e = new ArrayList<>();
        String vor = null;
        for (String t : l) {
            int z = zahl.getOrDefault(t.toUpperCase(), 0);
            String s = t + (z > 0 ? "  (" + z + (z == 1 ? " Beziehung)" : " Beziehungen)") : "");
            e.add(s);
            if (vorwahl != null && t.equalsIgnoreCase(vorwahl)) vor = s;
        }
        ed.wz.auswahl("[" + k + "] Beziehungen von Tabelle", e, vor, w -> {
            String t = w.contains("  (") ? w.substring(0, w.indexOf("  (")) : w;
            if (a == null) oeffnen(k, t);
            else zeigen(a, t, true);
        });
    }

    private void oeffnen(String k, String tabelle) {
        Ansicht a = new Ansicht(k, tabelle);
        Doc d = null;
        for (Doc x : ed.tabs) if (x.er != null && x.er.konto.equals(k)) d = x;
        if (d == null) {
            d = new Doc();
            d.nurLesen = true;
            Doc alt = ed.d();
            if (ed.tabs.size() == 1 && alt.pfad == null && alt.term == null && alt.chat == null && !alt.geaendert && alt.t.length() == 0) ed.tabs.set(0, d);
            else ed.tabs.add(d);
        }
        d.er = a;
        ed.aktiv = ed.tabs.indexOf(d);
        zeigen(a, tabelle, false);
    }

    /** neue Mitte (merken = alte Mitte in den Verlauf) und die Spalten der sichtbaren Tabellen laden */
    private void zeigen(Ansicht a, String tabelle, boolean merken) {
        if (merken && a.fokus != null && !a.fokus.equalsIgnoreCase(tabelle)) a.verlauf.push(a.fokus);
        a.fokus = tabelle;
        a.seite = 0;
        a.wahl = 0;
        a.mitteOben = 0;
        for (Doc d : ed.tabs) if (d.er == a) d.titel = "Beziehungen: " + tabelle;
        ed.modus = "er";
        List<String> laden = new ArrayList<>();
        laden.add(tabelle);
        for (Nachbar n : links(a)) laden.add(n.tabelle());
        for (Nachbar n : rechts(a)) laden.add(n.tabelle());
        for (String t : laden) {
            String schl = a.konto + "\t" + t.toUpperCase();
            if (spalten.containsKey(schl)) continue;
            spalten.put(schl, List.of());
            ed.wz.db.spalten(a.konto, t, l -> SwingUtilities.invokeLater(() -> {
                spalten.put(schl, l);
                ed.neuMalen.run();
            }), f -> SwingUtilities.invokeLater(() -> ed.fehler("Spalten von " + t + ": " + f)));
        }
        meldungZurWahl(a);
    }

    private List<Db.Spalte> spaltenVon(Ansicht a, String t) {
        return spalten.getOrDefault(a.konto + "\t" + t.toUpperCase(), List.of());
    }

    /** Tabellen, auf die die Mitte verweist (ohne sich selbst) */
    List<Nachbar> links(Ansicht a) {
        Map<String, List<Db.Fk>> m = new LinkedHashMap<>();
        for (Db.Fk f : fks.getOrDefault(a.konto, List.of())) {
            if (f.von().equalsIgnoreCase(a.fokus) && !f.nach().equalsIgnoreCase(a.fokus)) m.computeIfAbsent(f.nach(), x -> new ArrayList<>()).add(f);
        }
        List<Nachbar> r = new ArrayList<>();
        for (Map.Entry<String, List<Db.Fk>> e : m.entrySet()) r.add(new Nachbar(e.getKey(), e.getValue()));
        r.sort((x, y) -> x.tabelle().compareToIgnoreCase(y.tabelle()));
        return r;
    }

    /** Tabellen, die auf die Mitte verweisen (ohne sich selbst) */
    List<Nachbar> rechts(Ansicht a) {
        Map<String, List<Db.Fk>> m = new LinkedHashMap<>();
        for (Db.Fk f : fks.getOrDefault(a.konto, List.of())) {
            if (f.nach().equalsIgnoreCase(a.fokus) && !f.von().equalsIgnoreCase(a.fokus)) m.computeIfAbsent(f.von(), x -> new ArrayList<>()).add(f);
        }
        List<Nachbar> r = new ArrayList<>();
        for (Map.Entry<String, List<Db.Fk>> e : m.entrySet()) r.add(new Nachbar(e.getKey(), e.getValue()));
        r.sort((x, y) -> x.tabelle().compareToIgnoreCase(y.tabelle()));
        return r;
    }

    /** Fremdschluessel der Mitte auf sich selbst */
    private List<Db.Fk> selbst(Ansicht a) {
        List<Db.Fk> r = new ArrayList<>();
        for (Db.Fk f : fks.getOrDefault(a.konto, List.of())) if (f.von().equalsIgnoreCase(a.fokus) && f.nach().equalsIgnoreCase(a.fokus)) r.add(f);
        return r;
    }

    private Nachbar gewaehlt(Ansicht a) {
        List<Nachbar> l = a.seite < 0 ? links(a) : a.seite > 0 ? rechts(a) : List.of();
        return a.wahl >= 0 && a.wahl < l.size() ? l.get(a.wahl) : null;
    }

    /** JOIN zur gewaehlten Nachbartabelle */
    String join(Ansicht a) {
        Nachbar n = gewaehlt(a);
        if (n == null) return null;
        Db.Fk f = n.fks().get(0);
        String andere = n.tabelle();
        List<String> b = new ArrayList<>();
        for (int i = 0; i < f.vonSpalten().size(); i++) b.add(andere.equalsIgnoreCase(f.von()) ? andere + "." + f.vonSpalten().get(i) + " = " + a.fokus + "." + f.nachSpalten().get(i)
                : andere + "." + f.nachSpalten().get(i) + " = " + a.fokus + "." + f.vonSpalten().get(i));
        return "JOIN " + andere + " ON " + String.join(" AND ", b);
    }

    private void meldungZurWahl(Ansicht a) {
        Nachbar n = gewaehlt(a);
        if (n == null) {
            int l = links(a).size(), r = rechts(a).size(), s = selbst(a).size();
            ed.meldung = a.fokus + ": verweist auf " + l + (l == 1 ? " Tabelle" : " Tabellen") + ", " + r + " verweisen auf sie" + (s > 0 ? ", " + s + " auf sich selbst" : "")
                    + "  (h/l Seite, j/k Tabelle, ENTER in die Mitte, t waehlen)";
            return;
        }
        List<String> t = new ArrayList<>();
        for (Db.Fk f : n.fks()) t.add(f.name() + ": " + f.von() + "(" + String.join(", ", f.vonSpalten()) + ") -> " + f.nach() + "(" + String.join(", ", f.nachSpalten()) + ")");
        ed.meldung = String.join("   ", t);
    }

    // ================================================================ Befehle
    void befehle(Map<String, Editor.Cmd> c) {
        /** @binding SQL: Beziehungen einer Tabelle als Grafik (links Ziele ihrer Fremdschluessel, rechts Tabellen, die auf sie verweisen) */
        c.put("sqlRelations", a -> starten());
        /** @binding Beziehungen: bewegen (h links, l rechts, j/k innerhalb der Seite) */
        c.put("erMove", arg -> {
            Ansicht a = ed.d().er;
            if (a == null) return;
            switch (arg.strip()) {
                case "h" -> {
                    if (a.seite > -1) {
                        a.seite--;
                        a.wahl = 0;
                    }
                    if (a.seite == -1 && links(a).isEmpty()) a.seite = 0;
                }
                case "l" -> {
                    if (a.seite < 1) {
                        a.seite++;
                        a.wahl = 0;
                    }
                    if (a.seite == 1 && rechts(a).isEmpty()) a.seite = 0;
                }
                case "j" -> {
                    if (a.seite == 0) a.mitteOben++;
                    else a.wahl = Math.min((a.seite < 0 ? links(a) : rechts(a)).size() - 1, a.wahl + 1);
                }
                case "k" -> {
                    if (a.seite == 0) a.mitteOben = Math.max(0, a.mitteOben - 1);
                    else a.wahl = Math.max(0, a.wahl - 1);
                }
                default -> { }
            }
            meldungZurWahl(a);
        });
        /** @binding Beziehungen: gewaehlte Nachbartabelle in die Mitte */
        c.put("erFocus", arg -> {
            Ansicht a = ed.d().er;
            Nachbar n = a == null ? null : gewaehlt(a);
            if (n != null) zeigen(a, n.tabelle(), true);
        });
        /** @binding Beziehungen: zurueck zur vorigen Mitte */
        c.put("erBack", arg -> {
            Ansicht a = ed.d().er;
            if (a == null || a.verlauf.isEmpty()) {
                ed.meldung = "keine vorige Tabelle";
                return;
            }
            zeigen(a, a.verlauf.pop(), false);
        });
        /** @binding Beziehungen: andere Tabelle waehlen */
        c.put("erPick", arg -> {
            Ansicht a = ed.d().er;
            if (a != null) waehlen(a.konto, a.fokus, a);
        });
        /** @binding Beziehungen: bei den Nachbartabellen alle Spalten bzw. nur die Schluessel zeigen */
        c.put("erAll", arg -> {
            Ansicht a = ed.d().er;
            if (a != null) a.alleSpalten = !a.alleSpalten;
        });
        /** @binding Beziehungen: JOIN zur gewaehlten Nachbartabelle in die Zwischenablage (Bank 1) */
        c.put("erJoin", arg -> {
            Ansicht a = ed.d().er;
            String j = a == null ? null : join(a);
            if (j == null) {
                ed.meldung = "erst links oder rechts eine Tabelle waehlen (h/l)";
                return;
            }
            ed.vim.bankSetzen(1, new Vim.Reg(j, 0));
            ed.meldung = "in der Zwischenablage: " + j;
        });
        /** @binding Beziehungen: Fremdschluessel und Spalten neu laden */
        c.put("erReload", arg -> {
            Ansicht a = ed.d().er;
            if (a == null) return;
            laden(a.konto, true, () -> zeigen(a, a.fokus, false));
        });
        /** @binding Beziehungen: schliessen */
        c.put("erClose", arg -> {
            if (ed.d().er != null) ed.befehl("forceClose", "");
        });
    }

    // ================================================================ Malen
    private record Kasten(int x, int y, int w, int h, Map<String, Integer> zeilen) {}

    /** Zeilen eines Kastens: {Text, Art} mit Art P = Primaerschluessel, F = Fremdschluessel, S = sonst, M = Hinweis */
    private List<String[]> zeilen(Ansicht a, String t, java.util.Set<String> fkSpalten, java.util.Set<String> nurDiese, boolean alle) {
        List<String[]> r = new ArrayList<>();
        List<Db.Spalte> sp = spaltenVon(a, t);
        if (sp.isEmpty()) {
            for (String s : nurDiese) r.add(new String[] {s, "F", s});
            if (r.isEmpty()) r.add(new String[] {"(Spalten werden geladen)", "M", ""});
            return r;
        }
        int ausgelassen = 0;
        for (Db.Spalte s : sp) {
            boolean fk = fkSpalten.contains(s.name().toUpperCase());
            if (!alle && !s.pk() && !fk && !nurDiese.contains(s.name().toUpperCase())) {
                ausgelassen++;
                continue;
            }
            String marke = s.pk() && fk ? "PF" : s.pk() ? "PK" : fk ? "FK" : "  ";
            r.add(new String[] {marke + " " + s.name() + "  " + s.typ() + (s.nullbar() || s.pk() ? "" : " NOT NULL"), s.pk() ? "P" : fk ? "F" : "S", s.name().toUpperCase()});
        }
        if (ausgelassen > 0) r.add(new String[] {"+" + ausgelassen + " weitere Spalten (a)", "M", ""});
        return r;
    }

    private Kasten kasten(Screen s, int x, int y, int breite, String titel, List<String[]> z, boolean mitte, boolean gewaehlt, int max) {
        int cw = s.cw, lh = s.lh;
        int n = Math.min(z.size(), max);
        int h = (n + 1) * lh + 8;
        s.rect(x + 4, y + 4, breite, h, 0);
        s.rect(x, y, breite, h, Editor.E_KONSOLE);
        s.rect(x, y, breite, lh + 4, mitte ? Editor.E_TEXT : gewaehlt ? Editor.E_AKZENT : Editor.E_ZEILE);
        s.clip(x, y, breite, h);
        s.text(x + cw, y + 2, titel, mitte || gewaehlt ? Editor.E_GRUND : Editor.E_HELL);
        Map<String, Integer> zeilen = new HashMap<>();
        for (int i = 0; i < n; i++) {
            String[] r = z.get(i);
            int zy = y + lh + 6 + i * lh;
            int f = switch (r[1]) {
                case "P" -> Editor.E_WARN;
                case "F" -> Editor.E_INFO;
                case "M" -> Editor.E_MATT;
                default -> Editor.E_TEXT;
            };
            s.text(x + cw, zy, r[0], f);
            if (!r[2].isEmpty()) zeilen.put(r[2], zy + lh / 2);
        }
        if (z.size() > n) s.text(x + cw, y + lh + 6 + (n - 1) * lh, "... " + (z.size() - n + 1) + " weitere (j/k)", Editor.E_MATT);
        s.noClip();
        s.frame(x, y, breite, h, mitte ? Editor.E_TEXT : gewaehlt ? Editor.E_AKZENT : Editor.E_MATT);
        if (mitte || gewaehlt) s.frame(x + 1, y + 1, breite - 2, h - 2, mitte ? Editor.E_TEXT : Editor.E_AKZENT);
        return new Kasten(x, y, breite, h, zeilen);
    }

    /** Breite eines Kastens in Zeichen */
    private static int breite(String titel, List<String[]> z, int max) {
        int b = titel.length() + 2;
        for (String[] r : z) b = Math.max(b, r[0].length() + 2);
        return Math.min(max, b);
    }

    /** gestufte Linie von (x1,y1) nach (x2,y2) ueber die senkrechte Spur bei mx, Pfeil am Ende */
    private static void linie(Screen s, int x1, int y1, int x2, int y2, int mx, int farbe, int dicke, boolean pfeilLinks) {
        s.rect(Math.min(x1, mx), y1, Math.abs(mx - x1) + 1, dicke, farbe);
        s.rect(mx, Math.min(y1, y2), dicke, Math.abs(y2 - y1) + dicke, farbe);
        s.rect(Math.min(mx, x2), y2, Math.abs(x2 - mx) + 1, dicke, farbe);
    }

    void malen(Ansicht a, int oben, int unten) {
        Screen s = ed.scr;
        int cw = s.cw, lh = s.lh, W = s.w;
        s.rect(0, oben, W, unten - oben, Editor.E_GRUND);
        List<Nachbar> li = links(a), re = rechts(a);
        List<Db.Fk> sf = selbst(a);
        // Kopf
        s.text(cw, oben + 4, "[" + a.konto + "]  " + a.fokus, Editor.E_HELL);
        s.text(cw, oben + 4 + lh, "<- verweist auf (" + li.size() + ")", Editor.E_MATT);
        String rt = "verweisen auf " + a.fokus + " (" + re.size() + ") ->";
        s.text(W - cw - s.textWidth(rt), oben + 4 + lh, rt, Editor.E_MATT);
        int y0 = oben + 3 * lh, hoehe = unten - y0 - lh;
        // Mitte: alle Spalten, FK-Spalten markiert
        java.util.Set<String> fkMitte = new java.util.HashSet<>();
        for (Db.Fk f : fks.getOrDefault(a.konto, List.of())) if (f.von().equalsIgnoreCase(a.fokus)) for (String c : f.vonSpalten()) fkMitte.add(c.toUpperCase());
        List<String[]> zm = zeilen(a, a.fokus, fkMitte, java.util.Set.of(), true);
        int maxZeilen = Math.max(3, hoehe / lh - 2);
        a.mitteOben = Math.max(0, Math.min(a.mitteOben, Math.max(0, zm.size() - maxZeilen)));
        List<String[]> zmSicht = zm.subList(a.mitteOben, zm.size());
        // Nachbarn: Schluesselspalten (alle mit a)
        List<List<String[]>> zl = new ArrayList<>(), zr = new ArrayList<>();
        for (Nachbar n : li) {
            java.util.Set<String> ziel = new java.util.LinkedHashSet<>();
            for (Db.Fk f : n.fks()) for (String c : f.nachSpalten()) ziel.add(c.toUpperCase());
            zl.add(zeilen(a, n.tabelle(), java.util.Set.of(), ziel, a.alleSpalten));
        }
        for (Nachbar n : re) {
            java.util.Set<String> von = new java.util.LinkedHashSet<>();
            for (Db.Fk f : n.fks()) for (String c : f.vonSpalten()) von.add(c.toUpperCase());
            zr.add(zeilen(a, n.tabelle(), von, von, a.alleSpalten));
        }
        // Breiten: Seiten nach Inhalt (hoechstens ein Viertel), die Mitte bekommt den Rest
        int viertel = Math.max(18, (W / cw - 16) / 4);
        int bl = 18, br = 18;
        for (int i = 0; i < li.size(); i++) bl = Math.max(bl, breite(li.get(i).tabelle(), zl.get(i), viertel));
        for (int i = 0; i < re.size(); i++) br = Math.max(br, breite(re.get(i).tabelle(), zr.get(i), viertel));
        int bm = breite(a.fokus, zm, Math.max(24, W / cw - bl - br - 16)) * cw;
        int xm = Math.max((bl + 6) * cw, Math.min((W - bm) / 2, W - (br + 6) * cw - bm));
        int xl = 2 * cw, xr = W - 2 * cw - br * cw;
        List<Kasten> kl = new ArrayList<>(), kr = new ArrayList<>();
        // Kaesten erst vermessen, Spalte scrollen, damit die Wahl sichtbar ist; dann Linien, dann Kaesten
        int[] yl = stapel(zl, y0, hoehe, a.seite < 0 ? a.wahl : 0, lh, maxZeilen);
        int[] yr = stapel(zr, y0, hoehe, a.seite > 0 ? a.wahl : 0, lh, maxZeilen);
        // Mitte vorlaeufig malen, um die Zeilenlagen zu kennen (danach noch einmal ueber die Linien)
        Kasten km = kasten(s, xm, y0, bm, a.fokus, zmSicht, true, a.seite == 0, maxZeilen);
        for (int i = 0; i < li.size(); i++) kl.add(kasten(s, xl, yl[i], bl * cw, li.get(i).tabelle(), zl.get(i), false, a.seite < 0 && a.wahl == i, maxZeilen));
        for (int i = 0; i < re.size(); i++) kr.add(kasten(s, xr, yr[i], br * cw, re.get(i).tabelle(), zr.get(i), false, a.seite > 0 && a.wahl == i, maxZeilen));
        // Linien: Mitte(FK-Spalte) -> links(Zielspalte), rechts(FK-Spalte) -> Mitte(Zielspalte)
        s.rect(0, y0 - 2, W, unten - y0 + 2, Editor.E_GRUND);
        int spur = 0;
        List<int[]> pfeile = new ArrayList<>();
        for (int i = 0; i < li.size(); i++) {
            boolean an = a.seite < 0 && a.wahl == i;
            for (Db.Fk f : li.get(i).fks()) {
                int y1 = zeile(km, f.vonSpalten().get(0)), y2 = zeile(kl.get(i), f.nachSpalten().get(0));
                int x1 = km.x(), x2 = kl.get(i).x() + kl.get(i).w();
                int mx = (x1 + x2) / 2 - 12 + (spur++ % 7) * 4;
                linie(s, x1, y1, x2 + 7, y2, mx, an ? Editor.E_AKZENT : kante(), an ? 2 : 1, true);
                pfeile.add(new int[] {x2, y2, an ? 1 : 0, 1});
            }
        }
        for (int i = 0; i < re.size(); i++) {
            boolean an = a.seite > 0 && a.wahl == i;
            for (Db.Fk f : re.get(i).fks()) {
                int y1 = zeile(kr.get(i), f.vonSpalten().get(0)), y2 = zeile(km, f.nachSpalten().get(0));
                int x1 = kr.get(i).x(), x2 = km.x() + km.w();
                int mx = (x1 + x2) / 2 - 12 + (spur++ % 7) * 4;
                linie(s, x1, y1, x2 + 7, y2, mx, an ? Editor.E_AKZENT : kante(), an ? 2 : 1, true);
                pfeile.add(new int[] {x2, y2, an ? 1 : 0, 1});
            }
        }
        // Verweise auf sich selbst: Schleife ueber der Mitte
        for (int i = 0; i < sf.size(); i++) {
            Db.Fk f = sf.get(i);
            int y1 = zeile(km, f.vonSpalten().get(0)), y2 = zeile(km, f.nachSpalten().get(0));
            int rx = km.x() + km.w(), mx = rx + 3 * cw + i * 6;
            s.rect(rx, y1, mx - rx, 1, Editor.E_INFO);
            s.rect(mx, Math.min(y1, y2), 1, Math.abs(y2 - y1) + 1, Editor.E_INFO);
            s.rect(rx, y2, mx - rx, 1, Editor.E_INFO);
            pfeile.add(new int[] {rx, y2, 2, 1});
        }
        // Kaesten ueber die Linien
        km = kasten(s, xm, y0, bm, a.fokus, zmSicht, true, a.seite == 0, maxZeilen);
        for (int i = 0; i < li.size(); i++) kasten(s, xl, yl[i], bl * cw, li.get(i).tabelle(), zl.get(i), false, a.seite < 0 && a.wahl == i, maxZeilen);
        for (int i = 0; i < re.size(); i++) kasten(s, xr, yr[i], br * cw, re.get(i).tabelle(), zr.get(i), false, a.seite > 0 && a.wahl == i, maxZeilen);
        for (int[] p : pfeile) {
            int farbe = p[2] == 1 ? Editor.E_AKZENT : p[2] == 2 ? Editor.E_INFO : kante();
            for (int i = 0; i < 6; i++) s.rect(p[0] + i, p[1] - i, 1, 2 * i + 1, farbe);
        }
        if (li.isEmpty()) s.text(xl, y0, "(verweist auf keine Tabelle)", Editor.E_MATT);
        if (re.isEmpty()) {
            String t = "(keine Tabelle verweist hierher)";
            s.text(W - 2 * cw - s.textWidth(t), y0, t, Editor.E_MATT);
        }
        if (!sf.isEmpty()) s.text(km.x() + km.w() + cw, y0 - lh, "verweist auf sich selbst", Editor.E_INFO);
        s.text(cw, unten - lh, "PK Primaerschluessel   FK Fremdschluessel   Pfeil zeigt zur Tabelle, auf die verwiesen wird" + (a.verlauf.isEmpty() ? "" : "   zurueck: " + a.verlauf.peek()),
                Editor.E_MATT);
    }

    /** Farbe der Linien: zwischen Hintergrund und Text, gut sichtbar, ohne die Kaesten zu ueberstrahlen */
    private static int kante() {
        return Screen.mix(Editor.E_GRUND, Editor.E_TEXT, 150);
    }

    private static int zeile(Kasten k, String spalte) {
        Integer y = k.zeilen().get(spalte.toUpperCase());
        return y != null ? y : k.y() + k.h() / 2;
    }

    /** y-Lagen der Kaesten einer Seite (untereinander, so verschoben, dass der gewaehlte sichtbar ist) */
    private static int[] stapel(List<List<String[]>> z, int y0, int hoehe, int wahl, int lh, int max) {
        int[] y = new int[z.size()];
        int[] h = new int[z.size()];
        int yy = 0;
        for (int i = 0; i < z.size(); i++) {
            h[i] = (Math.min(z.get(i).size(), max) + 1) * lh + 8;
            y[i] = yy;
            yy += h[i] + lh / 2;
        }
        int versatz = 0;
        if (wahl < z.size() && y[wahl] + h[wahl] > hoehe) versatz = y[wahl] + h[wahl] - hoehe;
        for (int i = 0; i < y.length; i++) y[i] = y0 + y[i] - versatz;
        return y;
    }
}
