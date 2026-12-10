package runen;

import static runen.Editor.E_AKZENT;
import static runen.Editor.E_AUSWAHL;
import static runen.Editor.E_GRUND;
import static runen.Editor.E_HELL;
import static runen.Editor.E_LEISTE;
import static runen.Editor.E_MATT;
import static runen.Editor.E_TEXT;
import static runen.Editor.E_ZEILE;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Dateibaum links (Strg+N blendet ein und aus). Beim Einblenden wird die Datei des aktiven Tabs gewaehlt und ihre
 * Ordner aufgeklappt; solange der Baum sichtbar ist, folgt er dem Tab-Wechsel. Ordner werden erst beim Aufklappen
 * gelesen (r liest neu).
 */
final class Dateibaum {
    private final Editor ed;

    record Knoten(Path pfad, boolean ordner) {}

    record Zeile(Knoten k, int tiefe) {}

    static final String[][] TASTEN = {{"j/k", "bewegen", "bew."}, {"l/ENTER", "oeffnen/aufklappen", "oeffnen"}, {"h", "zuklappen/hoch", "zu"},
            {"o", "oeffnen, im Baum bleiben", "ansehen"}, {"n", "neue Datei", "neu"}, {"y", "Pfad kopieren", "Pfad"}, {"-", "Wurzel hoch", "Wurzel"},
            {"C", "Ordner als Wurzel", "hier"}, {"r", "neu lesen", "neu"}, {"ESC", "zum Text", "Text"}, {"Strg+N", "ausblenden", "aus"}};

    boolean sichtbar;
    Path wurzel;
    private final Set<Path> offen = new HashSet<>();
    private final Map<Path, List<Knoten>> kinder = new HashMap<>();
    private List<Zeile> zeilen;
    int cursor, oben;
    /** zuletzt aufgedeckte Datei (Tab-Wechsel bei sichtbarem Baum) */
    private Path gefolgt;
    /** zuletzt gemalt (fuer die Maus) */
    private int my0, mh;

    Dateibaum(Editor ed) {
        this.ed = ed;
    }

    /** Breite in Pixeln (0, wenn verborgen): baum.breite Zeichen aus config.txt, hoechstens die Haelfte des Fensters */
    int breite(int fenster) {
        if (!sichtbar) return 0;
        int z = Math.max(12, ed.kf.zahl("baum.breite", 32));
        return Math.min(fenster / 2, z * ed.scr.cw);
    }

    boolean fokus() {
        return ed.modus.equals("baum");
    }

    // ================================================================ Ein-/Ausblenden
    void umschalten() {
        if (sichtbar) verbergen();
        else zeigen();
    }

    /** einblenden, aktuelle Datei waehlen, Tasten zum Baum */
    void zeigen() {
        sichtbar = true;
        aufdecken(ed.d().pfad, true);
        ed.modus = "baum";
    }

    void verbergen() {
        sichtbar = false;
        if (fokus()) ed.modus = "normal";
    }

    // ================================================================ Inhalt
    private Path wurzelVorgabe() {
        if (ed.arbeitsordner != null) return ed.arbeitsordner;
        return Path.of(System.getProperty("user.dir")).toAbsolutePath().normalize();
    }

    /** Ordner des Projekts zu p: Arbeitsordner, sonst Git-Wurzel, sonst der Ordner der Datei */
    private Path wurzelFuer(Path p) {
        Path a = ed.arbeitsordner;
        if (a != null && p.startsWith(a)) return a;
        Path g = Git.wurzel(p);
        if (g != null) return g;
        return p.getParent() != null ? p.getParent() : p;
    }

    /** waehlt p (Datei) im Baum: Wurzel passend, alle Ordner bis dorthin aufgeklappt, in der Mitte, wenn es nicht im Bild war */
    void aufdecken(Path p, boolean mitte) {
        if (p == null) {
            if (wurzel == null) wurzel = wurzelVorgabe();
            zeilen = null;
            return;
        }
        p = p.toAbsolutePath().normalize();
        gefolgt = p;
        if (wurzel == null || !p.startsWith(wurzel) || p.equals(wurzel)) wurzel = wurzelFuer(p);
        for (Path x = p.getParent(); x != null && x.startsWith(wurzel); x = x.getParent()) offen.add(x);
        zeilen = null;
        int i = index(p);
        if (i < 0 && p.getParent() != null) {
            // neu angelegt: Ordner der Datei neu lesen
            kinder.remove(p.getParent());
            zeilen = null;
            i = index(p);
        }
        if (i >= 0) {
            cursor = i;
            int h = Math.max(1, zeilenImBild());
            if (mitte && (cursor < oben || cursor >= oben + h)) oben = Math.max(0, cursor - h / 2);
        }
    }

