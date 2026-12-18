package runen;

import java.awt.Toolkit;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.StringSelection;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

/**
 * Der Editor: Zustand, Befehle (dieselben Namen wie die RUNENWERK-Editor-Lib, damit
 * keymap.config gleich aussieht), Tastenverarbeitung wie im RUNENWERK-Kernel und Malen.
 */
final class Editor {
    /*
     * Farben der Oberflaeche je Look (config.txt: look). hacker: Ueberwachungsmonitore aus den Hackerfilmen der 90er
     * (Staatsfeind Nr. 1) - fast schwarzes Nachtblau, Cyan fuer Rahmen und Schrift, Bernstein und Rot fuer Warnungen;
     * gruen: die fruehere Phosphor-Optik.
     * Reihenfolge: GRUND RASTER LEISTE TEXT HELL MATT FEHLER WARN ZEILE KONSOLE INFO AUSWAHL TREFFER TASTE AKZENT
     */
    static final int[] LOOK_HACKER = {0x01050C, 0x07172A, 0x031426, 0x36CFFF, 0xC8F4FF, 0x1C6A8A, 0xFF3355, 0xFFB000, 0x06233C, 0x00030A, 0x6CFF9E,
            0x0E4466, 0x3A3A08, 0x0B3350, 0xFFB000};
    static final int[] LOOK_GRUEN = {0x020702, 0x061006, 0x0A2412, 0x33E070, 0x8CFFB0, 0x1D7A3D, 0xFF3B5C, 0xFFB000, 0x071A0C, 0x010401, 0x7FD4FF,
            0x1E5A2E, 0x2A4A10, 0x14401F, 0x5CFFE6};
    static int E_GRUND, E_RASTER, E_LEISTE, E_TEXT, E_HELL, E_MATT, E_FEHLER, E_WARN, E_ZEILE, E_KONSOLE, E_INFO, E_AUSWAHL, E_TREFFER, E_TASTE, E_AKZENT;
    /** Kategorien und Unterkategorien in Menues der Statuszeile (abgesetzt von direkten Befehlen) */
    static final int E_MENU = 0xC77DFF;
    /** Look hacker: Rahmen mit Eckwinkeln, Lineal, Raster, Uhr */
    static boolean HUD = true;

    static {
        lookSetzen("hacker");
    }

    static void lookSetzen(String name) {
        HUD = !name.equals("gruen");
        int[] f = HUD ? LOOK_HACKER : LOOK_GRUEN;
        E_GRUND = f[0];
        E_RASTER = f[1];
        E_LEISTE = f[2];
        E_TEXT = f[3];
        E_HELL = f[4];
        E_MATT = f[5];
        E_FEHLER = f[6];
        E_WARN = f[7];
        E_ZEILE = f[8];
        E_KONSOLE = f[9];
        E_INFO = f[10];
        E_AUSWAHL = f[11];
        E_TREFFER = f[12];
        E_TASTE = f[13];
        E_AKZENT = f[14];
    }
    /** je Klasse aus {@link Highlight} */
    /**
     * Farben der Hervorhebung je Klasse (Highlight.TEXT ... FELD). Neon: kraeftige, gut unterscheidbare Farben auf
     * dem dunklen Grund, Kommentare und Satzzeichen zurueckgenommen; gruen: die fruehere Phosphor-Optik
     */
    static final int[] NEON = {0xD2F7E0, 0xC77DFF, 0xFFE45C, 0x5E9484, 0xFFB347, 0x3DE8FF, 0xFF6AD5, 0x6CFF6C, 0x7FA89C, 0x5CA8FF, 0xFF6B6B, 0xFF5C7A,
            0xB8FF5C, 0xFF4FA3, 0x9FDBFF,
            // Ausgaben: Fehler, Warnung, Info, leise, Erfolg, eigener Code, Datei:Zeile, Abschnitt
            0xFF4D5E, 0xFFC23D, 0x5CA8FF, 0x4F7389, 0x5CFF8A, 0xFFFFFF, 0xFF6AD5, 0xC77DFF};
    /** hacker: Weiss-Cyan auf Nachtblau, Schluesselwoerter Cyan, Kontrollfluss Pink, Strings Phosphorgruen, Zahlen Bernstein */
    static final int[] HACKER = {0xD6F3FF, 0x2FB8FF, 0x8DFF5A, 0x3B6A84, 0xFFB547, 0x5CFFE0, 0x2FB8FF, 0xFFFFFF, 0x5E8BA3, 0x9FD8FF, 0xFF8A3D, 0xFF5C6E,
            0x8DFF5A, 0xFF4F8B, 0xA8E6FF,
            // Ausgaben: Fehler, Warnung, Info, leise, Erfolg, eigener Code, Datei:Zeile, Abschnitt
            0xFF4D5E, 0xFFB547, 0x2FB8FF, 0x3B6A84, 0x5CFF8A, 0xFFFFFF, 0xFF4F8B, 0xB98CFF};
    static final int[] GRUEN = {0x33E070, 0x5CFFE6, 0xFF9F43, 0x1D7A3D, 0xE8FF5C, 0x7FD4FF, 0x5CFFE6, 0x8CFFB0, 0x2FB85A, 0xE8FF5C, 0xFFB000, 0xFF5C7A,
            0xB8FF5C, 0x5CFFE6, 0x33E070,
            // Ausgaben: Fehler, Warnung, Info, leise, Erfolg, eigener Code, Datei:Zeile, Abschnitt
            0xFF3B5C, 0xFFB000, 0x7FD4FF, 0x1D7A3D, 0xB8FF5C, 0xE6FFE6, 0x5CFFE6, 0xE8FF5C};
    static int[] FARBEN = HACKER;

    interface Cmd {
        void run(String arg);
    }

    record Sprung(Path pfad, int pos) {}

    final Screen scr = new Screen();
    final Map<String, Cmd> cmds = new HashMap<>();
    final Keymap km = new Keymap();
    /** Tastaturlayout des Editors (en_US, de_DE, prog), unabhaengig vom Betriebssystem */
    final Tastatur tb = new Tastatur(km);
    /** Eingabesprache des Betriebssystems (set system auto); Main fragt das Fenster */
    java.util.function.Supplier<java.util.Locale> osLayout = java.util.Locale::getDefault;
    final Mapping mp = new Mapping();
    final Indexer index;
    final Lsp tsLsp, javaLsp;
    final FileManager fm;
    /** OpenAPI-Ansicht fuer YAML-Dateien */
    final OpenApi oa;
    /** Diff-Ansicht (Datei gegen Commit, Pull Requests) */
    final Unterschied unterschied;
    /** Pull Requests im SCM-Manager */
    final Scm scm;
    /** Pull Request nebeneinander */
    final PrAnsicht prAnsicht;
    final CodeAktion codeAktion = new CodeAktion(this);
    final Vim vim;
    final Werkzeug wz;
    /** Dateien, Java-Typen und React-Komponenten anlegen (Leertaste n) */
    final Anlegen anlegen;
    /** Mattermost (Leertaste m) */
    final Mattermost mm;
    /** Emoji-Auswahl (Strg+E im Insert-Mode) */
    final EmojiWahl emoji;
    /** Jira (Leertaste j) */
    final Jira jira;
    /** Selbst-Update ueber die GitHub-Releases */
    final Aktualisierung aktualisierung;
    /** Mailclient fuer Exchange (EWS, Leertaste e) */
    final Mail mail;
    /** Personen: SCM, Mail, Mattermost, Anrede, Name, ID (personen.tsv) */
    final Personen personen;
    /** Templates (templates/*.template) */
    final Vorlagen vorlagen;
    /** Formular-Fenster (z. B. Personen) */
    final Formular formular;
    /** Beziehungen der SQL-Tabellen als Grafik */
    final Beziehungen beziehungen;
    /** Dateibaum links (Strg+N) */
    final Dateibaum baum;
    /** Versionen von Dateien unter einem Alias, ausserhalb des Projekts (Leertaste v) */
    final Versionen versionen;
    Runnable neuMalen = () -> {}, beenden = () -> {}, vollbild = () -> {};

    // Einstellungen (config.txt neben der Jar)
    final Path konfig;
    final Konfig kf;
    Path keymapPfad, mappingPfad;
    int schriftGroesse = 15, einzug = 2, tabBreite = 4;
    String schrift = "JetBrains Mono, Cascadia Mono, Consolas, SF Mono, Menlo, DejaVu Sans Mono, Liberation Mono, Monospaced";
    boolean autoVervollst = true;
    /** Cursor blinkt (cursor.blink); blinkAn = sichtbare Phase, Main schaltet sie um */
    boolean blinken = true, blinkAn = true;
    long letzteTaste;
    double skala = 1;
    List<String> lspBefehl = List.of("typescript-language-server", "--stdio");
    String compileBefehl = "npm run build", compileFastBefehl = "npx tsc --noEmit", javaCompileBefehl = "";
    final List<String> startDateien = new ArrayList<>();

    /** TypeScript-Arbeitsbereich (Hauptordner) und Java-Arbeitsbereich */
    Path arbeitsordner, javaOrdner;
    final List<Doc> tabs = new ArrayList<>();
    int aktiv;
    String modus = "normal";
    /** OpenAPI-Generatoren im Java-Arbeitsbereich (aus den pom.xml) */
    List<Generator.Ausgabe> generatoren = List.of();

    // Tastenfolgen
    private String folge = "", folgeBefehl;
    private final Timer folgeUhr;
    private final Timer lspUhr;

    // Terminal
    final List<String> konsole = new ArrayList<>();
    final List<Integer> konsoleFarbe = new ArrayList<>();
    final StringBuilder eingabe = new StringBuilder();
    final List<String> verlauf = new ArrayList<>();
    int verlaufPos;
    boolean konsoleOffen;
    private String konsoleVorModus = "normal";
    private Process laufend;

    // Fenster mit Eingabe
    boolean popupOffen;
    String popupTitel = "", popupBefehl = "", popupVorModus = "normal";
    final StringBuilder popupEingabe = new StringBuilder();

    String meldung;
    int meldungFarbe = E_WARN;
    /** Hover-Text des Language Servers */
    List<String> info;

    // Vervollstaendigung
    List<Map<String, Object>> vorschlaege = List.of();
    List<Map<String, Object>> gefiltert = List.of();
    int vorschlagWahl, vorschlagAnf;
    boolean vorschlagOffen;
    private String vorschlagVorModus = "insert";

    final Deque<Sprung> spruenge = new ArrayDeque<>();
    String suche = "";
    boolean sucheZeigen;
    final Map<String, List<Doc.Diag>> diagnosen = new HashMap<>();

    private String vorGruppe, jetztGruppe;
    private int tiefe;
    /** beim Wiederholen mit Zaehler nur ein Undo-Stand */
    private boolean merkSperre;

    Editor(Path konfig) {
        this.konfig = konfig;
        kf = new Konfig(konfig.resolve("config.txt"));
        keymapPfad = konfig.resolve("keymap.config");
        mappingPfad = konfig.resolve("mapping");
        index = new Indexer(() -> SwingUtilities.invokeLater(() -> {
            Editor.this.fm.indexFertig();
            neuMalen.run();
        }));
        tsLsp = new Lsp("TS", hoerer("TS"));
        javaLsp = new Lsp("Java", hoerer("Java"));
        javaLsp.hinweis = "jdtls ist in der Jar eingebaut; diese Jar wurde ohne gebaut (oder java.lsp.home in config.txt setzen)";
        fm = new FileManager(this);
        vim = new Vim(this);
        wz = new Werkzeug(this);
        anlegen = new Anlegen(this);
        mm = new Mattermost(this);
        emoji = new EmojiWahl(this);
        jira = new Jira(this);
        aktualisierung = new Aktualisierung(this);
        mail = new Mail(this);
        personen = new Personen(this);
        vorlagen = new Vorlagen(this);
        formular = new Formular(this);
        beziehungen = new Beziehungen(this);
        baum = new Dateibaum(this);
        versionen = new Versionen(this);
        oa = new OpenApi(this);
        unterschied = new Unterschied(this);
        scm = new Scm(this);
        prAnsicht = new PrAnsicht(this);
        folgeUhr = new Timer(1000, e -> {
            // angefangene Folge nach 1 s allein ausfuehren
            String alt = folgeBefehl;
            folge = "";
            folgeBefehl = null;
            if (alt != null) ausfuehren(alt, 0);
            nachBefehl();
            neuMalen.run();
        });
        folgeUhr.setRepeats(false);
        lspUhr = new Timer(250, e -> lspSync());
        lspUhr.setRepeats(false);
        befehle();
        fm.befehle(cmds);
        vim.befehle(cmds);
        wz.befehle(cmds);
        anlegen.befehle(cmds);
        mm.befehle(cmds);
        emoji.befehle(cmds);
        jira.befehle(cmds);
        aktualisierung.befehle(cmds);
        mail.befehle(cmds);
        personen.befehle(cmds);
        vorlagen.befehle(cmds);
        formular.befehle(cmds);
        beziehungen.befehle(cmds);
        baum.befehle(cmds);
        versionen.befehle(cmds);
        oa.befehle(cmds);
        unterschied.befehle(cmds);
        scm.befehle(cmds);
        prAnsicht.befehle(cmds);
        codeAktion.befehle(cmds);
        tabs.add(new Doc());
    }

    private Lsp.Hoerer hoerer(String name) {
        return new Lsp.Hoerer() {
            public void diagnosen(String uri, List<Object> l) {
                diagnosenSetzen(uri, l);
                neuMalen.run();
            }

            public void meldung(String text, boolean fehler) {
                if (fehler) fehler(text);
                else print(text);
                neuMalen.run();
            }

            public boolean bearbeiten(Object edit) {
                int n = editAnwenden(edit);
                neuMalen.run();
                return n >= 0;
            }

            public void bereit() {
                print(name + " Language Server bereit");
                lspSync();
                if (name.equals("Java")) wz.generatorenPruefen();
                neuMalen.run();
            }
        };
    }

    /** Language Server fuer einen Text (TS/JS oder Java), sonst null */
    Lsp lspFuer(Doc d) {
        String a = d.lspArt();
        if (a == null) return null;
        return a.equals("java") ? javaLsp : tsLsp;
    }

    Doc d() {
        return tabs.get(aktiv);
    }

    // ================================================================ Start und Einstellungen
    void start(String[] args) {
        konfigLesen();
        keymapLaden();
        modus = km.start;
        Path ziel = null;
        for (String a : args) {
            Path p = Paths.get(a).toAbsolutePath().normalize();
            if (Files.isDirectory(p) && ziel == null) ziel = p;
            else startDateien.add(p.toString());
        }
        if (ziel == null && !startDateien.isEmpty()) ziel = Paths.get(startDateien.get(0)).getParent();
        String ts = kf.get("ts.workspace", null), java = kf.get("java.workspace", null);
        if (ziel == null && ts != null) ziel = aufloesenVon(konfig, ts);
        if (java != null) {
            Path j = aufloesenVon(konfig, java);
            if (Files.isDirectory(j)) javaOrdner = j;
            else fehler("java.workspace gibt es nicht: " + j);
        }
        if (ziel != null && Files.isDirectory(ziel)) {
            arbeitsordnerSetzen(ziel);
        } else if (javaOrdner != null) {
            arbeitsbereicheAn();
        } else {
            popupOpen("TypeScript-Arbeitsbereich waehlen (wird in config.txt gespeichert):", "workdir", ts != null ? ts : System.getProperty("user.home"));
        }
        print("RUNENWERK JS - Editor fuer TypeScript, React, Java und SQL. help zeigt die Befehle. Konfiguration: " + kf.pfad);
        mm.starten();
        jira.starten();
        mail.starten();
        aktualisierung.beimStart();
    }

    private static Path aufloesenVon(Path basis, String s) {
        s = s.trim();
        if (s.startsWith("~")) s = System.getProperty("user.home") + s.substring(1);
        return basis.resolve(s).toAbsolutePath().normalize();
    }

    void konfigLesen() {
        kf.lesen();
        Netz.konfig = kf;
        for (String f : kf.fehler) farbig(f, E_WARN);
        schriftGroesse = Math.max(6, Math.min(72, kf.zahl("font.size", 15)));
        String look = kf.get("look", "hacker");
        lookSetzen(look);
        String sf = kf.get("syntax.farben", "auto");
        if (sf.equals("auto")) sf = look.equals("gruen") ? "gruen" : "hacker";
        FARBEN = sf.equals("gruen") ? GRUEN : sf.equals("neon") ? NEON : HACKER;
        blinken = kf.an("cursor.blink", true);
        schrift = kf.get("font", schrift);
        einzug = Math.max(1, kf.zahl("indent", 2));
        tabBreite = Math.max(1, kf.zahl("tabWidth", 4));
        autoVervollst = kf.an("autoComplete", true);
        index.maxGroesse = kf.zahl("maxFileSize", 1024) * 1024L;
        String l = kf.get("ts.lsp", "typescript-language-server --stdio");
        lspBefehl = l.isBlank() || l.equals("off") ? List.of() : List.of(l.split("\\s+"));
        keymapPfad = konfig.resolve(kf.get("keymap", "keymap.config"));
        mappingPfad = konfig.resolve(kf.get("mapping", "mapping"));
        compileBefehl = kf.get("compile", "npm run build");
        compileFastBefehl = kf.get("compileFast", "npx tsc --noEmit");
        javaCompileBefehl = kf.get("java.compile", "");
        startDateien.clear();
        startDateien.addAll(kf.alle("open"));
        wz.db.konfigurieren(kf, konfig);
        for (String f : wz.db.fehler) farbig(f, E_WARN);
    }

    /** set NAME WERT im Terminal: wie in config.txt, nur fuer diese Sitzung */
    void einstellung(String rest) {
        String[] t = rest.split("\\s+", 2);
        String wert = t.length > 1 ? t[1] : "";
        try {
            switch (t[0]) {
                case "fontSize", "font.size" -> schriftGroesse = Math.max(6, Math.min(72, Integer.parseInt(wert)));
                case "font" -> schrift = wert;
                case "indent" -> einzug = Math.max(1, Integer.parseInt(wert));
                case "tabWidth" -> tabBreite = Math.max(1, Integer.parseInt(wert));
                case "autoComplete" -> autoVervollst = wert.equals("on") || wert.equals("true");
                case "maxFileSize" -> index.maxGroesse = Long.parseLong(wert) * 1024;
                default -> {
                    fehler("unbekannte Einstellung " + t[0] + " (font.size, font, indent, tabWidth, autoComplete, maxFileSize)");
                    return;
                }
            }
        } catch (NumberFormatException e) {
            fehler("keine Zahl: " + wert);
            return;
        }
        schriftAn();
    }

    void schriftAn() {
        scr.setFont(schrift, (int) Math.round(schriftGroesse * skala));
    }

    void keymapLaden() {
        // die Vorgabe aus der Jar zuerst, keymap.config ergaenzt und ueberschreibt sie
        km.lesen(keymapPfad, Main.class.getResourceAsStream("/vorgaben/keymap.config"));
        // Maus, Strg+[ und das Hover-Fenster: frueher fest im Programm
        km.dazuLesen(konfig.resolve("sondertasten.config"), Main.class.getResourceAsStream("/vorgaben/sondertasten.config"));
        tb.an(osLayout.get());
        for (String f : km.fehler) farbig(f, E_WARN);
        mp.laden(mappingPfad);
        for (String f : mp.fehler) farbig(f, E_WARN);
        print("keymap: Layout " + tb.aktiv + " (" + String.join(", ", tb.liste) + "; System " + (tb.system == null ? "unbekannt" : tb.system) + "), Modes " + km.modes.size() + ", Mapping-Funktionen " + mp.funs.size());
    }

    /** TypeScript-Arbeitsbereich setzen (Index und Language Server neu) */
    void arbeitsordnerSetzen(Path p) {
        p = p.toAbsolutePath().normalize();
        if (!Files.isDirectory(p)) {
            fehler("kein Ordner: " + p);
            return;
        }
        arbeitsordner = p;
        arbeitsbereicheAn();
        if (!lspBefehl.isEmpty()) tsLsp.start(p, lspBefehl);
        for (String s : startDateien) oeffnen(aufloesen(s));
        startDateien.clear();
    }

    /** Java-Arbeitsbereich setzen */
    void javaOrdnerSetzen(Path p) {
        p = p.toAbsolutePath().normalize();
        if (!Files.isDirectory(p)) {
            fehler("kein Ordner: " + p);
            return;
        }
        javaOrdner = p;
        arbeitsbereicheAn();
    }