    /** Tab-Wechsel bei sichtbarem Baum: die neue Datei waehlen */
    void folgen() {
        Path p = ed.d().pfad;
        if (!sichtbar || p == null) return;
        if (p.toAbsolutePath().normalize().equals(gefolgt)) return;
        aufdecken(p, true);
    }

    private int index(Path p) {
        List<Zeile> z = zeilen();
        for (int i = 0; i < z.size(); i++) if (z.get(i).k().pfad().equals(p)) return i;
        return -1;
    }

    /** Inhalt eines Ordners (Ordner zuerst, dann Dateien, je nach Name), einmal gelesen */
    private List<Knoten> kinder(Path o) {
        List<Knoten> l = kinder.get(o);
        if (l != null) return l;
        List<Knoten> ordner = new ArrayList<>(), dateien = new ArrayList<>();
        try (Stream<Path> s = Files.list(o)) {
            s.forEach(x -> {
                String n = x.getFileName().toString();
                if (n.equals(".git") || n.equals(".DS_Store")) return;
                boolean d = Files.isDirectory(x);
                (d ? ordner : dateien).add(new Knoten(x.toAbsolutePath().normalize(), d));
            });
        } catch (IOException | RuntimeException e) {
            // nicht lesbar: leer
        }
        java.util.Comparator<Knoten> c = (a, b) -> a.pfad().getFileName().toString().compareToIgnoreCase(b.pfad().getFileName().toString());
        ordner.sort(c);
        dateien.sort(c);
        ordner.addAll(dateien);
        kinder.put(o, ordner);
        return ordner;
    }

    /** sichtbare Zeilen: die Wurzel aufgeklappt, darunter alles, dessen Ordner offen sind */
    List<Zeile> zeilen() {
        if (zeilen != null) return zeilen;
        List<Zeile> l = new ArrayList<>();
        if (wurzel == null) wurzel = wurzelVorgabe();
        einfuegen(l, wurzel, 0);
        zeilen = l;
        cursor = Math.max(0, Math.min(cursor, l.size() - 1));
        return l;
    }

    private void einfuegen(List<Zeile> l, Path o, int tiefe) {
        for (Knoten k : kinder(o)) {
            l.add(new Zeile(k, tiefe));
            if (k.ordner() && offen.contains(k.pfad())) einfuegen(l, k.pfad(), tiefe + 1);
        }
    }

    private Zeile gewaehlt() {
        List<Zeile> z = zeilen();
        return cursor >= 0 && cursor < z.size() ? z.get(cursor) : null;
    }

    /** Ordner fuer neue Dateien: der gewaehlte Ordner oder der Ordner der gewaehlten Datei */
    private Path ordnerHier() {
        Zeile z = gewaehlt();
        if (z == null) return wurzel;
        return z.k().ordner() ? z.k().pfad() : z.k().pfad().getParent();
    }

    void neuLesen() {
        kinder.clear();
        offen.removeIf(p -> !Files.isDirectory(p));
        Zeile z = gewaehlt();
        Path p = z == null ? null : z.k().pfad();
        zeilen = null;
        if (p != null) {
            int i = index(p);
            if (i >= 0) cursor = i;
        }
    }

    // ================================================================ Bewegen und Oeffnen
    private int zeilenImBild() {
        return mh > 0 ? mh / ed.scr.lh - 1 : Math.max(1, ed.textZeilen() - 1);
    }

    private void bewegen(int d) {
        int n = zeilen().size();
        if (n == 0) return;
        cursor = Math.max(0, Math.min(n - 1, cursor + d));
        imBild();
    }

    private void imBild() {
        int h = Math.max(1, zeilenImBild());
        if (cursor < oben) oben = cursor;
        if (cursor >= oben + h) oben = cursor - h + 1;
    }

    /** l/ENTER: Ordner auf- bzw. zuklappen (l nur auf), Datei oeffnen; bleiben: Tasten bleiben im Baum */
    private void oeffnen(boolean nurAuf, boolean bleiben) {
        Zeile z = gewaehlt();
        if (z == null) return;
        Path p = z.k().pfad();
        if (z.k().ordner()) {
            if (offen.contains(p)) {
                if (nurAuf) {
                    if (!kinder(p).isEmpty()) bewegen(1);
                } else offen.remove(p);
            } else {
                offen.add(p);
            }
            zeilen = null;
            return;
        }
        Doc alt = ed.d();
        Doc d = ed.oeffnen(p);
        if (d == null) return;
        if (d != alt) ed.springMerken();
        gefolgt = p;
        ed.modus = bleiben ? "baum" : "normal";
    }

    /** h: offenen Ordner zuklappen, sonst zum Ordner darueber */
    private void zuklappen() {
        Zeile z = gewaehlt();
        if (z == null) return;
        if (z.k().ordner() && offen.contains(z.k().pfad())) {
            offen.remove(z.k().pfad());
            zeilen = null;
            return;
        }
        Path eltern = z.k().pfad().getParent();
        int i = eltern == null ? -1 : index(eltern);
        if (i >= 0) {
            cursor = i;
            imBild();
        }
    }

    // ================================================================ Maus
    /** Klick oder Rad im Baum (x, y im Fenster) */
    void maus(int x, int y, boolean klick, int rad) {
        if (rad != 0) {
            oben = Math.max(0, Math.min(Math.max(0, zeilen().size() - 1), oben + rad * ed.radZeilen));
            return;
        }
        if (!klick) return;
        int lh = ed.scr.lh;
        int i = oben + (y - my0 - lh) / lh;
        if (y < my0 + lh) {
            ed.modus = "baum";
            return;
        }
        if (i < 0 || i >= zeilen().size()) {
            ed.modus = "baum";
            return;
        }
        cursor = i;
        ed.modus = "baum";
        oeffnen(false, true);
    }

    // ================================================================ Malen
    /** links im Fenster von y0 bis y1 */
    void malen(Screen s, int y0, int y1) {
        int w = breite(s.w), cw = s.cw, lh = s.lh;
        my0 = y0;
        mh = y1 - y0;
        boolean f = fokus();
        s.rect(0, y0, w, y1 - y0, Screen.mix(E_GRUND, E_LEISTE, 160));
        s.rect(w - 2, y0, 2, y1 - y0, f ? E_TEXT : E_MATT);
        // Kopf: Wurzelordner
        List<Zeile> z = zeilen();
        String kopf = " " + (wurzel.getFileName() == null ? wurzel.toString() : wurzel.getFileName().toString()) + "/";
        s.rect(0, y0, w - 2, lh, f ? E_TEXT : E_LEISTE);
        s.clip(0, y0, w - 2 - cw / 2, lh);
        s.text(0, y0, kopf, f ? E_GRUND : E_AKZENT);
        s.noClip();
        int h = Math.max(1, (y1 - y0) / lh - 1);
        cursor = Math.max(0, Math.min(cursor, z.size() - 1));
        if (cursor < oben || cursor >= oben + h) {
            if (f) imBild();
        }
        oben = Math.max(0, Math.min(oben, Math.max(0, z.size() - h)));
        Path aktuell = ed.d().pfad == null ? null : ed.d().pfad.toAbsolutePath().normalize();
        Set<Path> inTabs = new HashSet<>();
        for (Doc d : ed.tabs) if (d.pfad != null) inTabs.add(d.pfad.toAbsolutePath().normalize());
        for (int k = 0; k < h && oben + k < z.size(); k++) {
            Zeile r = z.get(oben + k);
            int y = y0 + lh + k * lh;
            Path p = r.k().pfad();
            boolean wahl = oben + k == cursor, akt = p.equals(aktuell);
            if (wahl && f) s.rect(0, y, w - 2, lh, E_AUSWAHL);
            else if (akt) s.rect(0, y, w - 2, lh, E_ZEILE);
            if (akt) s.rect(0, y, 3, lh, E_AKZENT);
            s.clip(0, y, w - 2 - cw / 2, lh);
            int x = cw + r.tiefe() * 2 * cw;
            // Fuehrungslinien je Ebene
            for (int t = 0; t < r.tiefe(); t++) s.rect(cw + t * 2 * cw + cw / 2, y, 1, lh, Screen.mix(E_GRUND, E_MATT, 140));
            String n = p.getFileName().toString();
            int farbe;
            if (r.k().ordner()) {
                s.text(x, y, offen.contains(p) ? "▾" : "▸", E_MATT);
                n += "/";
                farbe = E_AKZENT;
            } else {
                farbe = akt ? E_HELL : inTabs.contains(p) ? E_TEXT : n.startsWith(".") ? E_MATT : Screen.mix(E_MATT, E_TEXT, 190);
            }
            s.text(x + 2 * cw, y, n, farbe);
            s.noClip();
        }
        if (z.isEmpty()) s.text(cw, y0 + lh, "(leer)", E_MATT);
        // Bildlauf: schmaler Balken rechts, wenn nicht alles passt
        if (z.size() > h) {
            int sh = h * lh, by = y0 + lh + (int) ((long) oben * sh / z.size()), bh = Math.max(lh / 2, (int) ((long) h * sh / z.size()));
            s.rect(w - 5, by, 2, Math.min(bh, y0 + lh + sh - by), E_MATT);
        }
    }