    /** Index ueber beide Arbeitsbereiche, Java Language Server */
    void arbeitsbereicheAn() {
        diagnosen.clear();
        for (Doc t : tabs) {
            t.lspOffen = false;
            t.diags = new ArrayList<>();
        }
        List<Indexer.Wurzel> w = new ArrayList<>();
        if (arbeitsordner != null) {
            w.add(new Indexer.Wurzel(arbeitsordner, name(arbeitsordner), List.of(kf.get("ts.ignore", "node_modules /build").split("\\s+"))));
            print("TypeScript-Arbeitsbereich: " + arbeitsordner);
        }
        if (javaOrdner != null) {
            wz.generatorenSuchen();
            w.add(new Indexer.Wurzel(javaOrdner, name(javaOrdner), List.of(kf.get("java.ignore", "target /build .gradle /bin /out").split("\\s+")), wz.generatorOrdner()));
            print("Java-Arbeitsbereich: " + javaOrdner);
        }
        index.setWurzeln(w);
        fm.zuruecksetzen();
        wz.gitLesen();
        if (javaOrdner != null && !javaOrdner.equals(javaLspOrdner)) javaLspStarten();
    }

    private Path javaLspOrdner;
    /** schon einmal nach einem Abbruch neu gestartet */
    private boolean javaLspNeu;

    void javaLspStarten() {
        if (javaOrdner == null) return;
        javaLspOrdner = javaOrdner;
        javaLsp.stop();
        javaLsp.status = "startet";
        Path ordner = javaOrdner;
        long seit = System.currentTimeMillis() - 2000;
        javaLsp.logGruende = () -> wz.jdtlsLog(seit);
        boolean[] nochmal = {false};
        javaLsp.neustart = code -> {
            // Abbruch beim Start (13): alte Konfiguration/Arbeitsdaten verwerfen und einmal neu starten
            if (code != 13 || nochmal[0] || javaLspNeu) return false;
            javaLspNeu = true;
            farbig("Java Language Server brach ab (13) - neu mit dem eingebauten jdtls und frischer Konfiguration", E_WARN);
            wz.nurEingebaut = true;
            if (kf.get("java.lsp.home", null) != null) {
                farbig("java.lsp.home aus config.txt entfernt (" + kf.get("java.lsp.home", "") + " war defekt)", E_WARN);
                kf.setzen("java.lsp.home", "");
            }
            wz.jdtlsAufraeumen();
            javaLspOrdner = null;
            javaLspStarten();
            return true;
        };
        wz.javaLspVorbereiten(b -> {
            if (!ordner.equals(javaOrdner)) return;
            javaLsp.start(ordner, b, wz.javaEinstellungen(), Json.obj("settings", wz.javaEinstellungen(), "extendedClientCapabilities",
                    Json.obj("classFileContentsSupport", false)));
        });
    }

    static String name(Path p) {
        return p.getFileName() == null ? p.toString() : p.getFileName().toString();
    }

    Path aufloesen(String s) {
        s = s.trim();
        if (s.startsWith("~")) s = System.getProperty("user.home") + s.substring(1);
        Path p = Paths.get(s);
        if (!p.isAbsolute()) p = (arbeitsordner != null ? arbeitsordner : javaOrdner != null ? javaOrdner : Paths.get("")).resolve(p);
        return p.toAbsolutePath().normalize();
    }

    /** Arbeitsbereich, in dem p liegt (Java zuerst, falls verschachtelt), oder null */
    Path bereichVon(Path p) {
        if (p == null) return null;
        if (javaOrdner != null && p.startsWith(javaOrdner)) return javaOrdner;
        if (arbeitsordner != null && p.startsWith(arbeitsordner)) return arbeitsordner;
        return null;
    }

    String relativ(Path p) {
        if (p == null) return "[neu]";
        Path b = bereichVon(p);
        if (b == null) return p.toString();
        String r = b.relativize(p).toString().replace('\\', '/');
        return arbeitsordner != null && javaOrdner != null ? name(b) + "/" + r : r;
    }

    // ================================================================ Tasten (wie taste_verarbeiten im Kernel)
    void taste(String name, int code) {
        blinkAn = true;
        letzteTaste = System.currentTimeMillis();
        // sondertasten.config: mode immer gilt vor jedem Mode
        String immer = km.befehl("immer", name);
        if (immer != null) {
            ausfuehren(immer, code);
            nachBefehl();
            neuMalen.run();
            return;
        }
        meldung = null;
        meldungFarbe = E_WARN;
        if (info != null) {
            // jede Taste schliesst das Hover-Fenster; in mode info belegte tun sonst nichts
            info = null;
            String b = km.befehl("info", name);
            if (b != null) {
                ausfuehren(b, code);
                neuMalen.run();
                return;
            }
        }
        vim.vorTaste(name, code);
        verarbeiten(name, code);
        nachBefehl();
        vim.nachTaste();
        neuMalen.run();
    }

    /** Taste aus einem Makro oder der Punkt-Wiederholung */
    void tasteIntern(String name, int code) {
        verarbeiten(name, code);
        nachBefehl();
    }

    boolean folgeLeer() {
        return folge.isEmpty();
    }

    private void verarbeiten(String name, int code) {
        if (!km.modeDa(modus)) {
            farbig("Mode " + modus + " steht nicht in keymap.config", E_WARN);
            modus = km.start;
        }
        String f = folge.isEmpty() ? name : folge + " " + name;
        String b = km.befehl(modus, f);
        if (km.vorsilbe(modus, f)) {
            folge = f;
            folgeBefehl = b;
            // Menue (keymap.config: menu ... { }): bleibt offen bis zu einem Befehl oder ESC
            if (km.menu(modus, f) != null) folgeUhr.stop();
            else folgeUhr.restart();
            return;
        }
        if (b != null) {
            folge = "";
            folgeUhr.stop();
            ausfuehrenMitZaehler(b);
            return;
        }
        if (!folge.isEmpty() && km.menu(modus, folge) != null) {
            if (name.equals("ESC")) {
                folge = "";
                folgeBefehl = null;
            } else if (name.equals("BACKSPACE")) {
                // eine Ebene hoeher (oder zu, wenn darueber kein Menue ist)
                int l = folge.lastIndexOf(' ');
                folge = l < 0 || km.menu(modus, folge.substring(0, l)) == null ? "" : folge.substring(0, l);
                folgeBefehl = null;
            } else {
                meldung = name + " gibt es in diesem Menue nicht (ESC schliesst, BACKSPACE zurueck)";
            }
            return;
        }
        if (!folge.isEmpty()) {
            // angefangene Folge passt nicht weiter: sie allein ausfuehren, dann die Taste neu
            String alt = folgeBefehl;
            folge = "";
            folgeBefehl = null;
            folgeUhr.stop();
            if (alt != null) ausfuehrenMitZaehler(alt);
            verarbeiten(name, code);
            return;
        }
        if (code >= 32) {
            String a = km.befehl(modus, "ANY");
            if (a != null) ausfuehren(a, code);
        }
    }

    /**
     * Belegung ausfuehren; hat der Befehl den Zaehler (3x, 5p) nicht selbst genommen,
     * wird er so oft wiederholt.
     */
    private void ausfuehrenMitZaehler(String b) {
        String name = b.strip().split("\\s+", 2)[0];
        ausfuehren(b, 0);
        if (vim.zaehler <= 0 || name.equals("count") || name.equals("countZero")) return;
        int n = vim.zaehler;
        vim.zaehler = 0;
        merkSperre = true;
        try {
            for (int i = 1; i < n; i++) ausfuehren(b, 0);
        } finally {
            merkSperre = false;
        }
    }

    /** Befehlszeile wie im Terminal: NAME ARGUMENTE; code (ANY) kommt als Zeichen dazu */
    void ausfuehren(String zeile, int code) {
        zeile = zeile.strip();
        if (zeile.isEmpty()) return;
        if (code == 0 && vim.ersetzenBefehl(zeile)) return;
        int sp = zeile.indexOf(' ');
        String name = sp < 0 ? zeile : zeile.substring(0, sp);
        String rest = sp < 0 ? "" : zeile.substring(sp + 1).strip();
        if (code > 0) {
            String c = new String(Character.toChars(code));
            rest = rest.isEmpty() ? c : rest + " " + c;
        }
        befehl(name, rest);
    }

    void befehl(String name, String arg) {
        if (tiefe > 64) {
            fehler("Mapping zu tief verschachtelt: " + name);
            return;
        }
        tiefe++;
        try {
            Cmd c = cmds.get(name);
            Mapping.Fun f;
            if (c != null) {
                c.run(arg);
            } else if ((f = mp.funs.get(name)) != null) {
                mp.ausfuehren(f, arg, this::befehl);
            } else if (name.matches("\\d+")) {
                gotoLine(Integer.parseInt(name));
            } else if (name.equals("$")) {
                gotoLine(d().zeilen());
            } else {
                fehler("unbekannter Befehl: " + name);
            }
        } catch (RuntimeException e) {
            fehler(name + ": " + e + "  (Details in start.log)");
            protokoll("Befehl " + name + " " + arg, e);
        } finally {
            tiefe--;
        }
    }

    /** neuen Terminal-Tab in ordner oeffnen (titel null: "terminal N") */
    Doc terminalOeffnen(Path ordner, String titel) {
        Doc t = new Doc();
        int nr = 1;
        for (Doc x : tabs) if (x.term != null) nr = Math.max(nr, x.term.nr + 1);
        t.term = new Terminal(this, t, ordner, nr);
        t.term.titel = titel;
        Doc alt = d();
        if (tabs.size() == 1 && alt.pfad == null && alt.term == null && !alt.geaendert && alt.t.length() == 0) tabs.set(0, t);
        else tabs.add(t);
        aktiv = tabs.indexOf(t);
        t.term.starten();
        return t;
    }

        /** letzte Exception (fuer Tests) */
    Throwable letzterFehler;

    /** Exception mit Stacktrace nach start.log */
    void protokoll(String was, Throwable e) {
        letzterFehler = e;
        java.io.StringWriter w = new java.io.StringWriter();
        e.printStackTrace(new java.io.PrintWriter(w));
        Main.log(was + ": " + w);
    }

        private void nachBefehl() {
        vorGruppe = jetztGruppe;
        jetztGruppe = null;
        Doc d = d();
        d.cursor = Math.max(0, Math.min(d.cursor, d.t.length()));
        if (vim.visArt != 0 && !modus.equals("visual") && !modus.equals("char")) vim.visualEnde();
        // Tabelle gehoert zur Datei: nach einem Wechsel ohne Tabelle zurueck in den Normal-Mode
        if (modus.equals("result") && !wz.tabelleOffen()) modus = "normal";
        // OpenAPI-Ansicht gehoert zur Datei: nach einem Tab-Wechsel normaler Puffer
        if (modus.equals("openapi") && !oa.sichtbar()) modus = "normal";
        if (oa.aktiv && !modus.equals("openapi") && !modus.equals("popup") && !modus.equals("picker")) oa.aktiv = false;
        if (modus.equals("pullrequests") && !scm.offen) modus = "normal";
        if (modus.equals("prdiff") && !prAnsicht.aktiv) modus = scm.offen ? "pullrequests" : "normal";
        if (prAnsicht.aktiv && !prAnsicht.sichtbar()) prAnsicht.aktiv = false;
        // schreibgeschuetzte Puffer (bindings): eigener Mode nurlesen (wie normal, q schliesst)
        if (d.nurLesen) {
            if (modus.equals("insert") || modus.equals("replace")) meldung = d.name() + " ist schreibgeschuetzt";
            if (modus.equals("normal") || modus.equals("insert") || modus.equals("replace")) modus = km.modeDa("nurlesen") ? "nurlesen" : "normal";
            if (d.abgewiesen) {
                d.abgewiesen = false;
                meldung = d.name() + " ist schreibgeschuetzt";
            }
        } else if (modus.equals("nurlesen")) {
            modus = "normal";
        }
        if (modus.equals("baum") && !baum.sichtbar) modus = "normal";
        // Beziehungsansicht: eigener Mode mit ihren Tasten
        if (d.er != null && (modus.equals("normal") || modus.equals("nurlesen") || modus.equals("insert"))) modus = "er";
        else if (d.er == null && modus.equals("er")) modus = "normal";
        if (modus.equals("normal") || modus.equals("nurlesen")) {
            // im Normal-Mode steht der Cursor auf einem Zeichen, nicht hinter der Zeile
            int z = d.zeileVon(d.cursor);
            if (d.cursor == d.ende(z) && d.cursor > d.anf(z)) d.cursor--;
        }
        if (d.lspVersion != d.version) lspUhr.restart();
    }

    /** Undo-Stand merken; gleiche Gruppe hintereinander (tippen) gibt nur einen Stand */
    void merken(String gruppe) {
        jetztGruppe = gruppe;
        if (merkSperre || (gruppe != null && gruppe.equals(vorGruppe))) return;
        d().merken();
    }

    // ================================================================ Befehle
    private void reg(String name, Cmd c) {
        cmds.put(name, c);
    }