    // ================================================================ Befehle
    void befehle(Map<String, Editor.Cmd> c) {
        /** @binding Dateibaum links ein-/ausblenden (beim Einblenden ist die aktuelle Datei gewaehlt, ihre Ordner offen) */
        c.put("treeToggle", a -> umschalten());
        /** @binding Dateibaum: Tasten zum Baum (blendet ihn ein, waehlt die aktuelle Datei) */
        c.put("treeFocus", a -> zeigen());
        /** @binding Dateibaum: Tasten zurueck zum Text, der Baum bleibt sichtbar */
        c.put("treeEditor", a -> ed.modus = "normal");
        /** @binding Dateibaum: bewegen (Zahl, z. B. 1 oder -1; top/bottom; page/-page) */
        c.put("treeMove", a -> {
            String s = a.strip();
            switch (s) {
                case "top" -> {
                    cursor = 0;
                    imBild();
                }
                case "bottom" -> bewegen(Integer.MAX_VALUE / 2);
                case "page" -> bewegen(Math.max(1, zeilenImBild() - 1));
                case "-page" -> bewegen(-Math.max(1, zeilenImBild() - 1));
                default -> {
                    try {
                        bewegen(Integer.parseInt(s));
                    } catch (NumberFormatException e) {
                        ed.fehler("treeMove: Zahl, top, bottom, page oder -page erwartet");
                    }
                }
            }
        });
        /** @binding Dateibaum: Datei oeffnen (Tasten zum Text) bzw. Ordner auf-/zuklappen */
        c.put("treeOpen", a -> oeffnen(false, false));
        /** @binding Dateibaum: Ordner aufklappen (offen: hinein), Datei oeffnen */
        c.put("treeExpand", a -> oeffnen(true, false));
        /** @binding Dateibaum: Datei oeffnen, die Tasten bleiben im Baum */
        c.put("treePreview", a -> oeffnen(false, true));
        /** @binding Dateibaum: Ordner zuklappen bzw. zum Ordner darueber */
        c.put("treeCollapse", a -> zuklappen());
        /** @binding Dateibaum: Ordner neu lesen */
        c.put("treeReload", a -> {
            neuLesen();
            ed.meldung = "Dateibaum neu gelesen";
        });
        /** @binding Dateibaum: neue Datei im gewaehlten Ordner */
        c.put("treeNewFile", a -> ed.anlegen.nameFragen(ordnerHier(), "", p -> {
            kinder.remove(p.getParent());
            aufdecken(p, true);
        }));
        /** @binding Dateibaum: Pfad des Eintrags (relativ zum Projekt) in die Zwischenablage */
        c.put("treeCopyPath", a -> {
            Zeile z = gewaehlt();
            if (z == null) return;
            String r = ed.relativ(z.k().pfad());
            Editor.zwischenablage(r);
            ed.meldung = "kopiert: " + r;
        });
        /** @binding Dateibaum: Wurzel einen Ordner hoeher */
        c.put("treeRootUp", a -> {
            Path o = wurzel == null ? null : wurzel.getParent();
            if (o == null) return;
            offen.add(wurzel);
            Path alt = gewaehlt() == null ? wurzel : gewaehlt().k().pfad();
            wurzel = o;
            zeilen = null;
            int i = index(alt);
            cursor = Math.max(0, i);
            oben = Math.max(0, cursor - zeilenImBild() / 2);
        });
        /** @binding Dateibaum: gewaehlten Ordner zur Wurzel machen */
        c.put("treeRootHere", a -> {
            Zeile z = gewaehlt();
            if (z == null || !z.k().ordner()) return;
            wurzel = z.k().pfad();
            zeilen = null;
            cursor = 0;
            oben = 0;
        });
    }
}