    private void befehle() {
        /**
         * @binding Wechselt in den angegebenen Mode (z. B. insert, normal)
         * @binding-arg insert = Insert-Mode
         * @binding-arg normal = Normal-Mode
         * @binding-arg replace = Replace-Mode (ueberschreiben)
         */
        reg("switchState", a -> {
            if (a.trim().equals("insert") && !modus.equals("insert")) {
                switchState(a);
                vim.insertMitZaehler();
            } else {
                switchState(a);
            }
        });
        // ------------------------------------------------ Bewegen
        /** @binding Cursor ein Zeichen nach links */
        reg("cursorLeft", a -> {
            Doc d = d();
            if (d.cursor > d.anf(d.zeileVon(d.cursor))) d.cursor--;
            d.spalteMerk = -1;
        });
        /** @binding Cursor ein Zeichen nach rechts */
        reg("cursorRight", a -> {
            Doc d = d();
            if (d.cursor < d.ende(d.zeileVon(d.cursor))) d.cursor++;
            d.spalteMerk = -1;
        });
        /** @binding Cursor eine Zeile nach oben */
        reg("cursorUp", a -> zeileWechseln(-1));
        /** @binding Cursor eine Zeile nach unten */
        reg("cursorDown", a -> zeileWechseln(1));
        /** @binding Cursor an den Zeilenanfang */
        reg("lineStart", a -> {
            Doc d = d();
            d.cursor = d.anf(d.zeileVon(d.cursor));
            d.spalteMerk = -1;
        });
        /** @binding Cursor an das Zeilenende */
        reg("lineEnd", a -> {
            Doc d = d();
            d.cursor = d.ende(d.zeileVon(d.cursor));
            d.spalteMerk = -1;
        });
        /** @binding Cursor auf das erste Zeichen der Zeile, das kein Leerraum ist */
        reg("firstNonBlank", a -> firstNonBlank());
        /** @binding Cursor zum naechsten Wort */
        reg("wordForward", a -> {
            Doc d = d();
            d.cursor = wortVor(d, d.cursor);
            d.spalteMerk = -1;
        });
        /** @binding Cursor zum vorigen Wort */
        reg("wordBack", a -> {
            Doc d = d();
            d.cursor = wortZurueck(d, d.cursor);
            d.spalteMerk = -1;
        });
        /** @binding Cursor an den Anfang der Datei */
        reg("gotoTop", a -> {
            springMerken();
            d().cursor = 0;
        });
        /** @binding Cursor an das Ende der Datei */
        reg("gotoBottom", a -> {
            springMerken();
            Doc d = d();
            d.cursor = d.anf(d.zeilen() - 1);
        });
        /** @binding Springt zur Zeile N */
        reg("gotoLine", a -> gotoLine(zahl(a, 1)));
        /** @binding Eine Bildschirmseite nach unten */
        reg("pageDown", a -> {
            Doc d = d();
            int n = textZeilen();
            d.oben = Math.min(d.zeilen() - 1, d.oben + n);
            zeileWechseln(n);
        });
        /** @binding Eine Bildschirmseite nach oben */
        reg("pageUp", a -> {
            Doc d = d();
            int n = textZeilen();
            d.oben = Math.max(0, d.oben - n);
            zeileWechseln(-n);
        });
        // ------------------------------------------------ Aendern
        /** @binding Fuegt den angegebenen Text am Cursor ein */
        reg("insertText", a -> {
            merken(null);
            d().einfuegen(d().cursor, a);
        });
        /** @binding Fuegt das getippte Zeichen ein */
        reg("insertChar", this::insertChar);
        /** @binding Neue Zeile mit der Einrueckung der aktuellen */
        reg("newline", a -> newline());
        /** @binding Loescht das Zeichen vor dem Cursor */
        reg("backspace", a -> backspace());
        /** @binding Loescht das Zeichen unter dem Cursor */
        reg("deleteChar", a -> {
            Doc d = d();
            boolean ins = modus.equals("insert");
            if (d.cursor >= d.t.length() || (!ins && d.at(d.cursor) == '\n')) return;
            merken(ins ? "tippen" : null);
            d.loeschen(d.cursor, Character.isHighSurrogate(d.at(d.cursor)) ? 2 : 1);
        });
        /** @binding Fuegt die Systemzwischenablage am Cursor ein */
        reg("pasteClipboard", a -> {
            String s = ausZwischenablage();
            if (s == null || s.isEmpty()) return;
            merken(null);
            d().einfuegen(d().cursor, s.replace("\r\n", "\n"));
        });
        // Speicherbaenke: Strg+C/Strg+V mit Ziffer; 0 Standardregister, 1 Systemzwischenablage, 2-9 eigene
        /** @binding Kopiert in Speicherbank 0-9 (1 = Systemzwischenablage, 0 = Standardregister wie p): Auswahl, Zeile, Eingabefeld oder Zelle */
        reg("bankCopy", a -> bankKopieren(bankNr(a)));
        /** @binding Ergebnistabelle: kopiert die ganze Zeile kommagetrennt in Speicherbank 0-9 */
        reg("bankCopyRow", a -> {
            int n = bankNr(a);
            if (n < 0) return;
            String z = wz.zeileKommagetrennt();
            if (z == null) {
                meldung = "keine Zeile gewaehlt (Kopfzeile)";
                return;
            }
            vim.bankSetzen(n, new Vim.Reg(z, Vim.ZEICHEN));
            meldung = "Zeile (kommagetrennt) -> " + bankName(n);
        });
        /** @binding Kopiert eine Speicherbank in eine andere (erste Ziffer von, zweite nach) */
        reg("bankTransfer", this::bankUmkopieren);
        /** @binding Fuegt Speicherbank 0-9 ein (1 = Systemzwischenablage, 0 = zuletzt Geloeschtes/Kopiertes) */
        reg("bankPaste", a -> bankEinfuegen(bankNr(a)));
        /** @binding Neue Zeile unter der aktuellen, Insert-Mode */
        reg("openLineBelow", a -> {
            Doc d = d();
            merken(null);
            int z = d.zeileVon(d.cursor);
            String e = einrueckung(d.zeile(z));
            d.cursor = d.ende(z);
            d.einfuegen(d.cursor, "\n" + e);
            state("insert");
        });
        /** @binding Neue Zeile ueber der aktuellen, Insert-Mode */
        reg("openLineAbove", a -> {
            Doc d = d();
            merken(null);
            int z = d.zeileVon(d.cursor);
            String e = einrueckung(d.zeile(z));
            int an = d.anf(z);
            d.einfuegen(an, e + "\n");
            d.cursor = an + e.length();
            state("insert");
        });
        /** @binding Rueckt ein (Tabulator bzw. Leerzeichen) */
        reg("indent", a -> {
            Doc d = d();
            merken("tippen");
            int v = vspalte(d, d.cursor);
            d.einfuegen(d.cursor, " ".repeat(einzug - v % einzug));
        });
        /** @binding Insert-Mode hinter dem Cursor */
        reg("appendAfter", a -> {
            Doc d = d();
            if (d.cursor < d.ende(d.zeileVon(d.cursor))) d.cursor++;
            state("insert");
            vim.insertMitZaehler();
        });
        /** @binding Insert-Mode am Zeilenende */
        reg("appendLineEnd", a -> {
            Doc d = d();
            d.cursor = d.ende(d.zeileVon(d.cursor));
            state("insert");
            vim.insertMitZaehler();
        });
        /** @binding Insert-Mode vor dem ersten Zeichen der Zeile */
        reg("insertLineStart", a -> {
            firstNonBlank();
            state("insert");
            vim.insertMitZaehler();
        });
        /** @binding Rueckgaengig */
        reg("undo", a -> {
            vim.nichtMerken = true;
            if (!d().undo()) meldung = "nichts mehr rueckgaengig zu machen";
            else d().cursor = Math.min(d().cursor, d().t.length());
        });
        /** @binding Wiederherstellen */
        reg("redo", a -> {
            vim.nichtMerken = true;
            if (!d().redo()) meldung = "nichts zu wiederholen";
        });
        // ------------------------------------------------ Suchen im Text
        /** @binding Suche im Text vorwaerts (fragt nach dem Suchtext) */
        reg("find", a -> popupOpen("Suchen im Text (/):", "findText", ""));
        /** @binding Suche im Text rueckwaerts (fragt nach dem Suchtext) */
        reg("findBack", a -> popupOpen("Rueckwaerts suchen (?):", "findTextBack", ""));
        /** @binding Sucht den angegebenen Text vorwaerts */
        reg("findText", a -> {
            if (!a.isEmpty()) suche = a;
            vim.sucheRueck = false;
            findNext(true);
        });
        /** @binding Sucht den angegebenen Text rueckwaerts */
        reg("findTextBack", a -> {
            if (!a.isEmpty()) suche = a;
            vim.sucheRueck = true;
            findNext(true);
        });
        /** @binding Naechster Suchtreffer */
        reg("findNext", a -> findNext(true));
        /** @binding Voriger Suchtreffer */
        reg("findPrev", a -> findNext(false));
        /** @binding Hebt die Suchtreffer nicht mehr hervor */
        reg("clearSearch", a -> sucheZeigen = false);
        /** @binding Sucht das Wort unter dem Cursor vorwaerts */
        reg("findWord", a -> {
            String w = wortHier();
            if (w.isEmpty()) return;
            suche = w;
            vim.sucheRueck = false;
            findNext(true);
        });
        /** @binding Sucht das Wort unter dem Cursor rueckwaerts */
        reg("findWordBack", a -> {
            String w = wortHier();
            if (w.isEmpty()) return;
            suche = w;
            vim.sucheRueck = true;
            findNext(true);
        });
        // ------------------------------------------------ Dateien und Tabs
        /** @binding Oeffnet die angegebene Datei */
        reg("open", a -> {
            if (a.isEmpty()) popupOpen("Datei oeffnen:", "open", "");
            else oeffnen(aufloesen(a));
        });
        /** @binding Oeffnet die angegebene Datei (wie open) */
        reg("e", cmds.get("open"));
        /** @binding Speichert die Datei */
        reg("save", a -> save());
        /** @binding Speichert die Datei (mit Namen: unter diesem Namen) */
        reg("w", a -> {
            if (a.isEmpty()) save();
            else speichernUnter(aufloesen(a));
        });
        /** @binding Speichert die Datei unter einem neuen Namen */
        reg("saveAs", a -> {
            if (a.isEmpty()) popupOpen("Speichern unter:", "saveAs", d().pfad == null ? "" : relativ(d().pfad));
            else speichernUnter(aufloesen(a));
        });
        /** @binding Schliesst den Tab (fragt bei ungespeicherten Aenderungen) */
        reg("close", a -> close(false));
        /** @binding Schliesst den Tab */
        reg("q", a -> close(false));
        /** @binding Schliesst den Tab ohne zu speichern */
        reg("forceClose", a -> close(true));
        /** @binding Schliesst den Tab ohne zu speichern */
        reg("q!", a -> close(true));
        /** @binding Speichert und schliesst den Tab */
        reg("wq", a -> {
            save();
            if (!d().geaendert) close(false);
        });
        /** @binding Speichert und schliesst den Tab (wie wq) */
        reg("x", cmds.get("wq"));
        /** @binding Neue leere Datei im Tab */
        reg("newFile", a -> {
            tabs.add(new Doc());
            aktiv = tabs.size() - 1;
        });
        /** @binding Naechster Tab */
        reg("nextTab", a -> aktiv = (aktiv + 1) % tabs.size());
        /** @binding Voriger Tab */
        reg("prevTab", a -> aktiv = (aktiv + tabs.size() - 1) % tabs.size());
        /** @binding Wechselt zu Tab N */
        reg("tab", a -> aktiv = Math.max(0, Math.min(tabs.size() - 1, zahl(a, 1) - 1)));
        /** @binding Listet die offenen Tabs */
        reg("tabs", a -> {
            konsoleAuf();
            for (int i = 0; i < tabs.size(); i++) {
                Doc t = tabs.get(i);
                print((i == aktiv ? "> " : "  ") + (i + 1) + "  " + relativ(t.pfad) + (t.geaendert ? " [+]" : ""));
            }
        });
        /** @binding Beendet den Editor (fragt bei ungespeicherten Aenderungen) */
        reg("quit", a -> quit(false));
        /** @binding Beendet den Editor */
        reg("qa", a -> quit(false));
        /** @binding Beendet den Editor ohne zu speichern */
        reg("quit!", a -> quit(true));
        /** @binding Beendet den Editor ohne zu speichern */
        reg("qa!", a -> quit(true));
        // ------------------------------------------------ Terminal
        /** @binding Oeffnet die Befehlszeile (:) */
        reg("console", a -> konsoleAuf());
        /** @binding Oeffnet einen neuen Terminal-Tab */
        reg("terminal", a -> {
            Path p = d().pfad != null ? bereichVon(d().pfad) : d().term != null ? d().term.ordner() : null;
            if (p == null && d().pfad != null) p = d().pfad.getParent();
            if (p == null) p = arbeitsordner != null ? arbeitsordner : javaOrdner != null ? javaOrdner : Paths.get(System.getProperty("user.home"));
            terminalOeffnen(p, null);
            modus = "terminal";
        });
        /** @binding Terminal: tippt das Zeichen in die Eingabezeile */
        reg("terminalChar", a -> {
            if (d().term != null) d().term.zeichen(a);
        });
        /** @binding Terminal: loescht das Zeichen vor dem Cursor in der Eingabezeile */
        reg("terminalBackspace", a -> {
            if (d().term != null) d().term.zurueck();
        });
        /** @binding Terminal: fuehrt die Eingabezeile aus */
        reg("terminalRun", a -> {
            if (d().term != null) d().term.ausfuehren();
        });
        /** @binding Terminal: Cursor in der Eingabezeile nach links */
        reg("terminalLeft", a -> {
            if (d().term != null) d().term.links();
        });
        /** @binding Terminal: Cursor in der Eingabezeile nach rechts */
        reg("terminalRight", a -> {
            if (d().term != null) d().term.rechts();
        });
        /** @binding Terminal: voriger Befehl aus dem Verlauf */
        reg("terminalHistoryUp", a -> {
            if (d().term != null) d().term.verlauf(-1);
        });
        /** @binding Terminal: naechster Befehl aus dem Verlauf */
        reg("terminalHistoryDown", a -> {
            if (d().term != null) d().term.verlauf(1);
        });
        /** @binding Terminal: bricht den laufenden Befehl ab */
        reg("terminalInterrupt", a -> {
            if (d().term != null) d().term.abbrechen();
        });
        /** @binding Terminal: vervollstaendigt das Wort am Cursor (Pfade, Befehle, git, npm, Maven); mehrere Treffer: Liste */
        reg("terminalComplete", a -> {
            Terminal t = d().term;
            if (t == null) return;
            String m = t.vervollstaendigen();
            if (m != null) meldung = m;
            if (t.listeOffen) modus = "termcomplete";
        });
        /** @binding Terminal-Vervollstaendigung: naechster Vorschlag */
        reg("terminalCompleteNext", a -> {
            if (d().term != null) d().term.waehlen(1);
        });
        /** @binding Terminal-Vervollstaendigung: voriger Vorschlag */
        reg("terminalCompletePrev", a -> {
            if (d().term != null) d().term.waehlen(-1);
        });
        /** @binding Terminal-Vervollstaendigung: uebernimmt den Vorschlag */
        reg("terminalCompleteAccept", a -> {
            if (d().term != null) d().term.nehmen();
            termListeZu();
        });
        /** @binding Terminal-Vervollstaendigung: schliesst die Liste */
        reg("terminalCompleteClose", a -> {
            if (d().term != null) d().term.listeOffen = false;
            termListeZu();
        });
        /** @binding Terminal-Vervollstaendigung: tippt das Zeichen und sucht neu */
        reg("terminalCompleteChar", a -> {
            Terminal t = d().term;
            if (t == null) return;
            t.zeichen(a);
            t.listeNeu();
            termListeZu();
        });
        /** @binding Terminal-Vervollstaendigung: loescht das Zeichen vor dem Cursor und sucht neu */
        reg("terminalCompleteBackspace", a -> {
            Terminal t = d().term;
            if (t == null) return;
            t.zurueck();
            t.listeNeu();
            termListeZu();
        });
        /** @binding Terminal: Ausgabe nach oben rollen */
        reg("terminalScrollUp", a -> d().oben = Math.max(0, d().oben - 3));
        /** @binding Terminal: Ausgabe nach unten rollen */
        reg("terminalScrollDown", a -> d().oben = Math.min(d().zeilen() - 1, d().oben + 3));
        /** @binding Terminal: fuegt die Systemzwischenablage in die Eingabezeile ein */
        reg("terminalPaste", a -> {
            String z = ausZwischenablage();
            if (z != null && d().term != null) d().term.zeichen(z.replaceAll("[\\r\\n]+", " ").strip());
        });
        /** @binding Schliesst die Befehlszeile */
        reg("consoleClose", a -> {
            konsoleOffen = false;
            if (modus.equals("console")) modus = konsoleVorModus.equals("console") ? km.start : konsoleVorModus;
        });
        /** @binding Befehlszeile: tippt das Zeichen */
        reg("consoleChar", a -> eingabe.append(a));
        /** @binding Befehlszeile: loescht das letzte Zeichen */
        reg("consoleBackspace", a -> zurueck(eingabe));
        /** @binding Befehlszeile: fuehrt den Befehl aus */
        reg("consoleRun", a -> {
            String z = eingabe.toString();
            eingabe.setLength(0);
            farbig("runen> " + z, E_HELL);
            if (!z.isBlank() && (verlauf.isEmpty() || !verlauf.get(verlauf.size() - 1).equals(z))) verlauf.add(z);
            verlaufPos = verlauf.size();
            ausfuehren(z, 0);
        });
        /** @binding Befehlszeile: voriger Befehl aus dem Verlauf */
        reg("consoleUp", a -> {
            if (verlaufPos > 0) {
                verlaufPos--;
                eingabe.setLength(0);
                eingabe.append(verlauf.get(verlaufPos));
            }
        });
        /** @binding Befehlszeile: naechster Befehl aus dem Verlauf */
        reg("consoleDown", a -> {
            eingabe.setLength(0);
            if (verlaufPos < verlauf.size() - 1) eingabe.append(verlauf.get(++verlaufPos));
            else verlaufPos = verlauf.size();
        });
        /** @binding Leert die Ausgabe der Befehlszeile */
        reg("consoleClear", a -> {
            konsole.clear();
            konsoleFarbe.clear();
        });
        /** @binding Schreibt den Text in die Ausgabe der Befehlszeile */
        reg("consolePrint", this::print);
        /** @binding Schreibt den Text als Fehler in die Ausgabe der Befehlszeile */
        reg("consoleError", this::fehler);
        /** @binding Schreibt den Text in die Ausgabe der Befehlszeile */
        reg("echo", this::print);
        /** @binding Zeigt den Text in der Statuszeile */
        reg("message", a -> meldung = a);
        /** @binding Listet Dateien im Arbeitsordner */
        reg("ls", a -> {
            konsoleAuf();
            Path p = a.isEmpty() ? arbeitsordner : aufloesen(a);
            try (var s = Files.list(p)) {
                s.sorted().forEach(x -> print((Files.isDirectory(x) ? "  /" : "   ") + x.getFileName()));
            } catch (IOException | RuntimeException e) {
                fehler("ls: " + e.getMessage());
            }
        });
        /** @binding Listet alle Befehle */
        reg("help", a -> hilfe());
        /** @binding Listet alle Befehle */
        reg("hilfe", a -> hilfe());
        /** @binding Setzt eine Einstellung aus config.txt fuer diese Sitzung */
        reg("set", this::einstellung);
        /** @binding Oeffnet die Uebersicht aller Tastenbelegungen (Filter: Mode oder Text) */
        reg("bindings", this::bindingsZeigen);
        /** @binding Laedt keymap.config, sondertasten.config und die Mapping-Funktionen neu */
        reg("keymap", a -> keymapLaden());
        /** @binding Liest config.txt, Schrift, keymap.config und sondertasten.config neu */
        reg("reload", a -> {
            Path altTs = arbeitsordner, altJava = javaOrdner;
            konfigLesen();
            schriftAn();
            keymapLaden();
            String ts = kf.get("ts.workspace", null), java = kf.get("java.workspace", null);
            Path neuTs = ts == null ? altTs : aufloesenVon(konfig, ts);
            Path neuJava = java == null ? null : aufloesenVon(konfig, java);
            if (neuJava != null && !neuJava.equals(altJava)) javaOrdner = Files.isDirectory(neuJava) ? neuJava : altJava;
            if (neuTs != null && !neuTs.equals(altTs)) arbeitsordnerSetzen(neuTs);
            else arbeitsbereicheAn();
            meldung = "config.txt neu gelesen";
        });
        /** @binding Setzt den TypeScript-Arbeitsbereich */
        reg("workdir", a -> {
            if (a.isEmpty()) {
                popupOpen("TypeScript-Arbeitsbereich (wird in config.txt gespeichert):", "workdir", arbeitsordner == null ? "" : arbeitsordner.toString());
                return;
            }
            Path p = aufloesen(a);
            if (!Files.isDirectory(p)) {
                fehler("kein Ordner: " + p);
                if (arbeitsordner == null) popupOpen("TypeScript-Arbeitsbereich waehlen (den gibt es nicht):", "workdir", a);
                return;
            }
            kf.setzen("ts.workspace", p.toString());
            arbeitsordnerSetzen(p);
        });
        /** @binding Setzt den TypeScript-Arbeitsbereich (wie workdir) */
        reg("cd", cmds.get("workdir"));
        /** @binding Indiziert den Arbeitsbereich neu */
        reg("reindex", a -> {
            index.neuEinlesen();
            meldung = "Index wird neu eingelesen";
        });
        /** @binding Schaltet das Tastaturlayout weiter (set layouts in keymap.config) oder auf das genannte */
        reg("layout", a -> {
            if (a.isBlank()) tb.weiter();
            else if (!tb.setzen(a.trim())) {
                fehler("Layout " + a.trim() + " gibt es nicht (" + String.join(", ", tb.liste) + ")");
                return;
            }
            meldung = "Tastaturlayout " + tb.aktiv + (tb.system == null ? " (Systemlayout unbekannt: es gilt das des Systems)" : "");
            meldungFarbe = layoutFarbe();
        });
        /** @binding Schrift groesser */
        reg("fontBigger", a -> {
            schriftGroesse = Math.min(72, schriftGroesse + 1);
            schriftAn();
        });
        /** @binding Schrift kleiner */
        reg("fontSmaller", a -> {
            schriftGroesse = Math.max(6, schriftGroesse - 1);
            schriftAn();
        });
        /** @binding Vollbild an/aus */
        reg("fullscreen", a -> vollbild.run());
        // ------------------------------------------------ Ausfuehren (F9, F10)
        /** @binding Speichert alles und startet den Pruefbefehl aus config.txt (TypeScript bzw. Java) */
        reg("compile", a -> {
            alleSpeichern();
            if ("java".equals(d().lspArt()) && !javaCompileBefehl.isBlank()) starten(javaCompileBefehl, javaOrdner);
            else starten(compileBefehl);
        });
        /** @binding Speichert alles und startet den schnellen Pruefbefehl aus config.txt */
        reg("compileFast", a -> {
            alleSpeichern();
            starten(compileFastBefehl);
        });
        /** @binding Wirkt wie die angegebene Taste (z. B. key ESC) */
        reg("key", a -> {
            if (a.isBlank()) return;
            if (keyTiefe > 8) {
                fehler("key: Tasten verweisen im Kreis aufeinander (" + a.strip() + ")");
                return;
            }
            keyTiefe++;
            try {
                taste(a.strip(), a.strip().length() == 1 ? a.strip().charAt(0) : 0);
            } finally {
                keyTiefe--;
            }
        });
        /** @binding Schliesst das Hover-Fenster */
        reg("infoClose", a -> info = null);
        /** @binding Maus: setzt den Cursor bzw. waehlt im Dateimanager */
        reg("mouseClick", a -> maus(mausX, mausY, true, 0));
        /** @binding Maus: rollt um N Rasten (negativ nach oben) */
        reg("mouseWheel", a -> {
            try {
                maus(mausX, mausY, false, Integer.parseInt(a.strip()));
            } catch (NumberFormatException e) {
                fehler("mouseWheel: Zahl erwartet, nicht " + a);
            }
        });
        /** @binding Startet einen Befehl im Arbeitsordner, Ausgabe in der Befehlszeile */
        reg("run", this::starten);
        /** @binding Stoppt den mit run gestarteten Befehl */
        reg("stop", a -> {
            if (laufend != null) {
                laufend.descendants().forEach(ProcessHandle::destroy);
                laufend.destroy();
                fehler("abgebrochen");
            }
        });
        // ------------------------------------------------ Fenster mit Eingabe
        /** @binding Oeffnet ein Eingabefenster fuer einen Befehl */
        reg("popupOpen", a -> {
            String[] t = (a + "||").split("\\|", -1);
            popupOpen(t[0], t[1], t[2]);
        });
        /** @binding Schliesst das Eingabefenster */
        reg("popupClose", a -> {
            if (arbeitsordner == null && popupBefehl.equals("workdir")) {
                meldung = "erst einen Arbeitsordner waehlen (ENTER), quit! beendet";
                return;
            }
            popupClose();
        });
        /** @binding Eingabefenster: tippt das Zeichen */
        reg("popupChar", a -> popupEingabe.append(a));
        /** @binding Eingabefenster: leert die Eingabe */
        reg("popupClear", a -> popupEingabe.setLength(0));
        /** @binding Eingabefenster: loescht das letzte Zeichen */
        reg("popupBackspace", a -> zurueck(popupEingabe));
        /** @binding Eingabefenster: bestaetigt die Eingabe */
        reg("popupRun", a -> {
            String b = popupBefehl, e = popupEingabe.toString();
            java.util.function.Consumer<String> ak = popupAktion;
            popupClose();
            if (ak != null) {
                ak.accept(e);
                return;
            }
            farbig("runen> " + b + " " + e, E_HELL);
            befehl(b, e);
        });
        /** @binding Eingabefenster: ergaenzt den Pfad */
        reg("popupComplete", a -> pfadErgaenzen(popupEingabe));
        /** @binding Eingabefenster: fuegt die Systemzwischenablage ein */
        reg("popupPaste", a -> {
            String z = ausZwischenablage();
            if (z != null) popupEingabe.append(z.replaceAll("[\\r\\n]+", " ").strip());
        });
        // ------------------------------------------------ Language Server
        /** @binding Springt zur Definition (Language Server) */
        reg("gotoDefinition", a -> gotoDefinition());
        /** @binding Springt zur Implementierung (Interface, abstrakte Methode); bei mehreren aus einer Liste waehlen */
        reg("gotoImplementation", a -> gotoImplementation());
        /** @binding Springt zurueck zur letzten Sprungmarke */
        reg("goBack", a -> {
            if (spruenge.isEmpty()) {
                meldung = "keine Sprungmarke";
                return;
            }
            Sprung s = spruenge.pop();
            if (s.pfad() != null) oeffnen(s.pfad());
            d().cursor = Math.min(s.pos(), d().t.length());
        });
        /** @binding Springt zum naechsten Fehler oder zur naechsten Warnung */
        reg("gotoError", a -> gotoError(true));
        /** @binding Springt zum vorigen Fehler oder zur vorigen Warnung */
        reg("gotoErrorPrev", a -> gotoError(false));
        /** @binding Zeigt Typ und Doku unter dem Cursor */
        reg("hover", a -> hover());
        /** @binding Zeigt Typ und Doku unter dem Cursor (wie hover) */
        reg("callUnderCursor", a -> hover());
        /** @binding Formatiert die Datei (prettier bzw. Eclipse-/IntelliJ-Formatierung) */
        reg("format", a -> wz.formatieren());
        /** @binding Listet alle Verwendungen des Symbols unter dem Cursor */
        reg("references", a -> references());
        /** @binding Benennt das Symbol unter dem Cursor um (fragt nach dem Namen) */
        reg("rename", a -> {
            String w = wortHier();
            if (w.isEmpty()) meldung = "kein Name unter dem Cursor";
            else popupOpen("Umbenennen: " + w + " in", "renameTo", w);
        });
        /** @binding Benennt das Symbol unter dem Cursor in den angegebenen Namen um */
        reg("renameTo", this::renameTo);
        /** @binding Startet die Language Server neu */
        reg("lspRestart", a -> {
            for (Doc t : tabs) t.lspOffen = false;
            if (arbeitsordner != null && !lspBefehl.isEmpty()) tsLsp.start(arbeitsordner, lspBefehl);
            javaLspOrdner = null;
            javaLspStarten();
        });
        /** @binding Vervollstaendigung (Language Server bzw. SQL-Metadaten) */
        reg("complete", a -> vervollstaendigen());
        /** @binding Vervollstaendigung: voriger Vorschlag */
        reg("completeUp", a -> vorschlagWahl = Math.max(0, vorschlagWahl - 1));
        /** @binding Vervollstaendigung: naechster Vorschlag */
        reg("completeDown", a -> vorschlagWahl = Math.min(gefiltert.size() - 1, vorschlagWahl + 1));
        /** @binding Vervollstaendigung: zehn Vorschlaege hoch */
        reg("completePageUp", a -> vorschlagWahl = Math.max(0, vorschlagWahl - 10));
        /** @binding Vervollstaendigung: zehn Vorschlaege runter */
        reg("completePageDown", a -> vorschlagWahl = Math.min(gefiltert.size() - 1, vorschlagWahl + 10));
        /** @binding Vervollstaendigung: uebernimmt den Vorschlag */
        reg("completeAccept", a -> vorschlagNehmen());
        /** @binding Vervollstaendigung: schliesst die Liste */
        reg("completeClose", a -> vorschlagZu());
        /** @binding Vervollstaendigung: tippt das Zeichen und filtert */
        reg("completeChar", a -> {
            if (!a.isEmpty() && (Highlight.ident(a.charAt(0)) || d().chat != null && Mattermost.nameZeichen(a.charAt(0)))) {
                merken("tippen");
                d().einfuegen(d().cursor, a);
                filtern();
            } else {
                vorschlagZu();
                insertChar(a);
            }
        });
        /** @binding Vervollstaendigung: loescht das letzte Zeichen */
        reg("completeBackspace", a -> {
            backspace();
            if (d().cursor < vorschlagAnf) vorschlagZu();
            else filtern();
        });
    }

    void switchState(String m) {
        m = m.trim();
        if (m.isEmpty()) return;
        // im Terminal-Tab fuehrt Insert in die Eingabezeile
        if (d().term != null && m.equals("insert")) m = "terminal";
        if ((modus.equals("insert") || modus.equals("replace")) && !m.equals("insert") && !m.equals("complete")) vim.insertEnde();
        if (vim.visArt != 0 && !m.equals("visual")) vim.visualEnde();
        if ((modus.equals("insert") || modus.equals("replace")) && !m.equals("insert")) {
            Doc d = d();
            if (d.cursor > d.anf(d.zeileVon(d.cursor))) d.cursor--;
        }
        if (vorschlagOffen && !m.equals("complete")) vorschlagOffen = false;
        modus = m;
    }

    private void state(String m) {
        switchState(m);
    }

    // ================================================================ Bewegen und Aendern
    int vspalte(Doc d, int pos) {
        // alte Positionen (Anker, Marken) koennen hinter dem Textende liegen
        pos = Math.max(0, Math.min(pos, d.t.length()));
        int v = 0;
        for (int k = d.anf(d.zeileVon(pos)); k < pos; k++) v = d.t.charAt(k) == '\t' ? (v / tabBreite + 1) * tabBreite : v + 1;
        return v;
    }

    int posBeiVspalte(Doc d, int z, int vs) {
        int a = d.anf(z), e = d.ende(z), v = 0;
        for (int k = a; k < e; k++) {
            int nv = d.t.charAt(k) == '\t' ? (v / tabBreite + 1) * tabBreite : v + 1;
            if (nv > vs) return k;
            v = nv;
        }
        return e;
    }

    private void zeileWechseln(int dz) {
        Doc d = d();
        int z = d.zeileVon(d.cursor);
        if (d.spalteMerk < 0) d.spalteMerk = vspalte(d, d.cursor);
        int nz = Math.max(0, Math.min(d.zeilen() - 1, z + dz));
        d.cursor = posBeiVspalte(d, nz, d.spalteMerk);
    }

    private void firstNonBlank() {
        Doc d = d();
        int p = d.anf(d.zeileVon(d.cursor));
        while (d.at(p) == ' ' || d.at(p) == '\t') p++;
        d.cursor = p;
        d.spalteMerk = -1;
    }

    void gotoLine(int n) {
        springMerken();
        Doc d = d();
        d.cursor = d.anf(Math.max(0, Math.min(d.zeilen() - 1, n - 1)));
        firstNonBlank();
    }

    private static int art(char c) {
        if (c <= ' ') return 0;
        return Highlight.ident(c) ? 1 : 2;
    }

    private static int wortVor(Doc d, int p) {
        int n = d.t.length();
        if (p >= n) return n;
        int k = art(d.at(p));
        while (p < n && k != 0 && art(d.at(p)) == k) p++;
        while (p < n && art(d.at(p)) == 0) p++;
        return p;
    }

    private static int wortZurueck(Doc d, int p) {
        if (p <= 0) return 0;
        p--;
        while (p > 0 && art(d.at(p)) == 0) p--;
        int k = art(d.at(p));
        while (p > 0 && art(d.at(p - 1)) == k) p--;
        return p;
    }

    String wortHier() {
        Doc d = d();
        int a = d.cursor, e = d.cursor;
        while (a > 0 && Highlight.ident(d.at(a - 1))) a--;
        while (e < d.t.length() && Highlight.ident(d.at(e))) e++;
        return d.t.substring(a, e);
    }

    static String einrueckung(String zeile) {
        int k = 0;
        while (k < zeile.length() && (zeile.charAt(k) == ' ' || zeile.charAt(k) == '\t')) k++;
        return zeile.substring(0, k);
    }

    private void insertChar(String a) {
        if (a.isEmpty()) return;
        Doc d = d();
        merken("tippen");
        char c = a.charAt(0);
        int z = d.zeileVon(d.cursor);
        String vor = d.t.substring(d.anf(z), d.cursor);
        if ((c == '}' || c == ')' || c == ']') && !vor.isEmpty() && vor.isBlank() && vor.length() >= einzug) {
            // schliessende Klammer am Zeilenanfang: eine Stufe zurueck
            d.loeschen(d.cursor - einzug, einzug);
        }
        d.einfuegen(d.cursor, a);
        d.spalteMerk = -1;
        // Mattermost-Chat: @ schlaegt die Mitglieder des Kanals vor
        if (c == '@' && d.chat != null && autoVervollst) {
            mm.erwaehnen(d);
            return;
        }
        if (c == '.' && autoVervollst && ((lspFuer(d) != null && lspFuer(d).an()) || ("sql".equals(d.sprache()) && !wz.db.konten.isEmpty()))) {
            vervollstaendigen();
        }
    }

    private void newline() {
        Doc d = d();
        merken("tippen");
        int z = d.zeileVon(d.cursor);
        String e = einrueckung(d.zeile(z));
        if (d.cursor - d.anf(z) < e.length()) e = e.substring(0, d.cursor - d.anf(z));
        int p = d.cursor - 1;
        while (p >= d.anf(z) && d.at(p) == ' ') p--;
        char vor = p >= d.anf(z) ? d.at(p) : 0;
        int q = d.cursor;
        while (d.at(q) == ' ') q++;
        char nach = d.at(q);
        // Leerzeichen hinter dem Cursor fallen weg
        if (q > d.cursor) d.loeschen(d.cursor, q - d.cursor);
        if (vor == '{' || vor == '(' || vor == '[' || (vor == '>' && nach == '<' && d.at(q + 1) == '/')) {
            String innen = e + " ".repeat(einzug);
            boolean zu = (vor == '{' && nach == '}') || (vor == '(' && nach == ')') || (vor == '[' && nach == ']') || vor == '>';
            if (zu) {
                int c = d.cursor;
                d.einfuegen(c, "\n" + innen + "\n" + e);
                d.cursor = c + 1 + innen.length();
            } else {
                d.einfuegen(d.cursor, "\n" + innen);
            }
        } else {
            d.einfuegen(d.cursor, "\n" + e);
        }
        d.spalteMerk = -1;
    }

    private void backspace() {
        Doc d = d();
        if (d.cursor == 0) return;
        merken("tippen");
        int z = d.zeileVon(d.cursor);
        String vor = d.t.substring(d.anf(z), d.cursor);
        if (!vor.isEmpty() && vor.chars().allMatch(c -> c == ' ')) {
            int n = vor.length() % einzug == 0 ? einzug : vor.length() % einzug;
            d.loeschen(d.cursor - n, n);
        } else {
            int n = d.cursor >= 2 && Character.isLowSurrogate(d.at(d.cursor - 1)) ? 2 : 1;
            d.loeschen(d.cursor - n, n);
        }
        d.spalteMerk = -1;
    }

    private void findNext(boolean vor) {
        Doc d = d();
        int p = vim.suchen(d.cursor, vor != vim.sucheRueck);
        if (p < 0) return;
        springMerken();
        sucheZeigen = true;
        d.cursor = p;
        d.spalteMerk = -1;
    }

    private static void zurueck(StringBuilder b) {
        if (b.length() == 0) return;
        int n = b.length() >= 2 && Character.isLowSurrogate(b.charAt(b.length() - 1)) ? 2 : 1;
        b.setLength(b.length() - n);
    }

    private static int zahl(String s, int vorgabe) {
        try {
            return Integer.parseInt(s.trim());
        } catch (NumberFormatException e) {
            return vorgabe;
        }
    }

    private int bankNr(String a) {
        String t = a.strip();
        if (t.length() == 1 && Character.isDigit(t.charAt(0))) return t.charAt(0) - '0';
        fehler("Speicherbank 0-9 erwartet: " + a);
        return -1;
    }

    private static String bankName(int n) {
        return n == Vim.BANK_SYSTEM ? "Zwischenablage (Bank 1)" : n == Vim.BANK_REGISTER ? "Register (Bank 0)" : "Ablage " + n;
    }

    /** Strg+C Ziffer: je nach Mode die Auswahl, die Zeile, das Eingabefeld, die Zelle ... */
    private void bankKopieren(int n) {
        if (n < 0) return;
        Doc d = d();
        String t = null;
        switch (modus) {
            case "visual" -> {
                vim.bankZiel = n;
                ausfuehren("visualOp y", 0);
                boolean ok = vim.bankZiel < 0;
                vim.bankZiel = -1;
                if (ok) meldung = "Auswahl -> " + bankName(n);
                return;
            }
            case "normal", "insert", "replace" -> {
                vim.bankSetzen(n, new Vim.Reg(d.zeile(d.zeileVon(d.cursor)) + "\n", Vim.ZEILEN));
                meldung = "Zeile -> " + bankName(n);
                return;
            }
            case "terminal" -> t = d.term == null ? null : d.term.eingabe.toString();
            case "console" -> t = eingabe.toString();
            case "popup" -> t = popupEingabe.toString();
            case "picker" -> t = wz.auswahlText();
            case "fmsearch", "commander" -> {
                // gewaehlte Datei: Name in die Bank, der volle Pfad in Bank 0
                Path p = fm.gewaehlterPfad();
                if (p == null) {
                    t = fm.kopierText();
                    break;
                }
                String voll = p.toAbsolutePath().normalize().toString(), name = p.getFileName() == null ? voll : p.getFileName().toString();
                if (n != Vim.BANK_REGISTER) vim.bankSetzen(n, new Vim.Reg(name, Vim.ZEICHEN));
                vim.bankSetzen(Vim.BANK_REGISTER, new Vim.Reg(voll, Vim.ZEICHEN));
                meldung = n == Vim.BANK_REGISTER ? "Pfad -> " + bankName(n) : name + " -> " + bankName(n) + ", Pfad -> " + bankName(Vim.BANK_REGISTER);
                return;
            }
            case "result" -> t = wz.tabellenText();
            case "debug" -> t = wz.dbg.kopierText();
            case "openapi" -> t = oa.kopierText();
            case "prdiff" -> t = prAnsicht.kopierText();
            default -> {
            }
        }
        if (t == null || t.isEmpty()) {
            meldung = "nichts zu kopieren";
            return;
        }
        vim.bankSetzen(n, new Vim.Reg(t, t.endsWith("\n") ? Vim.ZEILEN : Vim.ZEICHEN));
        meldung = (modus.equals("result") && t.endsWith("\n") ? "Spalte" : "Text") + " -> " + bankName(n);
    }

    /** Strg+C b Ziffer Ziffer: Bank "von nach" umkopieren */
    private void bankUmkopieren(String a) {
        String[] t = a.strip().split("\\s+");
        if (t.length != 2) {
            fehler("bankTransfer VON NACH erwartet (Ziffern 0-9): " + a);
            return;
        }
        int von = bankNr(t[0]), nach = bankNr(t[1]);
        if (von < 0 || nach < 0) return;
        Vim.Reg r = vim.bank(von);
        if (r == null || r.text().isEmpty()) {
            meldung = bankName(von) + " ist leer";
            return;
        }
        if (von != nach) vim.bankSetzen(nach, r);
        meldung = bankName(von) + " -> " + bankName(nach);
    }

    /** Strg+V Ziffer: einfuegen, in einzeiligen Feldern ohne Zeilenumbrueche */
    private void bankEinfuegen(int n) {
        if (n < 0) return;
        Vim.Reg r = vim.bank(n);
        if (r == null || r.text().isEmpty()) {
            meldung = bankName(n) + " ist leer";
            return;
        }
        String t = r.text(), zeile = t.replaceAll("[\\r\\n]+", " ").strip();
        switch (modus) {
            case "normal" -> {
                vim.bankQuelle = n;
                vim.paste(false);
            }
            case "visual" -> {
                vim.bankQuelle = n;
                ausfuehren("visualOp p", 0);
            }
            case "insert", "replace" -> {
                merken(null);
                d().einfuegen(d().cursor, t);
            }
            case "terminal" -> {
                if (d().term != null) d().term.zeichen(zeile);
            }
            case "console" -> eingabe.append(zeile);
            case "popup" -> popupEingabe.append(zeile);
            case "picker" -> wz.auswahlEinfuegen(zeile);
            case "fmsearch", "commander" -> fm.einfuegen(zeile);
            default -> meldung = "hier kann nichts eingefuegt werden";
        }
        vim.bankQuelle = -1;
    }

    static void zwischenablage(String s) {
        try {
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(s), null);
        } catch (RuntimeException e) {
            // ohne Zwischenablage (headless)
        }
    }

    static String ausZwischenablage() {
        try {
            return (String) Toolkit.getDefaultToolkit().getSystemClipboard().getData(DataFlavor.stringFlavor);
        } catch (Exception e) {
            return null;
        }
    }

    // ================================================================ Dateien und Tabs
    void springMerken() {
        Doc d = d();
        spruenge.push(new Sprung(d.pfad, d.cursor));
        while (spruenge.size() > 100) spruenge.removeLast();
    }

    Doc oeffnen(Path p) {
        p = p.toAbsolutePath().normalize();
        for (int i = 0; i < tabs.size(); i++) {
            if (p.equals(tabs.get(i).pfad)) {
                aktiv = i;
                return tabs.get(i);
            }
        }
        if (Files.isDirectory(p)) {
            fehler("ist ein Ordner: " + p);
            return null;
        }
        Doc d;
        try {
            d = Doc.laden(p);
        } catch (IOException | RuntimeException e) {
            fehler("nicht geoeffnet: " + p + ": " + e.getMessage());
            return null;
        }
        d.diags = diagnosen.getOrDefault(schluessel(p), new ArrayList<>());
        Doc alt = d();
        if (tabs.size() == 1 && alt.pfad == null && !alt.geaendert && alt.t.length() == 0) tabs.set(0, d);
        else tabs.add(d);
        aktiv = tabs.indexOf(d);
        lspSync();
        // OpenAPI-YAML: gleich in der OpenAPI-Ansicht (openapi.view = off: normaler Puffer)
        if (OpenApi.istYaml(d) && !kf.get("openapi.view", "on").equals("off") && OpenApi.istOpenApi(d.t)) oa.starten(d);
        return d;
    }

    private void save() {
        Doc d = d();
        if (d.nurLesen) {
            meldung = d.name() + " ist schreibgeschuetzt";
            return;
        }
        if (d.pfad == null) {
            popupOpen("Speichern unter:", "saveAs", "");
            return;
        }
        try {
            boolean neu = !Files.exists(d.pfad);
            d.speichern();
            meldung = "gespeichert: " + relativ(d.pfad) + " (" + d.zeilen() + " Zeilen)";
            lspSync();
            if (d.lspOffen) lspFuer(d).meldung("textDocument/didSave", Json.obj("textDocument", Json.obj("uri", Lsp.uri(d.pfad))));
            if (neu) index.neuEinlesen();
            wz.generatorGespeichert(d.pfad);
        } catch (IOException e) {
            fehler("nicht gespeichert: " + e.getMessage());
        }
    }

    private void alleSpeichern() {
        int a = aktiv;
        for (int i = 0; i < tabs.size(); i++) {
            if (tabs.get(i).geaendert && tabs.get(i).pfad != null) {
                aktiv = i;
                save();
            }
        }
        aktiv = a;
    }

    private void speichernUnter(Path p) {
        Doc d = d();
        lspSchliessen(d);
        d.pfad = p;
        d.diags = new ArrayList<>();
        save();
    }

    private void close(boolean trotzdem) {
        Doc d = d();
        if (d.geaendert && d.chat == null && !trotzdem) {
            meldung = "ungespeichert - forceClose (q!) schliesst trotzdem";
            return;
        }
        lspSchliessen(d);
        if (d.term != null) d.term.beenden();
        // Chat-Tab zu: kein Mattermost-Kanal mehr gewaehlt, keine Nachrichten mehr
        if (d.chat != null) mm.geschlossen(d);
        tabs.remove(aktiv);
        if (tabs.isEmpty()) tabs.add(new Doc());
        aktiv = Math.min(aktiv, tabs.size() - 1);
    }

    void quit(boolean trotzdem) {
        if (!trotzdem) {
            for (int i = 0; i < tabs.size(); i++) {
                if (tabs.get(i).geaendert && tabs.get(i).chat == null) {
                    aktiv = i;
                    meldung = "ungespeicherte Aenderungen in " + tabs.get(i).name() + " - quit! beendet trotzdem";
                    return;
                }
            }
        }
        tsLsp.stop();
        javaLsp.stop();
        wz.db.trennen();
        beenden.run();
    }

    // ================================================================ Terminal
    void konsoleAuf() {
        if (!konsoleOffen || !modus.equals("console")) {
            if (!modus.equals("console")) konsoleVorModus = modus;
            konsoleOffen = true;
            modus = "console";
        }
    }

    void print(String s) {
        farbig(s, E_TEXT);
    }

    void fehler(String s) {
        farbig(s, E_FEHLER);
        meldung = s;
        meldungFarbe = E_FEHLER;
    }

    void farbig(String s, int farbe) {
        for (String z : s.split("\n", -1)) {
            konsole.add(z);
            konsoleFarbe.add(farbe);
        }
        while (konsole.size() > 2000) {
            konsole.remove(0);
            konsoleFarbe.remove(0);
        }
    }

    /** bindings [MODE|TEXT]: Tabelle aller Tasten in einem schreibgeschuetzten Tab (gibt es ihn, wird er neu gefuellt) */
    private void bindingsZeigen(String filter) {
        Doc d = null;
        for (Doc x : tabs) if (x.nurLesen && "bindings".equals(x.titel)) d = x;
        if (d == null) {
            d = new Doc();
            d.titel = "bindings";
            tabs.add(d);
        }
        d.nurLesen = false;
        d.setText(Uebersicht.text(km, mp, cmds.keySet(), filter));
        d.nurLesen = true;
        d.geaendert = false;
        d.cursor = 0;
        d.oben = 0;
        aktiv = tabs.indexOf(d);
        konsoleOffen = false;
        modus = km.modeDa("nurlesen") ? "nurlesen" : "normal";
        meldung = "bindings: /suchen, q schliesst, bindings MODE oder bindings TEXT filtert";
    }

    private void hilfe() {
        konsoleAuf();
        print("Befehle (in keymap.config belegbar, im Terminal mit Argumenten ohne Anfuehrungszeichen):");
        TreeSet<String> n = new TreeSet<>(cmds.keySet());
        n.addAll(mp.funs.keySet());
        StringBuilder b = new StringBuilder("  ");
        for (String s : n) {
            if (b.length() + s.length() > 140) {
                print(b.toString());
                b = new StringBuilder("  ");
            }
            b.append(s).append("  ");
        }
        print(b.toString());
        print("Alle Tasten mit Beschreibung: bindings (bindings MODE oder bindings TEXT filtert); belegt in " + keymapPfad + " und sondertasten.config");
    }

    /** Befehl im Arbeitsordner starten, Ausgabe ins Terminal */
    private void starten(String befehl) {
        starten(befehl, arbeitsordner != null ? arbeitsordner : javaOrdner);
    }

    private void starten(String befehl, Path ordner) {
        if (befehl == null || befehl.isBlank() || ordner == null) return;
        if (laufend != null && laufend.isAlive()) {
            fehler("laeuft noch (stop bricht ab)");
            return;
        }
        konsoleAuf();
        farbig("$ " + befehl, E_HELL);
        List<String> b = Lsp.WINDOWS ? List.of("cmd.exe", "/c", befehl) : List.of("/bin/sh", "-c", befehl);
        ProcessBuilder pb = new ProcessBuilder(b).directory(ordner.toFile()).redirectErrorStream(true);
        Lsp.umgebung(pb);
        pb.environment().put("FORCE_COLOR", "0");
        pb.environment().put("NO_COLOR", "1");
        try {
            Process p = pb.start();
            laufend = p;
            p.getOutputStream().close();
            Thread t = new Thread(() -> {
                try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
                    String z;
                    while ((z = r.readLine()) != null) {
                        String s = z.replaceAll("\u001B\\[[0-9;?]*[A-Za-z]", "");
                        SwingUtilities.invokeLater(() -> {
                            farbig(s, s.contains("error") || s.contains("Error") ? E_FEHLER : E_TEXT);
                            neuMalen.run();
                        });
                    }
                    int rc = p.waitFor();
                    SwingUtilities.invokeLater(() -> {
                        farbig("[Ende " + rc + "]", rc == 0 ? E_HELL : E_FEHLER);
                        neuMalen.run();
                    });
                } catch (IOException | InterruptedException e) {
                    // abgebrochen
                }
            }, "lauf");
            t.setDaemon(true);
            t.start();
        } catch (IOException e) {
            fehler("nicht gestartet: " + e.getMessage());
        }
    }

    // ================================================================ Fenster mit Eingabe
    /** Eingabefenster, dessen Eingabe (nach ENTER) an aktion geht statt an einen Befehl */
    java.util.function.Consumer<String> popupAktion;

    void popupFrage(String titel, String vorgabe, java.util.function.Consumer<String> aktion) {
        popupOpen(titel, "", vorgabe);
        popupAktion = aktion;
    }

    void popupOpen(String titel, String befehl, String vorgabe) {
        popupAktion = null;
        if (!popupOffen) popupVorModus = modus;
        popupOffen = true;
        popupTitel = titel;
        popupBefehl = befehl;
        popupEingabe.setLength(0);
        popupEingabe.append(vorgabe);
        modus = "popup";
    }

    void popupClose() {
        popupAktion = null;
        popupOffen = false;
        if (modus.equals("popup")) modus = popupVorModus;
    }

    /** letzten Pfad in der Eingabe mit TAB ergaenzen */
    private void pfadErgaenzen(StringBuilder b) {
        String s = b.toString();
        String basis = s.startsWith("~") ? System.getProperty("user.home") + s.substring(1) : s;
        Path p;
        try {
            p = Paths.get(basis.isEmpty() ? "." : basis);
        } catch (InvalidPathException e) {
            return;
        }
        if (!p.isAbsolute() && arbeitsordner != null) p = arbeitsordner.resolve(p);
        boolean endetMitTrenner = s.endsWith("/") || s.endsWith("\\");
        Path ordner = endetMitTrenner ? p : p.getParent();
        String anfang = endetMitTrenner || p.getFileName() == null ? "" : p.getFileName().toString();
        if (ordner == null || !Files.isDirectory(ordner)) return;
        List<String> passend = new ArrayList<>();
        try (var st = Files.list(ordner)) {
            st.forEach(x -> {
                String n = x.getFileName().toString();
                if (n.toLowerCase().startsWith(anfang.toLowerCase())) passend.add(n + (Files.isDirectory(x) ? "/" : ""));
            });
        } catch (IOException e) {
            return;
        }
        if (passend.isEmpty()) return;
        passend.sort(String.CASE_INSENSITIVE_ORDER);
        String gemeinsam = passend.get(0);
        for (String n : passend) {
            int k = 0;
            while (k < gemeinsam.length() && k < n.length() && Character.toLowerCase(gemeinsam.charAt(k)) == Character.toLowerCase(n.charAt(k))) k++;
            gemeinsam = gemeinsam.substring(0, k);
        }
        if (passend.size() > 1 && gemeinsam.length() <= anfang.length()) {
            meldung = String.join("  ", passend.subList(0, Math.min(12, passend.size()))) + (passend.size() > 12 ? " ..." : "");
            return;
        }
        int schnitt = endetMitTrenner ? s.length() : s.length() - anfang.length();
        b.setLength(Math.max(0, schnitt));
        b.append(gemeinsam);
    }

    // ================================================================ Language Server
    static String schluessel(Path p) {
        String s = p.toAbsolutePath().normalize().toString();
        return Lsp.WINDOWS ? s.toLowerCase() : s;
    }

    static Path ausUri(String uri) {
        try {
            return Paths.get(URI.create(uri));
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** Diagnosen wie vom Server (fuer textDocument/codeAction) */
    private final Map<String, List<Object>> rohDiagnosen = new HashMap<>();

    /** zaehlt jede neue Diagnosen-Meldung eines Servers (zum Warten auf frische Diagnosen) */
    int diagnosenStand;

    List<Object> rohDiagnosen(Doc d) {
        return d.pfad == null ? List.of() : rohDiagnosen.getOrDefault(schluessel(d.pfad), List.of());
    }

    private void diagnosenSetzen(String uri, List<Object> l) {
        Path p = ausUri(uri);
        if (p == null) return;
        List<Doc.Diag> r = new ArrayList<>();
        for (Object o : l) {
            r.add(new Doc.Diag(Json.num(Json.get(o, "range", "start", "line"), 0), Json.num(Json.get(o, "range", "start", "character"), 0),
                    Json.num(Json.get(o, "range", "end", "line"), 0), Json.num(Json.get(o, "range", "end", "character"), 0),
                    Json.num(Json.get(o, "severity"), 1), String.valueOf(Json.get(o, "message")).replace('\n', ' ')));
        }
        r.sort(Comparator.comparingInt(Doc.Diag::zeile).thenComparingInt(Doc.Diag::spalte));
        String k = schluessel(p);
        diagnosen.put(k, r);
        rohDiagnosen.put(k, List.copyOf(l));
        diagnosenStand++;
        for (Doc t : tabs) if (t.pfad != null && schluessel(t.pfad).equals(k)) t.diags = r;
    }

    /** offene Texte an den Server melden (didOpen/didChange mit ganzem Text) */
    void lspSync() {
        for (Doc t : tabs) {
            Lsp lsp = lspFuer(t);
            if (t.pfad == null || lsp == null || !lsp.an()) continue;
            if (!t.lspOffen) {
                lsp.meldung("textDocument/didOpen", Json.obj("textDocument", Json.obj("uri", Lsp.uri(t.pfad), "languageId", t.sprache(), "version", t.version,
                        "text", t.t.toString())));
                t.lspOffen = true;
                t.lspVersion = t.version;
            } else if (t.lspVersion != t.version) {
                lsp.meldung("textDocument/didChange", Json.obj("textDocument", Json.obj("uri", Lsp.uri(t.pfad), "version", t.version),
                        "contentChanges", List.of(Json.obj("text", t.t.toString()))));
                t.lspVersion = t.version;
            }
        }
    }

    private void lspSchliessen(Doc d) {
        if (d.lspOffen && d.pfad != null && lspFuer(d) != null) lspFuer(d).meldung("textDocument/didClose", Json.obj("textDocument", Json.obj("uri", Lsp.uri(d.pfad))));
        d.lspOffen = false;
    }

    Map<String, Object> position(Doc d) {
        int z = d.zeileVon(d.cursor);
        return Json.obj("textDocument", Json.obj("uri", Lsp.uri(d.pfad)), "position", Json.obj("line", z, "character", d.cursor - d.anf(z)));
    }

    boolean lspBereit() {
        Doc d = d();
        Lsp lsp = lspFuer(d);
        if (d.pfad == null || lsp == null) {
            meldung = "kein TypeScript, JavaScript oder Java";
            return false;
        }
        if (!lsp.an()) {
            meldung = lsp.name + " Language Server: " + lsp.status;
            return false;
        }
        lspSync();
        return true;
    }

    int offset(Doc d, Object pos) {
        return d.stelle(Json.num(Json.get(pos, "line"), 0), Json.num(Json.get(pos, "character"), 0));
    }

    private void gotoDefinition() {
        if (oa.definition(d())) return;
        if (stapelSprung()) return;
        if (!lspBereit()) return;
        Doc d = d();
        int v = d.version;
        lspFuer(d()).anfrage("textDocument/definition", position(d), r -> {
            List<Object> l = r instanceof List<?> ? Json.list(r) : r == null ? List.of() : List.of(r);
            if (l.isEmpty()) {
                meldung = "keine Definition gefunden";
            } else {
                Object o = l.get(0);
                String uri = Json.str(Json.get(o, "uri"));
                Object range = Json.get(o, "range");
                if (uri == null) {
                    uri = Json.str(Json.get(o, "targetUri"));
                    range = Json.get(o, "targetSelectionRange");
                }
                if (d() == d && d.version == v) springen(ausUri(uri), Json.get(range, "start"));
            }
            neuMalen.run();
        });
    }

    /**
     * gd in Ausgaben (Terminal, Logs, Text ohne Language Server): Stacktrace-Zeile oder pfad:zeile
     * unter dem Cursor bzw. die erste der Zeile, die zum Projekt gehoert. false = keine Ausgabe, normal weiter.
     */
    private boolean stapelSprung() {
        Doc d = d();
        boolean ausgabe = d.term != null || d.titel != null || d.lspArt() == null;
        if (!ausgabe) return false;
        int z = d.zeileVon(d.cursor);
        String zeile = d.zeile(z);
        List<Stapel.Stelle> l = Stapel.stellen(zeile);
        if (l.isEmpty()) {
            if (d.term == null && d.titel == null) return false;
            meldung = "keine Codestelle in dieser Zeile";
            return true;
        }
        Path ordner = d.term != null ? d.term.ordner() : d.pfad != null ? d.pfad.getParent() : arbeitsordner;
        // unter dem Cursor zuerst, dann die anderen der Zeile von links
        List<Stapel.Stelle> reihe = new ArrayList<>();
        Stapel.Stelle w = Stapel.wahl(l, d.cursor - d.anf(z));
        reihe.add(w);
        for (Stapel.Stelle s : l) if (s != w) reihe.add(s);
        for (Stapel.Stelle s : reihe) {
            List<Path> pf = Stapel.dateien(s, index.dateien, ordner);
            if (pf.isEmpty()) continue;
            if (pf.size() == 1) {
                stelleOeffnen(pf.get(0), s);
                return true;
            }
            Map<String, Path> wahl = new LinkedHashMap<>();
            for (Path p : pf) wahl.put(relativ(p) + ":" + s.zeile(), p);
            wz.auswahl(pf.size() + " Dateien fuer " + s.datei(), new ArrayList<>(wahl.keySet()), null, e -> {
                if (wahl.containsKey(e)) stelleOeffnen(wahl.get(e), s);
            });
            return true;
        }
        meldung = "nicht im Projekt: " + (w.klasse() != null ? w.klasse() + " (" + w.datei() + ")" : w.datei());
        return true;
    }

    private void stelleOeffnen(Path p, Stapel.Stelle s) {
        springMerken();
        Doc z = oeffnen(p);
        if (z == null) return;
        z.cursor = z.stelle(s.zeile() - 1, s.spalte() - 1);
        if (s.spalte() <= 1) while (z.at(z.cursor) == ' ' || z.at(z.cursor) == '\t') z.cursor++;
        z.spalteMerk = -1;
        meldung = relativ(p) + ":" + s.zeile();
    }

    private List<Indexer.Datei> eigeneStand;
    private int eigeneAnzahl = -1;
    private final java.util.Set<String> eigeneEnden = new java.util.HashSet<>();

    /** gehoert paket/Datei.java zum Projekt? (alle Pfadenden der Java/Kotlin-Dateien im Index, neu nach jedem Einlesen) */
    java.util.function.Predicate<String> eigeneDatei() {
        List<Indexer.Datei> l = index.dateien;
        if (l != eigeneStand || l.size() != eigeneAnzahl) {
            eigeneStand = l;
            eigeneAnzahl = l.size();
            eigeneEnden.clear();
            for (Indexer.Datei x : l) {
                String r = x.rel().replace('\\', '/');
                if (!(r.endsWith(".java") || r.endsWith(".kt") || r.endsWith(".groovy") || r.endsWith(".scala"))) continue;
                eigeneEnden.add(r);
                for (int k = r.indexOf('/'); k >= 0; k = r.indexOf('/', k + 1)) eigeneEnden.add(r.substring(k + 1));
            }
        }
        return eigeneEnden::contains;
    }

    private void gotoImplementation() {
        if (!lspBereit()) return;
        Doc d = d();
        int v = d.version;
        String w = wortHier();
        meldung = "suche Implementierungen von " + w + " ...";
        lspFuer(d()).anfrage("textDocument/implementation", position(d), r -> {
            List<Object> l = r instanceof List<?> ? Json.list(r) : r == null ? List.of() : List.of(r);
            // Ziele (Location oder LocationLink); Dateien ausserhalb des Projekts (jdt://, Bibliotheken) fallen weg
            Map<String, Object[]> ziele = new LinkedHashMap<>();
            for (Object o : l) {
                String uri = Json.str(Json.get(o, "uri"));
                Object range = Json.get(o, "range");
                if (uri == null) {
                    uri = Json.str(Json.get(o, "targetUri"));
                    range = Json.get(o, "targetSelectionRange");
                }
                Path pf = uri == null ? null : ausUri(uri);
                if (pf == null) continue;
                Object start = Json.get(range, "start");
                int z = Json.num(Json.get(start, "line"), 0);
                String klasse = klasseBei(pf, z);
                String text = zeileAus(pf, z).strip();
                if (text.length() > 70) text = text.substring(0, 69) + "~";
                String ort = relativ(pf) + ":" + (z + 1);
                ziele.putIfAbsent(klasse + "  " + text + "   (" + ort + ")", new Object[] {pf, start});
            }
            if (d() != d || d.version != v) return;
            if (ziele.isEmpty()) {
                meldung = l.isEmpty() ? "keine Implementierung gefunden: " + w : "Implementierung nur ausserhalb des Projekts (Bibliothek)";
            } else if (ziele.size() == 1) {
                Object[] z = ziele.values().iterator().next();
                springen((Path) z[0], z[1]);
                meldung = null;
            } else {
                meldung = null;
                wz.auswahl(ziele.size() + " Implementierungen von " + w, new ArrayList<>(ziele.keySet()), null, e -> {
                    Object[] z = ziele.get(e);
                    if (z != null) springen((Path) z[0], z[1]);
                });
            }
            neuMalen.run();
        });
    }

    private static final java.util.regex.Pattern KLASSE = java.util.regex.Pattern.compile("\\b(?:class|record|enum|interface)\\s+([A-Za-z_$][\\w$]*)");

    /** Name der Klasse, in der Zeile z der Datei steht (die naechste Deklaration darueber), sonst der Dateiname */
    private String klasseBei(Path p, int z) {
        List<String> zeilen = null;
        for (Doc t : tabs) if (p.equals(t.pfad)) zeilen = Arrays.asList(t.t.toString().split("\n", -1));
        try {
            if (zeilen == null) zeilen = Files.readAllLines(p, StandardCharsets.UTF_8);
        } catch (IOException | RuntimeException e) {
            zeilen = List.of();
        }
        for (int k = Math.min(z, zeilen.size() - 1); k >= 0; k--) {
            java.util.regex.Matcher m = KLASSE.matcher(zeilen.get(k));
            if (m.find()) return m.group(1);
        }
        String datei = p.getFileName().toString();
        return datei.contains(".") ? datei.substring(0, datei.lastIndexOf('.')) : datei;
    }

    private void springen(Path p, Object start) {
        if (p == null) return;
        springMerken();
        Doc z = oeffnen(p);
        if (z == null) return;
        z.cursor = offset(z, start);
        z.spalteMerk = -1;
    }

    private void gotoError(boolean vor) {
        Doc d = d();
        if (d.diags.isEmpty()) {
            meldung = "keine Fehler";
            return;
        }
        int z = d.zeileVon(d.cursor), sp = d.cursor - d.anf(z);
        Doc.Diag ziel = vor ? d.diags.get(0) : d.diags.get(d.diags.size() - 1);
        if (vor) {
            for (Doc.Diag g : d.diags) {
                if (g.zeile() > z || (g.zeile() == z && g.spalte() > sp)) {
                    ziel = g;
                    break;
                }
            }
        } else {
            for (int i = d.diags.size() - 1; i >= 0; i--) {
                Doc.Diag g = d.diags.get(i);
                if (g.zeile() < z || (g.zeile() == z && g.spalte() < sp)) {
                    ziel = g;
                    break;
                }
            }
        }
        springMerken();
        d.cursor = d.stelle(ziel.zeile(), ziel.spalte());
        meldung = ziel.text();
        meldungFarbe = ziel.schwere() == 1 ? E_FEHLER : E_WARN;
    }

    private void hover() {
        if (!lspBereit()) return;
        Doc d = d();
        lspFuer(d()).anfrage("textDocument/hover", position(d), r -> {
            String t = hoverText(Json.get(r, "contents"));
            if (t.isBlank()) {
                meldung = "keine Information";
            } else {
                List<String> z = new ArrayList<>();
                for (String s : t.split("\n")) {
                    if (s.startsWith("```")) continue;
                    z.add(s.replace("\t", "  "));
                }
                while (!z.isEmpty() && z.get(z.size() - 1).isBlank()) z.remove(z.size() - 1);
                while (!z.isEmpty() && z.get(0).isBlank()) z.remove(0);
                info = z;
            }
            neuMalen.run();
        });
    }

    static String hoverText(Object c) {
        if (c == null) return "";
        if (c instanceof String s) return s;
        if (c instanceof List<?> l) {
            StringBuilder b = new StringBuilder();
            for (Object o : l) {
                if (b.length() > 0) b.append("\n");
                b.append(hoverText(o));
            }
            return b.toString();
        }
        Object v = Json.get(c, "value");
        return v == null ? "" : v.toString();
    }

    /** Formatieren ueber den Language Server (Java mit java.format.eclipse) */
    void lspFormat() {
        lspFormat(false);
    }

    /** zweiter: Durchlauf nach der IntelliJ-Nacharbeit (gehoert zum selben Undo-Schritt) */
    private void lspFormat(boolean zweiter) {
        if (!lspBereit()) return;
        Doc d = d();
        boolean java = "java".equals(d.lspArt());
        // IntelliJ-Stil: was Eclipse nicht kann, vorher (fehlende Klammern) und nachher (siehe IntellijNacharbeit)
        IntellijNacharbeit nach = java ? wz.intellijNacharbeit() : null;
        boolean vorher = false;
        if (nach != null) {
            String t = d.t.toString(), mitKlammern = nach.vorbereiten(t);
            if (!mitKlammern.equals(t)) {
                if (!zweiter) d.merken();
                zeilenweiseErsetzen(d, mitKlammern);
                lspSync();
                vorher = true;
            }
        }
        boolean schonGemerkt = vorher || zweiter;
        int v = d.version;
        // jdtls nimmt tabSize/insertSpaces vor dem Profil: bei Java mit Profil dessen Einrueckung mitschicken
        int[] pe = java ? wz.profilEinzug() : null;
        lspFuer(d()).anfrage("textDocument/formatting", Json.obj("textDocument", Json.obj("uri", Lsp.uri(d.pfad)),
                "options", Json.obj("tabSize", pe != null ? pe[0] : einzug, "insertSpaces", pe == null || pe[1] == 1)), r -> {
                    if (d.version != v) return;
                    List<Object> l = Json.list(r);
                    if (nach != null) {
                        String alt = d.t.toString(), neu;
                        try {
                            neu = nachgearbeitet(d, l, nach);
                        } catch (RuntimeException e) {
                            fehler("Nacharbeit zum IntelliJ-Stil: " + e);
                            neu = alt;
                        }
                        if (neu.equals(alt) && !schonGemerkt) {
                            meldung = "schon formatiert";
                        } else {
                            if (!schonGemerkt) d.merken();
                            zeilenweiseErsetzen(d, neu);
                            meldung = "formatiert (IntelliJ-Stil)";
                            if (nach.nochmal && !zweiter && d == d()) {
                                lspSync();
                                lspFormat(true);
                            }
                        }
                    } else if (l.isEmpty()) {
                        meldung = "schon formatiert";
                    } else {
                        d.merken();
                        anwenden(d, l);
                        meldung = "formatiert";
                    }
                    neuMalen.run();
                });
    }

    /** Edits des Language Servers mit der IntelliJ-Nacharbeit zum fertigen Text */
    private String nachgearbeitet(Doc d, List<Object> edits, IntellijNacharbeit nach) {
        List<int[]> b = new ArrayList<>();
        List<String> texte = new ArrayList<>();
        for (Object e : edits) {
            b.add(new int[] {offset(d, Json.get(e, "range", "start")), offset(d, Json.get(e, "range", "end")), texte.size()});
            texte.add(String.valueOf(Json.get(e, "newText")).replace("\r\n", "\n"));
        }
        b.sort((x, y) -> x[0] != y[0] ? x[0] - y[0] : x[1] - y[1]);
        List<int[]> bereiche = new ArrayList<>();
        List<String> sortiert = new ArrayList<>();
        for (int[] x : b) {
            bereiche.add(new int[] {x[0], Math.max(x[0], x[1])});
            sortiert.add(texte.get(x[2]));
        }
        return nach.anwenden(d.t.toString(), bereiche, sortiert);
    }

    /**
     * Text durch neu ersetzen, aber nur die geaenderten Zeilen (Cursor und Marken bleiben, wo der Text gleich ist):
     * gemeinsamer Anfang und Ende, dazwischen laengste gemeinsame Teilfolge der Zeilen.
     */
    static void zeilenweiseErsetzen(Doc d, String neu) {
        String alt = d.t.toString();
        if (alt.equals(neu)) return;
        String[] a = alt.split("(?<=\n)", -1), n = neu.split("(?<=\n)", -1);
        int vorne = 0, hinten = 0;
        while (vorne < a.length && vorne < n.length && a[vorne].equals(n[vorne])) vorne++;
        while (hinten < a.length - vorne && hinten < n.length - vorne && a[a.length - 1 - hinten].equals(n[n.length - 1 - hinten])) hinten++;
        int la = a.length - vorne - hinten, ln = n.length - vorne - hinten;
        int[] start = new int[a.length + 1];
        for (int i = 0; i < a.length; i++) start[i + 1] = start[i] + a[i].length();
        // Bloecke {Anfang alt, Ende alt, Anfang neu, Ende neu} (Zeilen)
        List<int[]> bloecke = new ArrayList<>();
        if ((long) la * ln > 4_000_000L) {
            bloecke.add(new int[] {vorne, vorne + la, vorne, vorne + ln});
        } else {
            int[][] l = new int[la + 1][ln + 1];
            for (int i = la - 1; i >= 0; i--)
                for (int j = ln - 1; j >= 0; j--) l[i][j] = a[vorne + i].equals(n[vorne + j]) ? l[i + 1][j + 1] + 1 : Math.max(l[i + 1][j], l[i][j + 1]);
            int i = 0, j = 0, bi = -1, bj = -1;
            while (i < la || j < ln) {
                if (i < la && j < ln && a[vorne + i].equals(n[vorne + j])) {
                    if (bi >= 0) bloecke.add(new int[] {vorne + bi, vorne + i, vorne + bj, vorne + j});
                    bi = -1;
                    i++;
                    j++;
                    continue;
                }
                if (bi < 0) {
                    bi = i;
                    bj = j;
                }
                if (j < ln && (i >= la || l[i][j + 1] >= l[i + 1][j])) j++;
                else i++;
            }
            if (bi >= 0) bloecke.add(new int[] {vorne + bi, vorne + la, vorne + bj, vorne + ln});
        }
        for (int k = bloecke.size() - 1; k >= 0; k--) {
            int[] x = bloecke.get(k);
            StringBuilder ein = new StringBuilder();
            for (int j = x[2]; j < x[3]; j++) ein.append(n[j]);
            d.ersetzen(start[x[0]], start[x[1]], ein.toString());
        }
    }

    /** TextEdits von hinten nach vorne anwenden */
    private int editDateien;

    /**
     * WorkspaceEdit anwenden (changes und documentChanges); betroffene Dateien werden geoeffnet, der aktive Tab
     * bleibt. Ergebnis: Zahl der Aenderungen (editDateien: Zahl der Dateien)
     */
    int editAnwenden(Object r) {
        Map<String, List<Object>> je = new java.util.LinkedHashMap<>();
        Object ch = Json.get(r, "changes");
        if (ch instanceof Map<?, ?> m) {
            for (var e : m.entrySet()) je.put((String) e.getKey(), Json.list(e.getValue()));
        }
        for (Object dc : Json.list(Json.get(r, "documentChanges"))) {
            String u = Json.str(Json.get(dc, "textDocument", "uri"));
            if (u != null) je.computeIfAbsent(u, k -> new ArrayList<>()).addAll(Json.list(Json.get(dc, "edits")));
        }
        int a = aktiv, stellen = 0;
        for (var e : je.entrySet()) {
            Path pf = ausUri(e.getKey());
            Doc t = null;
            if (pf != null) for (Doc x : tabs) if (pf.equals(x.pfad)) t = x;
            if (t == null && pf != null) t = oeffnen(pf);
            if (t == null) continue;
            t.merken();
            anwenden(t, e.getValue());
            stellen += e.getValue().size();
        }
        aktiv = Math.max(0, Math.min(a, tabs.size() - 1));
        editDateien = je.size();
        lspSync();
        return stellen;
    }

    void anwenden(Doc d, List<Object> edits) {
        List<int[]> b = new ArrayList<>();
        List<String> texte = new ArrayList<>();
        for (Object e : edits) {
            b.add(new int[] {offset(d, Json.get(e, "range", "start")), offset(d, Json.get(e, "range", "end")), texte.size()});
            texte.add(String.valueOf(Json.get(e, "newText")).replace("\r\n", "\n"));
        }
        b.sort((x, y) -> x[0] != y[0] ? y[0] - x[0] : y[1] - x[1]);
        for (int[] x : b) d.ersetzen(x[0], Math.max(x[0], x[1]), texte.get(x[2]));
    }

    private void references() {
        if (oa.verwendungenImPuffer(d())) return;
        if (!lspBereit()) return;
        Doc d = d();
        Map<String, Object> p = position(d);
        p.put("context", Json.obj("includeDeclaration", true));
        String w = wortHier();
        lspFuer(d()).anfrage("textDocument/references", p, r -> {
            List<FileManager.Eintrag> l = new ArrayList<>();
            for (Object o : Json.list(r)) {
                Path pf = ausUri(Json.str(Json.get(o, "uri")));
                if (pf == null) continue;
                int z = Json.num(Json.get(o, "range", "start", "line"), 0);
                int sp = Json.num(Json.get(o, "range", "start", "character"), 0);
                int ez = Json.num(Json.get(o, "range", "end", "character"), sp);
                l.add(FileManager.Eintrag.treffer(pf, relativ(pf), z, sp, Math.max(1, ez - sp), zeileAus(pf, z)));
            }
            if (l.isEmpty()) meldung = "keine Referenzen";
            else fm.liste("Referenzen: " + w, l);
            neuMalen.run();
        });
    }

    /** Zeile einer Datei (aus offenem Tab oder von der Platte) */
    String zeileAus(Path p, int z) {
        for (Doc t : tabs) if (p.equals(t.pfad)) return t.zeile(z);
        try (var s = Files.lines(p, StandardCharsets.UTF_8)) {
            return s.skip(z).findFirst().orElse("");
        } catch (IOException | RuntimeException e) {
            return "";
        }
    }

    void renameTo(String neu) {
        renameTo(neu, null);
    }

    /** umbenennen; danach != null: diese Meldung statt "umbenannt: ..." (und bis zu zwei weitere Versuche, falls der Server noch rechnet) */
    void renameTo(String neu, String danach) {
        renameTo(neu, danach, danach == null ? 0 : 2);
    }

    private void renameTo(String neu, String danach, int nochmal) {
        if (neu.isBlank() || !lspBereit()) return;
        Doc d = d();
        Map<String, Object> p = position(d);
        p.put("newName", neu.trim());
        lspFuer(d()).anfrage("textDocument/rename", p, r -> {
            if (r == null && nochmal > 0 && d() == d) {
                int c = d.cursor;
                Timer t = new Timer(1500, ev -> {
                    if (d() != d) return;
                    d.cursor = c;
                    renameTo(neu, danach, nochmal - 1);
                });
                t.setRepeats(false);
                t.start();
                return;
            }
            if (r == null) {
                meldung = "nicht umbenannt";
                neuMalen.run();
                return;
            }
            int stellen = editAnwenden(r);
            meldung = danach != null ? danach : "umbenannt: " + stellen + " Stellen in " + editDateien + " Dateien (noch nicht gespeichert)";
            neuMalen.run();
        });
    }

    // ---------------------------------------------------------------- Vervollstaendigung
    private void vervollstaendigen() {
        if (d().chat != null) {
            if (!mm.erwaehnen(d())) meldung = "im Chat: nach @ werden Namen vorgeschlagen";
            return;
        }
        if ("sql".equals(d().sprache())) {
            wz.sqlVervollstaendigen();
            return;
        }
        if (!lspBereit()) return;
        Doc d = d();
        int a = d.cursor;
        while (a > 0 && Highlight.ident(d.at(a - 1))) a--;
        int anf = a;
        int v = d.version;
        lspFuer(d()).anfrage("textDocument/completion", position(d), r -> {
            if (d() != d || d.cursor < anf) return;
            List<Object> items = r instanceof List<?> ? Json.list(r) : Json.list(Json.get(r, "items"));
            List<Map<String, Object>> l = new ArrayList<>();
            for (Object o : items) if (o instanceof Map<?, ?>) l.add(Json.obj("item", o));
            if (l.isEmpty()) {
                if (d.version == v) meldung = "keine Vorschlaege";
                neuMalen.run();
                return;
            }
            vorschlaege = l;
            vorschlagAnf = anf;
            if (!vorschlagOffen) vorschlagVorModus = modus.equals("complete") ? "insert" : modus;
            vorschlagOffen = true;
            modus = "complete";
            filtern();
            neuMalen.run();
        });
    }

    /** fertige Vorschlaege zeigen (SQL); anf = Anfang des Wortes */
    void vorschlaegeZeigen(List<Map<String, Object>> l, int anf) {
        if (l.isEmpty()) {
            meldung = "keine Vorschlaege";
            return;
        }
        vorschlaege = l;
        vorschlagAnf = anf;
        if (!vorschlagOffen) vorschlagVorModus = modus.equals("complete") ? "insert" : modus;
        vorschlagOffen = true;
        modus = "complete";
        filtern();
    }

    private static String feld(Map<String, Object> v, String k) {
        Object o = Json.get(v.get("item"), k);
        return o == null ? null : o.toString();
    }

    private void filtern() {
        Doc d = d();
        String q = d.t.substring(Math.min(vorschlagAnf, d.cursor), d.cursor).toLowerCase();
        List<Object[]> b = new ArrayList<>();
        for (Map<String, Object> v : vorschlaege) {
            String f = feld(v, "filterText");
            if (f == null) f = feld(v, "label");
            String fl = f.toLowerCase();
            int w = q.isEmpty() ? 0 : Indexer.bewerten(fl, q, null);
            if (w < 0) continue;
            String sort = feld(v, "sortText");
            boolean vorne = fl.startsWith(q);
            b.add(new Object[] {vorne ? 0 : 1, sort == null ? f : sort, -w, v});
        }
        b.sort((x, y) -> {
            int c = Integer.compare((int) x[0], (int) y[0]);
            if (c != 0) return c;
            c = ((String) x[1]).compareTo((String) y[1]);
            return c != 0 ? c : Integer.compare((int) x[2], (int) y[2]);
        });
        List<Map<String, Object>> g = new ArrayList<>();
        for (Object[] x : b) {
            @SuppressWarnings("unchecked")
            Map<String, Object> v = (Map<String, Object>) x[3];
            g.add(v);
        }
        gefiltert = g;
        vorschlagWahl = 0;
        if (g.isEmpty()) vorschlagZu();
    }

    private void vorschlagZu() {
        vorschlagOffen = false;
        if (modus.equals("complete")) modus = vorschlagVorModus;
    }

    private void vorschlagNehmen() {
        if (gefiltert.isEmpty()) {
            vorschlagZu();
            return;
        }
        Map<String, Object> v = gefiltert.get(vorschlagWahl);
        Object item = v.get("item");
        Doc d = d();
        merken(null);
        String text = Json.str(Json.get(item, "textEdit", "newText"));
        int a = vorschlagAnf;
        if (text != null) {
            Object start = Json.get(item, "textEdit", "range", "start");
            if (start == null) start = Json.get(item, "textEdit", "replace", "start");
            if (start != null) a = Math.min(offset(d, start), d.cursor);
        } else {
            text = Json.str(Json.get(item, "insertText"));
            if (text == null) text = Json.str(Json.get(item, "label"));
        }
        if (Json.num(Json.get(item, "insertTextFormat"), 1) == 2) text = ohneSnippet(text);
        d.ersetzen(a, d.cursor, text);
        d.cursor = a + text.length();
        // automatische Importe
        List<Object> extra = Json.list(Json.get(item, "additionalTextEdits"));
        if (!extra.isEmpty()) anwenden(d, extra);
        vorschlagZu();
    }

    static String ohneSnippet(String s) {
        return s.replaceAll("\\$\\{\\d+:([^}]*)\\}", "$1").replaceAll("\\$\\{\\d+\\}", "").replaceAll("\\$\\d+", "");
    }

    // ================================================================ Maus
    private int mausX, mausY, keyTiefe;
    /** Zeilen je Rad-Schritt (Main schickt beim Trackpad einzelne Zeilen) */
    int radZeilen = 3;

    /** Maus als Taste (MAUS-LINKS, MAUS-RAD-HOCH/RUNTER), belegt in sondertasten.config */
    void mausTaste(String name, int x, int y) {
        mausX = x;
        mausY = y;
        String b = km.befehl("immer", name);
        if (b != null) ausfuehren(b, 0);
        neuMalen.run();
    }

    void maus(int x, int y, boolean klick, int rad) {
        if (popupOffen) return;
        if (fm.offen) {
            fm.maus(x, y, klick, rad);
            neuMalen.run();
            return;
        }
        int baumB = baum.breite(scr.w);
        if (baumB > 0 && x < baumB && y > oben() - 6 && y < scr.h - unten()) {
            baum.maus(x, y, klick, rad);
            nachBefehl();
            neuMalen.run();
            return;
        }
        x -= baumB;
        if (klick && modus.equals("baum")) modus = "normal";
        Doc d = d();
        if (rad != 0) {
            // Rad/Trackpad: die Ansicht rollt, der Cursor bleibt im Bild (wie Strg+E/Y), sonst zoege malen() zurueck
            int h = textZeilen() - (d.term != null ? 1 : 0), r3 = Math.min(3, (h - 1) / 2);
            d.oben = Math.max(0, Math.min(d.zeilen() - 1, d.oben + rad * radZeilen));
            int z = d.zeileVon(d.cursor), ziel = Math.max(d.oben + r3, Math.min(z, d.oben + h - r3 - 1));
            ziel = Math.max(0, Math.min(d.zeilen() - 1, ziel));
            if (ziel != z && d.term == null) {
                if (d.spalteMerk < 0) d.spalteMerk = vspalte(d, d.cursor);
                d.cursor = posBeiVspalte(d, ziel, d.spalteMerk);
            }
            neuMalen.run();
            return;
        }
        int oben = oben();
        if (klick && y >= oben && y < oben + textZeilen() * scr.lh) {
            int z = Math.min(d.zeilen() - 1, d.oben + (y - oben) / scr.lh);
            int sp = Math.max(0, (x - rand(d) * scr.cw) / scr.cw + d.links);
            d.cursor = posBeiVspalte(d, z, sp);
            d.spalteMerk = -1;
            info = null;
            if (vorschlagOffen) vorschlagZu();
            neuMalen.run();
        }
    }

    // ================================================================ Malen
    int oben() {
        return scr.lh + 14;
    }

    int unten() {
        return scr.lh + 10;
    }

    int textZeilen() {
        int h = scr.h - oben() - unten() - 8;
        if (konsoleOffen || wz.tabelleOffen() || wz.dbg.offen || wz.statusOffen || scm.offen) h = (scr.h - oben() - unten()) * 3 / 5;
        return Math.max(1, h / scr.lh);
    }

    int rand(Doc d) {
        return Math.max(5, String.valueOf(d.zeilen()).length() + 2) + (d.blame != null ? Werkzeug.BLAME_BREITE : 0);
    }

    /** schlichter Hintergrund (ohne Raster und Zeilenmuster, die mit Zeilennummern und Text kollidierten) */
    private void grund(int y, int h) {
        scr.rect(0, y, scr.w, h, E_GRUND);
    }

    /** Eckwinkel eines Rahmens (HUD): je Ecke zwei kurze Balken */
    private void ecken(int x, int y, int w, int h, int farbe) {
        int l = Math.max(6, scr.cw * 2), d = Math.max(2, scr.lh / 14);
        scr.rect(x, y, l, d, farbe);
        scr.rect(x, y, d, l, farbe);
        scr.rect(x + w - l, y, l, d, farbe);
        scr.rect(x + w - d, y, d, l, farbe);
        scr.rect(x, y + h - d, l, d, farbe);
        scr.rect(x, y + h - l, d, l, farbe);
        scr.rect(x + w - l, y + h - d, l, d, farbe);
        scr.rect(x + w - d, y + h - l, d, l, farbe);
    }

    void malen() {
        Doc d = d();
        int cw = scr.cw, lh = scr.lh, W = scr.w, H = scr.h;
        scr.noClip();
        scr.clear(E_GRUND);
        // Terminal-Tabs und .log: Ausgabe-Farben (Maven, Logs, Stacktraces), eigener Code gegen den Index geprueft
        String sp = d.term != null ? "log" : d.chat != null ? "chat" : d.sprache();
        if (sp != null && d.farbenVersion != d.version && d.t.length() < 4_000_000) {
            d.farben = sp.equals("log") ? Ausgabe.faerben(d.t, eigeneDatei()) : sp.equals("chat") ? Mattermost.faerben(d.t, mm.ich()) : sp.equals("jira") ? Jira.faerben(d.t) : sp.equals("mail") ? Mail.faerben(d.t) : Highlight.faerben(d.t, sp);
            d.farbenVersion = d.version;
        }
        oa.pruefenFalls(d);
        // ------------------------------------------------ Tab-Leiste
        int bh = lh + 8;
        scr.rect(0, 0, W, bh, E_LEISTE);
        scr.rect(0, bh, W, 2, E_TEXT);
        int ty = 4;
        String rechts = wz.bereiche();
        int maxR = Math.max(10, W / cw / 3);
        if (rechts.length() > maxR) rechts = "~" + rechts.substring(rechts.length() - maxR + 1);
        rechts += "  ";
        // HUD: Uhr rechts, Kennung links, Lineal unter der Leiste
        String uhr = HUD ? java.time.LocalTime.now().withNano(0).toString() + " " : "";
        if (HUD && uhr.length() == 6) uhr = uhr.trim() + ":00 ";
        int uw = HUD ? scr.textWidth("  " + uhr) : 0;
        // Mattermost: ungelesene Nachrichten
        String mmt = mm.anzeige(), mlt = mail.anzeige();
        int mmw = mmt == null ? 0 : scr.textWidth(" " + mmt + " ") + 2 * cw;
        int mlw = mlt == null ? 0 : scr.textWidth(" " + mlt + " ") + 2 * cw;
        int rx = W - scr.textWidth(rechts) - 8 - uw - mmw - mlw;
        // Mail: ungelesene im Posteingang (links neben Mattermost)
        if (mlt != null) {
            boolean neu = mail.ungelesen > 0;
            int lx = rx + scr.textWidth(rechts), lf = mlt.equals("Mail !") ? E_FEHLER : neu ? E_WARN : E_MATT;
            if (neu) {
                scr.rect(lx, 2, scr.textWidth(" " + mlt + " "), bh - 4, lf);
                scr.text(lx, ty, " " + mlt + " ", E_GRUND);
            } else {
                scr.text(lx, ty, " " + mlt + " ", lf);
            }
        }
        if (mmt != null) {
            boolean neu = mm.ungelesen + mm.erwaehnt > 0;
            int mx = rx + scr.textWidth(rechts) + mlw, mf = mmt.equals("MM !") ? E_FEHLER : neu ? (mm.erwaehnt > 0 ? E_FEHLER : E_WARN) : E_MATT;
            if (neu) {
                scr.rect(mx, 2, scr.textWidth(" " + mmt + " "), bh - 4, mf);
                scr.text(mx, ty, " " + mmt + " ", E_GRUND);
            } else {
                scr.text(mx, ty, " " + mmt + " ", mf);
            }
        }
        int x;
        if (HUD) {
            String kennung = " RUNENWERK//JS ";
            int kw = scr.textWidth(kennung);
            scr.rect(0, 0, kw, bh, E_TEXT);
            scr.text(0, ty, kennung, E_GRUND);
            x = kw + cw;
            int ux = W - uw - 4;
            scr.text(ux + scr.textWidth("  "), ty, uhr, E_AKZENT);
            for (int t = 0, k = 0; t < W; t += cw, k++) scr.rect(t, bh + 2, 1, k % 16 == 0 ? 4 : k % 4 == 0 ? 3 : 1, k % 4 == 0 ? E_TEXT : E_MATT);
        } else {
            x = scr.text(8, ty, ">> ", E_MATT);
        }
        scr.clip(0, 0, rx - 16, bh);
        for (int i = 0; i < tabs.size(); i++) {
            Doc u = tabs.get(i);
            String n = HUD ? " [" + (i + 1) + "] " + u.name() + (u.geaendert ? "+" : "") + " " : " " + u.name() + (u.geaendert ? "+" : "") + " ";
            int w = scr.textWidth(n);
            if (i == aktiv) {
                scr.rect(x, 2, w, bh - 2, E_TEXT);
                scr.text(x, ty, n, E_GRUND);
            } else {
                scr.text(x, ty, n, E_MATT);
            }
            x += w + cw;
        }
        scr.noClip();
        scr.text(rx, ty, rechts, E_MATT);
        // ------------------------------------------------ Dateibaum links, Text rueckt nach rechts
        baum.folgen();
        int baumB = baum.breite(W);
        if (baumB > 0) {
            baum.malen(scr, bh + 2, H - unten() - 2);
            scr.bereich(baumB, W - baumB);
            W = scr.w;
        }
        // ------------------------------------------------ Text
        int oben = oben();
        int n = textZeilen();
        boolean term = d.term != null;
        if (term) {
            // letzte Zeile: Eingabe; im Terminal-Mode folgt die Ansicht der Ausgabe
            n = Math.max(1, n - 1);
            if (modus.equals("terminal") || modus.equals("termcomplete")) d.cursor = d.t.length();
        }
        int cz = d.zeileVon(d.cursor);
        int rand = rand(d);
        int spalten = Math.max(1, W / cw - rand - 1);
        int rand3 = Math.min(3, (n - 1) / 2);
        if (cz < d.oben + rand3) d.oben = Math.max(0, cz - rand3);
        if (cz >= d.oben + n - rand3) d.oben = cz - n + rand3 + 1;
        d.oben = Math.max(0, Math.min(d.oben, d.zeilen() - 1));
        int cs = vspalte(d, d.cursor);
        if (cs < d.links) d.links = cs;
        if (cs >= d.links + spalten) d.links = cs - spalten + 1;
        // Zeile verlassen: Zusatzversatz zuruecksetzen
        if (d.versatzZeile != cz) {
            d.versatzZeile = -1;
            d.zeileVersatz = 0;
        }
        int tx = rand * cw;
        boolean visuell = modus.equals("visual") || (modus.equals("char") && vim.visArt != 0);
        // Merge-Editor (Ediff): drei Fenster statt des Textes
        if (wz.merge.sichtbar()) {
            wz.merge.malen(oben - 4, scr.h - unten() - 2);
        } else if (prAnsicht.sichtbar()) {
            prAnsicht.malen(oben - 4, scr.h - unten() - 2);
        } else if (oa.sichtbar()) {
            oa.malen(oben - 4, scr.h - unten() - 2);
        } else if (d.er != null) {
            beziehungen.malen(d.er, oben - 4, scr.h - unten() - 2);
        } else {
            grund(oben - 4, n * lh + 4);
            // PROG-Layout: Tastenbelegung blass im Hintergrund
            if (tb.basis.equals("prog") && kf.an("layout.prog.bild", true) && d.term == null) tastaturBild(tx, oben, W - tx, n * lh);
            boolean genau = !suche.equals(suche.toLowerCase());
            String sucheK = !sucheZeigen ? "" : genau ? suche : suche.toLowerCase();
            if (visuell) vim.anker = Math.max(0, Math.min(vim.anker, d.t.length()));
            int selLo = Math.min(vim.anker, d.cursor), selHi = Math.max(vim.anker, d.cursor);
            int selZ1 = d.zeileVon(selLo), selZ2 = d.zeileVon(selHi);
            int ankerSp = visuell ? vspalte(d, vim.anker) : 0;
            int selV1 = Math.min(ankerSp, cs), selV2 = Math.max(ankerSp, cs);
            for (int k = 0; k < n; k++) {
                int z = d.oben + k;
                if (z >= d.zeilen()) break;
                int y = oben + k * lh;
                if (z == cz) scr.rect(0, y, W, lh, E_ZEILE);
                if (z == wz.dbg.haltZeile(d)) scr.rect(0, y, W, lh, 0x3A3200);
                int schwer = 0;
                for (Doc.Diag g : d.diags) {
                    if (g.zeile() <= z && g.endZeile() >= z && (schwer == 0 || g.schwere() < schwer)) schwer = g.schwere();
                }
                String nr = String.valueOf(z + 1);
                // HUD: mit Nullen aufgefuellt, gepunktete Linie zum Text
                if (HUD) {
                    int breite = rand - 2 - (d.blame != null ? Werkzeug.BLAME_BREITE : 0);
                    if (nr.length() < breite) nr = "0".repeat(breite - nr.length()) + nr;
                    for (int py = y; py < y + lh; py += 4) scr.rect((rand - 1) * cw - cw / 3, py, 1, 2, E_MATT);
                }
                int nf = z == cz ? E_HELL : E_MATT;
                if (schwer == 1) {
                    nf = E_FEHLER;
                    scr.rect(0, y, 4, lh, E_FEHLER);
                } else if (schwer == 2) {
                    nf = E_WARN;
                    scr.rect(0, y, 4, lh, E_WARN);
                }
                scr.text((rand - 1 - nr.length()) * cw, y, nr, nf);
                if (d.blame != null) {
                    // git blame: Commit, Autor, Datum am Anfang eines Commit-Blocks
                    String bt = Werkzeug.blameText(d.blame, z);
                    boolean offen = z < d.blame.kurz.length && "-------".equals(d.blame.kurz[z]);
                    scr.clip(0, y, (Werkzeug.BLAME_BREITE - 1) * cw, lh);
                    scr.text(cw / 2, y, bt, offen ? E_WARN : z == cz ? E_HELL : E_MATT);
                    scr.noClip();
                    scr.rect((Werkzeug.BLAME_BREITE - 1) * cw, y, 1, lh, E_MATT);
                }
                var hp = d.pfad == null ? null : wz.dbg.punkte.get(d.pfad);
                if (hp != null && hp.contains(z)) {
                    // Haltepunkt: roter Punkt im Rand
                    int r = Math.max(3, lh / 4);
                    scr.rect(cw / 2, y + lh / 2 - r, 2 * r, 2 * r, E_FEHLER);
                }
                if (z == wz.dbg.haltZeile(d)) scr.text(0, y, ">", E_WARN);
                int a = d.anf(z), e = d.ende(z);
                int links = z == d.versatzZeile ? d.links + d.zeileVersatz : d.links;
                scr.clip(tx, y, W - tx, lh);
                // Auswahl (Visual)
                if (visuell && z >= selZ1 && z <= selZ2) {
                    int va, ve;
                    if (vim.visArt == 2) {
                        va = 0;
                        ve = vspalte(d, e) + 1;
                    } else if (vim.visArt == 3) {
                        va = selV1;
                        ve = d.spalteMerk >= Vim.BIS_ENDE ? Math.max(va + 1, vspalte(d, e) + 1) : selV2 + 1;
                    } else {
                        va = z == selZ1 ? vspalte(d, selLo) : 0;
                        ve = z == selZ2 ? vspalte(d, selHi) + 1 : vspalte(d, e) + 1;
                    }
                    scr.rect(tx + (va - links) * cw, y, (ve - va) * cw, lh, E_AUSWAHL);
                }
                // Suchtreffer
                if (sucheK.length() > 0) {
                    String zl = genau ? d.t.substring(a, e) : d.t.substring(a, e).toLowerCase();
                    for (int p = zl.indexOf(sucheK); p >= 0; p = zl.indexOf(sucheK, p + 1)) {
                        int vx = vspalte(d, a + p) - links;
                        scr.rect(tx + vx * cw, y, sucheK.length() * cw, lh, E_TREFFER);
                    }
                }
                int v = 0;
                for (int p = a; p < e; p++) {
                    char c = d.t.charAt(p);
                    int nv = c == '\t' ? (v / tabBreite + 1) * tabBreite : v + 1;
                    if (nv > links && v - links < spalten && c != '\t') {
                        int farbe = d.farben != null && d.farbenVersion == d.version && p < d.farben.length ? FARBEN[d.farben[p]] : E_TEXT;
                        int cp = c;
                        if (Character.isHighSurrogate(c) && p + 1 < e) cp = Character.toCodePoint(c, d.t.charAt(p + 1));
                        // Emojis farbig ueber ihre zwei Spalten; Zeichen vor U+FE0F (Emoji-Darstellung) ebenso
                        if (Screen.emoji(cp)) scr.emoji(tx + (v - links) * cw, y, cp, 2);
                        else if (p + 1 < e && d.t.charAt(p + 1) == '\uFE0F' && cp > 0x2000) scr.emoji(tx + (v - links) * cw, y, cp, 2);
                        else if (!Character.isLowSurrogate(c) && c != '\uFE0F' && c != '\u200D') scr.glyph(tx + (v - links) * cw, y, cp, farbe);
                    }
                    v = nv;
                }
                // Fehler unterwellen
                for (Doc.Diag g : d.diags) {
                    if (g.zeile() > z || g.endZeile() < z) continue;
                    int sa = g.zeile() == z ? Math.min(e, a + g.spalte()) : a;
                    int se = g.endZeile() == z ? Math.min(e, a + g.endSpalte()) : e;
                    int va = vspalte(d, sa), ve = Math.max(va + 1, vspalte(d, se));
                    scr.wave(tx + (va - links) * cw, y + lh - 3, (ve - va) * cw, g.schwere() == 1 ? E_FEHLER : E_WARN);
                }
                scr.noClip();
            }
            if (term) {
                int y = oben + n * lh;
                scr.rect(0, y, W, lh, E_ZEILE);
                scr.rect(0, y, W, 1, E_MATT);
                String pr = d.term.prompt();
                String e = d.term.eingabe.toString();
                int x0 = scr.text(cw, y, pr, E_HELL);
                int platz = Math.max(1, (W - x0) / cw - 2);
                int ab = Math.max(0, d.term.eingabeCursor - platz + 1);
                scr.clip(x0, y, W - x0, lh);
                scr.text(x0, y, e.substring(Math.min(ab, e.length())), E_TEXT);
                if (modus.equals("terminal") || modus.equals("termcomplete")) scr.rect(x0 + (d.term.eingabeCursor - ab) * cw, y + 1, Math.max(2, cw / 5), lh - 2, E_HELL);
                scr.noClip();
                if (modus.equals("termcomplete") && d.term.listeOffen) termListeMalen(d.term, x0 + Math.max(0, d.term.wortAnf - ab) * cw, y);
            }
            // ------------------------------------------------ Cursor
            if ((!konsoleOffen || !modus.equals("console")) && !modus.equals("terminal") && !modus.equals("termcomplete")) {
                int cx = tx + (cs - d.links - (cz == d.versatzZeile ? d.zeileVersatz : 0)) * cw;
                int cy = oben + (cz - d.oben) * lh;
                boolean sicht = blinkAn || !blinken;
                if (!sicht) {
                    // dunkle Phase des Blinkens: kein Cursor
                } else if (modus.equals("insert") || modus.equals("complete")) {
                    scr.rect(cx, cy + 1, Math.max(2, cw / 5), lh - 2, E_HELL);
                } else if (modus.equals("replace") || modus.equals("operator")) {
                    scr.rect(cx, cy + lh - Math.max(3, lh / 6), cw, Math.max(3, lh / 6), E_HELL);
                } else if (!fm.offen && !popupOffen) {
                    scr.rect(cx, cy + 1, cw, lh - 2, E_TEXT);
                    char ch = d.at(d.cursor);
                    if (ch > 32) scr.glyph(cx, cy, ch, E_GRUND);
                }
            }
        }
        if (HUD && !wz.merge.sichtbar() && !prAnsicht.sichtbar() && !oa.sichtbar() && d.er == null) {
            ecken(1, oben - 3, W - 2, (term ? n + 1 : n) * lh + 5, E_TEXT);
            // Bildlauf-Anzeige rechts: Spur mit Strichen, Block fuer den sichtbaren Teil, Prozent darueber
            int sx = W - cw / 2 - 3, sh = n * lh - 2 * lh, sy0 = oben + lh + lh / 2, gesamt = Math.max(1, d.zeilen());
            if (sh > 4 * lh && gesamt > n) {
                for (int t = 0; t <= 20; t++) scr.rect(sx - (t % 5 == 0 ? 3 : 1), sy0 + t * sh / 20, t % 5 == 0 ? 7 : 3, 1, E_MATT);
                scr.rect(sx, sy0, 1, sh, E_MATT);
                int by = sy0 + (int) ((long) d.oben * sh / gesamt), bh2 = Math.max(lh / 2, (int) ((long) n * sh / gesamt));
                scr.rect(sx - 2, by, 5, Math.min(bh2, sy0 + sh - by), E_TEXT);
                String pz = String.format("%03d%%", Math.min(100, (cz + 1) * 100 / gesamt));
                scr.text(W - scr.textWidth(pz) - cw, oben, pz, E_MATT);
            }
        }
        int panelY = oben + textZeilen() * lh + 6;
        if (konsoleOffen) konsoleMalen(panelY);
        else if (wz.statusOffen) wz.statusMalen(panelY);
        else if (scm.offen && !prAnsicht.sichtbar()) scm.malen(panelY);
        else if (wz.dbg.offen && (modus.equals("debug") || !wz.tabelleOffen() || !modus.equals("result"))) wz.dbg.malen(panelY);
        else if (wz.tabelleOffen()) wz.ergebnisMalen(panelY);
        if (vorschlagOffen) vorschlaegeMalen(tx + (cs - d.links) * cw, oben + (cz - d.oben + 1) * lh);
        if (info != null) infoMalen(tx + (cs - d.links) * cw, oben + (cz - d.oben) * lh);
        scr.ganz();
        W = scr.w;
        if (fm.offen) fm.malen(scr, bh + 2, H - unten());
        if (popupOffen) popupMalen();
        if (wz.auswahlOffen) wz.auswahlMalen();
        if (emoji.offen) emoji.malen();
        if (formular.offen) formular.malen();
        // ------------------------------------------------ Statuszeile
        int sy = H - unten();
        scr.rect(0, sy - 2, W, 2, HUD ? E_TEXT : E_MATT);
        scr.rect(0, sy, W, unten(), E_LEISTE);
        String m = " " + modusAnzeige() + " ";
        int mw = scr.textWidth(m);
        int mf = modus.equals("insert") || modus.equals("replace") ? E_WARN : modus.equals("console") ? E_HELL : visuell ? E_INFO
                : modus.startsWith("debug") ? E_FEHLER : E_TEXT;
        int my = sy + (unten() - lh) / 2;
        scr.rect(0, sy, mw, unten(), mf);
        scr.text(0, my, m, E_GRUND);
        // Tastaturlayout: eigene Farbe je Layout, direkt neben dem Mode
        String lt = " " + Tastatur.kurz(tb.aktiv) + " ";
        int lw = scr.textWidth(lt);
        scr.rect(mw + 2, sy, lw, unten(), layoutFarbe());
        scr.text(mw + 2, my, lt, E_GRUND);
        mw += lw + 2;
        // offenes Menue (SPACE g ...): alle Tasten mit ihrer Funktion, passt es nicht, Zeilen darueber
        if (!folge.isEmpty() && km.menu(modus, folge) != null) {
            menuMalen(mw + cw, sy, my);
            return;
        }
        // Ansichten mit eigenen Tasten: statt Pfad und Position alle Tasten mit ihrer Funktion
        String[][] tasten = prAnsicht.sichtbar() ? prAnsicht.tastenJetzt() : modus.equals("pullrequests") ? Scm.TASTEN : modus.equals("baum") ? Dateibaum.TASTEN : d.er != null && modus.equals("er") ? Beziehungen.TASTEN : wz.dbg.tastenJetzt();
        if (tasten != null) {
            tastenMalen(tasten, mw + cw, sy, my);
            return;
        }
        String pf = (d.term != null || d.titel != null ? d.name() : relativ(d.pfad)) + (d.nurLesen ? " [nur lesen]" : "") + (d.geaendert ? " [+]" : "");
        // langer Pfad: vorne kuerzen, damit rechts Platz bleibt
        int maxPf = Math.max(10, W / cw / 2);
        if (pf.length() > maxPf) pf = "~" + pf.substring(pf.length() - maxPf + 1);
        x = scr.text(mw + cw, my, pf, E_HELL);
        int fehler = 0, warn = 0;
        for (Doc.Diag g : d.diags) {
            if (g.schwere() == 1) fehler++;
            else if (g.schwere() == 2) warn++;
        }
        String r = (vim.makroReg != 0 ? "rec @" + vim.makroReg + "   " : "") + (vim.regWahl != 0 ? "\"" + vim.regWahl + " " : "")
                + (vim.zaehler > 0 ? vim.zaehler + " " : "") + (vim.opOffen ? vim.op + " " : "") + (folge.isEmpty() ? "" : folge + "   ") + (fehler + warn > 0 ? "x" + fehler + " !" + warn + "   " : "") + wz.status() + "   "
                + (index.laeuft ? "Index..." : "Index " + index.dateien.size()) + "   " + (HUD ? String.format("LN %04d COL %03d", cz + 1, cs + 1) : (cz + 1) + ":" + (cs + 1)) + " ";
        int rw = scr.textWidth(r);
        scr.text(W - rw - cw, my, r, E_TEXT);
        // Hinweis: Meldung, sonst Fehler der Zeile, sonst git blame
        String hw = meldung;
        int hf = meldungFarbe;
        if (hw == null) {
            for (Doc.Diag g : d.diags) {
                if (g.zeile() == cz) {
                    hw = g.text();
                    hf = g.schwere() == 1 ? E_FEHLER : E_WARN;
                    break;
                }
            }
        }
        if (hw == null && d.blame != null && cz < d.blame.kurz.length && d.blame.kurz[cz] != null) {
            hw = d.blame.kurz[cz] + " " + d.blame.autor[cz] + (d.blame.datum[cz].isEmpty() ? "" : ", " + d.blame.datum[cz]) + ": " + d.blame.nachricht[cz];
            hf = E_INFO;
        }
        int ende = W - rw - 2 * cw;
        x = kategorienMalen(x + 2 * cw, my, ende, hw == null ? 0 : Math.min(scr.textWidth(hw), 50 * cw)) - 2 * cw;
        scr.clip(x + 2 * cw, sy, ende - cw - x, unten());
        if (hw != null) scr.text(x + 2 * cw, my, hw, hf);
        scr.noClip();
        meldungFarbe = meldung == null ? E_WARN : meldungFarbe;
    }

    /** Shift gehalten, Feststelltaste an (von Main, fuer das Tastaturbild im PROG-Layout) */
    volatile boolean shiftAn, feststellAn;

    void umschaltung(boolean shift, boolean feststell) {
        if (shift == shiftAn && feststell == feststellAn) return;
        shiftAn = shift;
        feststellAn = feststell;
        if (tb.basis.equals("prog")) neuMalen.run();
    }

    /** Zeilen der Tastatur: erste Position, Anzahl Tasten, Versatz in Tastenbreiten (ISO-Tastatur) */
    private static final double[][] TASTENREIHEN = {{0, 13, 0}, {13, 13, 1.5}, {26, 11, 1.75}, {37, 11, 1.25}};

    /**
     * Tastatur mit der Belegung des aktiven Layouts, blass im Textbereich (unten mittig): je Taste mittig das Zeichen
     * ohne Shift, oben links das mit Shift, oben rechts klein die Aufschrift; anders als en_US belegte Tasten heller
     */
    private void tastaturBild(int x0, int y0, int w, int h) {
        int cw = scr.cw, lh = scr.lh;
        int kh = 2 * lh + 6;
        int kw = (int) Math.min(w / 15.6, kh * 1.6);
        if (kw < 4 * cw || 4 * kh + 3 * 4 + 2 * lh > h) return;
        int gesamtB = (int) (14.5 * kw), gesamtH = 4 * kh + 3 * 4;
        int x = x0 + (w - gesamtB) / 2, y = y0 + h - gesamtH - lh;
        int rahmen = Screen.mix(E_GRUND, E_TEXT, 40), rahmenHell = Screen.mix(E_GRUND, E_TEXT, 90), fuell = Screen.mix(E_GRUND, E_TEXT, 14);
        int zeichen = Screen.mix(E_GRUND, E_HELL, 70), zeichenHell = Screen.mix(E_GRUND, E_HELL, 150), shift = Screen.mix(E_GRUND, E_TEXT, 85),
                aufschr = Screen.mix(E_GRUND, E_TEXT, 55);
        String ebene = shiftAn ? "SHIFT" : feststellAn ? "FESTSTELL" : null;
        int tx2 = scr.text(x, y - lh - 2, "PROG-Layout  (Strg+G schaltet weiter, layout.prog.bild = off blendet aus)", aufschr);
        if (ebene != null) {
            int ew = scr.textWidth(" " + ebene + " ");
            scr.rect(tx2 + 2 * cw, y - lh - 2, ew, lh, E_WARN);
            scr.text(tx2 + 2 * cw, y - lh - 2, " " + ebene + " ", E_GRUND);
        }
        String en = Tastatur.EN_N, enS = Tastatur.EN_S;
        for (int r = 0; r < TASTENREIHEN.length; r++) {
            int erst = (int) TASTENREIHEN[r][0], anz = (int) TASTENREIHEN[r][1];
            int ky = y + r * (kh + 4);
            for (int k = 0; k < anz; k++) {
                int pos = erst + k;
                int kx = x + (int) ((TASTENREIHEN[r][2] + k) * kw);
                char[] b = tb.taste(pos);
                boolean anders = b[0] != en.charAt(pos) || b[1] != enS.charAt(pos);
                // Shift: alle Tasten in der oberen Ebene; Feststelltaste: nur die Buchstabentasten
                boolean hoch = shiftAn || feststellAn && Character.isLetter(en.charAt(pos));
                if (hoch) {
                    // die Shift-Ebene gross und hell, die untere klein oben links
                    scr.rect(kx + 1, ky + 1, kw - 6, kh - 2, Screen.mix(E_GRUND, E_WARN, 60));
                    scr.frame(kx, ky, kw - 4, kh, E_WARN);
                    scr.text(kx + cw / 2, ky + 3, String.valueOf(b[0]), shift);
                    scr.text(kx + kw - 4 - cw - cw / 2, ky + 3, String.valueOf(tb.aufschrift(pos)), aufschr);
                    scr.text(kx + (kw - 4 - cw) / 2, ky + kh - lh - 3, String.valueOf(b[1]), E_WARN);
                    continue;
                }
                if (anders) scr.rect(kx + 1, ky + 1, kw - 6, kh - 2, fuell);
                scr.frame(kx, ky, kw - 4, kh, anders ? rahmenHell : rahmen);
                scr.text(kx + cw / 2, ky + 3, String.valueOf(b[1]), shift);
                scr.text(kx + kw - 4 - cw - cw / 2, ky + 3, String.valueOf(tb.aufschrift(pos)), aufschr);
                scr.text(kx + (kw - 4 - cw) / 2, ky + kh - lh - 3, String.valueOf(b[0]), anders ? zeichenHell : zeichen);
            }
        }
    }

    /** zurueck in den Terminal-Mode, sobald die Vorschlagsliste zu ist */
    private void termListeZu() {
        if (d().term == null || !d().term.listeOffen) {
            if (modus.equals("termcomplete")) modus = "terminal";
        }
    }

    /** Vorschlagsliste der Terminal-Eingabe, ueber der Eingabezeile (x = Anfang des Wortes) */
    private void termListeMalen(Terminal t, int x, int yZeile) {
        int cw = scr.cw, lh = scr.lh;
        List<TermVervollst.Vorschlag> l = t.liste;
        int n = Math.min(12, l.size());
        if (n == 0) return;
        int breite = 24;
        for (TermVervollst.Vorschlag v : l.subList(0, Math.min(300, l.size()))) {
            breite = Math.max(breite, v.zeige().length() + (v.detail().isEmpty() ? 0 : Math.min(50, v.detail().length()) + 3));
        }
        breite = Math.min(breite + 4, scr.w / cw - 4);
        int w = breite * cw, h = n * lh + 8 + (l.size() > n ? lh : 0);
        if (x + w > scr.w - 8) x = Math.max(8, scr.w - 8 - w);
        int y = Math.max(0, yZeile - h - 2);
        kasten(x, y, w, h);
        int oben = Math.max(0, Math.min(t.wahl - n / 2, l.size() - n));
        scr.clip(x, y, w, h);
        for (int k = 0; k < n; k++) {
            int i = oben + k;
            TermVervollst.Vorschlag v = l.get(i);
            int zy = y + 4 + k * lh;
            boolean an = i == t.wahl;
            if (an) scr.rect(x + 3, zy, w - 6, lh, E_TEXT);
            scr.text(x + cw, zy, String.valueOf(v.art()), an ? E_GRUND : E_INFO);
            scr.text(x + 3 * cw, zy, v.zeige(), an ? E_GRUND : v.art() == 'd' ? E_HELL : E_TEXT);
            String dt = v.detail().replace('\n', ' ');
            if (dt.length() > 50) dt = dt.substring(0, 49) + "~";
            if (!dt.isEmpty()) scr.text(x + w - cw - scr.textWidth(dt), zy, dt, an ? E_GRUND : E_MATT);
        }
        if (l.size() > n) scr.text(x + cw, y + 4 + n * lh, (t.wahl + 1) + "/" + l.size() + "   TAB weiter  ENTER nehmen  ESC zu", E_MATT);
        scr.noClip();
    }

    /** Farbe des Tastaturlayouts in der Statuszeile */
    int layoutFarbe() {
        return switch (tb.basis) {
            case "de_DE" -> 0xFFE45C;
            case "prog" -> 0xFF6AD5;
            default -> 0x3DE8FF;
        };
    }

    private String modusAnzeige() {
        if (modus.equals("visual") || (modus.equals("char") && vim.visArt != 0)) {
            return vim.visArt == 2 ? "V-LINE" : vim.visArt == 3 ? "V-BLOCK" : "VISUAL";
        }
        return switch (modus) {
            case "insert" -> "INSERT";
            case "replace" -> "REPLACE";
            case "normal" -> "NORMAL";
            case "operator" -> "NORMAL " + vim.op;
            case "result" -> "ERGEBNIS";
            case "debug", "debugstep" -> wz.dbg.modusName();
            case "terminal", "termcomplete" -> "TERMINAL";
            case "gitstatus" -> "GIT";
            case "merge" -> "MERGE";
            case "openapi" -> "OPENAPI";
            case "pullrequests" -> "PULL REQUESTS";
            case "prdiff" -> prAnsicht.lokal ? "DIFF" : "PULL REQUEST";
            case "picker" -> "AUSWAHL";
            case "emoji" -> "EMOJI";
            case "formular" -> "FORMULAR";
            case "er" -> "BEZIEHUNGEN";
            case "baum" -> "DATEIBAUM";
            default -> modus;
        };
    }

    /**
     * Kategorien der Leertaste (menu SPACE in keymap.config) dauerhaft in der Statuszeile ab x0, nur mit
     * statuszeile.kategorien = on (sonst erscheinen sie erst nach der Leertaste):
     * erst mit Titeln, sonst nur die Tasten; passt es nicht neben den Hinweis (Breite frei), gar nicht.
     * Gibt das neue x zurueck.
     */
    private int kategorienMalen(int x0, int my, int ende, int frei) {
        if (!kf.an("statuszeile.kategorien", false) || km.menu(modus, "SPACE") == null) return x0;
        List<String[]> e = km.menuEintraege(modus, "SPACE");
        if (e.isEmpty()) return x0;
        int cw = scr.cw;
        String vor = " \u2423 ";
        for (int kurz = 0; kurz < 2; kurz++) {
            int b = scr.textWidth(vor) + cw;
            for (String[] t : e) b += scr.textWidth(" " + t[0] + " ") + (kurz == 0 ? cw / 2 + scr.textWidth(titelOhnePfeil(t[1])) + 2 * cw : cw);
            if (x0 + b + frei > ende) continue;
            int x = x0, lh = scr.lh;
            int vw = scr.textWidth(vor);
            scr.rect(x, my, vw, lh, E_TASTE);
            scr.text(x, my, vor, E_HELL);
            x += vw + cw;
            for (String[] t : e) {
                boolean menue = t[2].equals("menu");
                int kw = scr.textWidth(" " + t[0] + " ");
                scr.rect(x, my, kw, lh, menue ? E_MENU : E_TASTE);
                scr.text(x, my, " " + t[0] + " ", menue ? E_GRUND : E_HELL);
                x += kw;
                x = kurz == 0 ? scr.text(x + cw / 2, my, titelOhnePfeil(t[1]), menue ? E_MENU : E_TEXT) + 2 * cw : x + cw;
            }
            return x;
        }
        return x0;
    }

    private static String titelOhnePfeil(String t) {
        return t.endsWith(" \u00bb") ? t.substring(0, t.length() - 2) : t;
    }

    /** Titel des offenen Menues mit den Titeln darueber ("Git > Branch") */
    private String menuTitel() {
        StringBuilder t = new StringBuilder();
        String[] teile = folge.split(" ");
        String f = "";
        for (String x : teile) {
            f = f.isEmpty() ? x : f + " " + x;
            Keymap.Menu m = km.menu(modus, f);
            if (m != null) t.append(t.length() > 0 ? " > " : "").append(m.titel.isEmpty() ? f : m.titel);
        }
        return t.toString();
    }

    /**
     * Menue in der Statuszeile: Titel, dann Taste und Text; was nicht in die Zeile passt, steht in Zeilen
     * darueber (unterste zuerst gefuellt). Rechts ESC und BACKSPACE.
     */
    private void menuMalen(int x0, int sy, int my) {
        int W = scr.w, cw = scr.cw, lh = scr.lh;
        List<String[]> e = km.menuEintraege(modus, folge);
        String titel = menuTitel();
        int x = scr.text(x0, my, titel, E_HELL) + 2 * cw;
        String hilfe = folge.contains(" ") && km.menu(modus, folge.substring(0, folge.lastIndexOf(' '))) != null ? "ESC zu  BACKSPACE zurueck" : "ESC zu";
        int rechts = W - scr.textWidth(hilfe) - cw;
        scr.text(rechts, my, hilfe, E_MATT);
        if (meldung != null) {
            int mb = scr.textWidth(meldung);
            if (rechts - mb - 2 * cw > x + 20 * cw) {
                rechts -= mb + 2 * cw;
                scr.text(rechts, my, meldung, meldungFarbe);
            }
        }
        // Zeilen bilden: erste in der Statuszeile ab x, weitere ueber volle Breite
        List<List<String[]>> zeilen = new ArrayList<>();
        List<String[]> z = new ArrayList<>();
        int frei = rechts - x - cw, start = x;
        for (String[] t : e) {
            int b = scr.textWidth(" " + t[0] + " ") + cw / 2 + scr.textWidth(t[1]) + 2 * cw;
            if (!z.isEmpty() && b > frei) {
                zeilen.add(z);
                z = new ArrayList<>();
                frei = W - 2 * cw;
            }
            z.add(t);
            frei -= b;
        }
        if (!z.isEmpty()) zeilen.add(z);
        int hz = unten();
        for (int i = 0; i < zeilen.size(); i++) {
            int yy = i == 0 ? my : sy - i * hz + (hz - lh) / 2;
            int xx = i == 0 ? start : cw;
            if (i > 0) {
                scr.rect(0, sy - i * hz, W, hz, E_LEISTE);
                scr.rect(0, sy - i * hz, W, 1, E_MATT);
            }
            for (String[] t : zeilen.get(i)) {
                int kw = scr.textWidth(" " + t[0] + " ");
                // Unterkategorie: Taste farbig gefuellt, Titel farbig mit », direkter Befehl wie gehabt
                boolean menue = t[2].equals("menu");
                scr.rect(xx, yy, kw, lh, menue ? E_MENU : E_TASTE);
                scr.text(xx, yy, " " + t[0] + " ", menue ? E_GRUND : E_HELL);
                xx = scr.text(xx + kw + cw / 2, yy, t[1], menue ? E_MENU : E_TEXT) + 2 * cw;
            }
        }
    }

    private void tastenMalen(String[][] tasten, int x0, int sy, int my) {
        int W = scr.w, cw = scr.cw;
        int rechts = W;
        if (meldung != null) {
            String t = meldung.length() > W / cw / 3 ? meldung.substring(0, W / cw / 3 - 1) + "~" : meldung;
            rechts = W - scr.textWidth(t) - 2 * cw;
            scr.text(rechts + cw, my, t, meldungFarbe);
        }
        // passt nicht alles: kurze Namen, dann die hinteren (unwichtigeren) weglassen
        int platz = rechts - x0 - cw;
        int n = tasten.length;
        boolean kurz = tastenBreite(tasten, n, false) > platz;
        while (n > 1 && tastenBreite(tasten, n, kurz) > platz) n--;
        scr.clip(x0, sy, platz, unten());
        int x = x0;
        for (int i = 0; i < n; i++) {
            String[] t = tasten[i];
            int kw = scr.textWidth(" " + t[0] + " ");
            scr.rect(x, my, kw, scr.lh, E_TASTE);
            scr.text(x, my, " " + t[0] + " ", E_HELL);
            x = scr.text(x + kw + cw / 2, my, kurz && t.length > 2 ? t[2] : t[1], E_TEXT) + (kurz ? cw + cw / 2 : 2 * cw);
        }
        scr.noClip();
        meldungFarbe = meldung == null ? E_WARN : meldungFarbe;
    }

    private int tastenBreite(String[][] tasten, int n, boolean kurz) {
        int b = 0, cw = scr.cw;
        for (int i = 0; i < n; i++) b += scr.textWidth(" " + tasten[i][0] + " ") + cw / 2 + scr.textWidth(kurz && tasten[i].length > 2 ? tasten[i][2] : tasten[i][1]) + (kurz ? cw + cw / 2 : 2 * cw);
        return b;
    }

    private void konsoleMalen(int y0) {
        int W = scr.w, lh = scr.lh, cw = scr.cw;
        int h = scr.h - unten() - 6 - y0;
        scr.rect(0, y0, W, h, E_KONSOLE);
        scr.frame(4, y0, W - 8, h, E_TEXT);
        scr.frame(5, y0 + 1, W - 10, h - 2, E_MATT);
        String titel = " TERMINAL ";
        scr.rect(3 * cw, y0 - lh / 2, scr.textWidth(titel), lh, E_KONSOLE);
        scr.text(3 * cw, y0 - lh / 2, titel, E_HELL);
        int zeilen = Math.max(0, (h - lh - lh) / lh);
        int a = Math.max(0, konsole.size() - zeilen);
        scr.clip(8, y0 + 2, W - 16, h - 4);
        for (int i = a; i < konsole.size(); i++) scr.text(2 * cw, y0 + lh / 2 + (i - a) * lh, konsole.get(i), konsoleFarbe.get(i));
        int ey = y0 + h - lh - 6;
        int x = scr.text(2 * cw, ey, "runen> ", E_HELL);
        x = scr.text(x, ey, eingabe, E_TEXT);
        if (modus.equals("console")) scr.rect(x + 1, ey + 1, cw - 2, lh - 2, E_TEXT);
        scr.noClip();
    }

    private void kasten(int x, int y, int w, int h) {
        scr.rect(x + 6, y + 6, w, h, 0x000000);
        scr.rect(x, y, w, h, E_KONSOLE);
        scr.frame(x, y, w, h, E_HELL);
        scr.frame(x + 3, y + 3, w - 6, h - 6, E_MATT);
        if (HUD) ecken(x - 2, y - 2, w + 4, h + 4, E_AKZENT);
    }

    private void popupMalen() {
        int cw = scr.cw, lh = scr.lh;
        int w = Math.min(scr.w - 4 * cw, Math.max(100 * cw, scr.textWidth(popupTitel) + 6 * cw));
        int h = lh * 5 + 20;
        int x = (scr.w - w) / 2, y = (scr.h - h) / 2;
        kasten(x, y, w, h);
        scr.clip(x, y, w, h);
        scr.text(x + 2 * cw, y + lh / 2 + 4, popupTitel, E_HELL);
        int ey = y + lh * 2;
        scr.rect(x + 2 * cw, ey, w - 4 * cw, lh + 8, E_ZEILE);
        scr.frame(x + 2 * cw, ey, w - 4 * cw, lh + 8, E_MATT);
        String e = popupEingabe.toString();
        int platz = (w - 6 * cw) / cw;
        if (e.length() > platz) e = e.substring(e.length() - platz);
        int ex = scr.text(x + 3 * cw, ey + 4, e, E_TEXT);
        scr.rect(ex + 1, ey + 5, cw - 2, lh - 2, E_TEXT);
        scr.text(x + 2 * cw, y + h - lh - 8, "ENTER ausfuehren   ESC abbrechen   TAB Pfad ergaenzen   Strg+U leeren", E_MATT);
        scr.noClip();
    }

    private void vorschlaegeMalen(int x, int y) {
        int cw = scr.cw, lh = scr.lh;
        int n = Math.min(12, gefiltert.size());
        if (n == 0) return;
        int breite = 30;
        for (Map<String, Object> v : gefiltert.subList(0, Math.min(200, gefiltert.size()))) {
            String l = feld(v, "label");
            String dt = feld(v, "detail");
            breite = Math.max(breite, l.length() + (dt == null ? 0 : Math.min(40, dt.length()) + 3));
        }
        breite = Math.min(breite + 4, scr.w / cw - 4);
        int w = breite * cw, h = n * lh + 8;
        if (x + w > scr.w - 8) x = Math.max(8, scr.w - 8 - w);
        if (y + h > scr.h - unten()) y = y - lh - h;
        kasten(x, y, w, h);
        int oben = Math.max(0, Math.min(vorschlagWahl - n / 2, gefiltert.size() - n));
        scr.clip(x, y, w, h);
        for (int k = 0; k < n; k++) {
            int i = oben + k;
            Map<String, Object> v = gefiltert.get(i);
            int zy = y + 4 + k * lh;
            int f = E_TEXT;
            if (i == vorschlagWahl) {
                scr.rect(x + 3, zy, w - 6, lh, E_TEXT);
                f = E_GRUND;
            }
            int art = Json.num(Json.get(v.get("item"), "kind"), 0);
            scr.text(x + cw, zy, artZeichen(art), i == vorschlagWahl ? E_GRUND : E_INFO);
            scr.text(x + 3 * cw, zy, feld(v, "label"), f);
            String dt = feld(v, "detail");
            if (dt != null) {
                dt = dt.replace('\n', ' ');
                if (dt.length() > 40) dt = dt.substring(0, 39) + "~";
                scr.text(x + w - cw - scr.textWidth(dt), zy, dt, i == vorschlagWahl ? E_GRUND : E_MATT);
            }
        }
        scr.noClip();
    }

    private static String artZeichen(int k) {
        return switch (k) {
            case 2, 3 -> "f";
            case 4 -> "c";
            case 5, 10 -> "p";
            case 6 -> "v";
            case 7, 22 -> "C";
            case 8 -> "I";
            case 9 -> "M";
            case 13 -> "E";
            case 14 -> "k";
            case 21 -> "K";
            case 25 -> "T";
            default -> " ";
        };
    }

    private void infoMalen(int x, int y) {
        int cw = scr.cw, lh = scr.lh;
        int maxB = Math.min(120, scr.w / cw - 6);
        List<String> z = new ArrayList<>();
        for (String s : info) {
            while (s.length() > maxB) {
                z.add(s.substring(0, maxB));
                s = s.substring(maxB);
            }
            z.add(s);
        }
        if (z.size() > 24) z = z.subList(0, 24);
        int breite = 10;
        for (String s : z) breite = Math.max(breite, s.length());
        int w = (breite + 4) * cw, h = z.size() * lh + 12;
        x = Math.max(8, Math.min(x, scr.w - w - 8));
        int yy = y - h - 4;
        if (yy < oben()) yy = y + lh + 4;
        kasten(x, yy, w, h);
        for (int k = 0; k < z.size(); k++) scr.text(x + 2 * cw, yy + 6 + k * lh, z.get(k), k == 0 ? E_INFO : E_TEXT);
    }
}
