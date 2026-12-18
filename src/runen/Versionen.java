package runen;

import java.io.IOException;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.Stream;

/**
 * Versionen einer Datei unter einem Alias, ausserhalb von Projekt und Git (Leertaste v): der Inhalt im Editor wird
 * unter einem Namen abgelegt und laesst sich spaeter wieder einsetzen. Ablage: ~/.runenjs/versionen (versionen.ordner),
 * je Datei ein Ordner NAME-HASH (Hash des vollen Pfads) mit einer Datei je Alias.
 */
final class Versionen {
    private static final String VOR = "v-", NACH = ".txt";
    private static final DateTimeFormatter ZEIT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
    private final Editor ed;

    record Version(String alias, Path ablage, long zeit) {}

    Versionen(Editor ed) {
        this.ed = ed;
    }

    // ================================================================ Ablage
    private Path wurzel() {
        String o = ed.kf.get("versionen.ordner", "").strip();
        Path eigen = Path.of(System.getProperty("user.home"), ".runenjs");
        if (o.isEmpty()) return eigen.resolve("versionen");
        // relative Pfade nie im Projekt, sondern unter ~/.runenjs
        return o.startsWith("~") ? ed.aufloesen(o) : eigen.resolve(o).toAbsolutePath().normalize();
    }

    /** Ordner mit den Versionen der Datei p */
    Path ordner(Path p) {
        String voll = p.toAbsolutePath().normalize().toString();
        try {
            byte[] h = MessageDigest.getInstance("SHA-256").digest(voll.getBytes(StandardCharsets.UTF_8));
            return wurzel().resolve(p.getFileName() + "-" + HexFormat.of().formatHex(h, 0, 8));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Dateiname zum Alias: alles ausser Buchstaben, Ziffern und . - _ kodiert */
    private static String dateiname(String alias) {
        return VOR + URLEncoder.encode(alias, StandardCharsets.UTF_8).replace("*", "%2A") + NACH;
    }

    /** alle Versionen der Datei, neueste zuerst */
    List<Version> liste(Path p) throws IOException {
        List<Version> l = new ArrayList<>();
        Path o = ordner(p);
        if (!Files.isDirectory(o)) return l;
        List<Path> da;
        try (Stream<Path> s = Files.list(o)) {
            da = s.toList();
        }
        for (Path x : da) {
            String n = x.getFileName().toString();
            if (!n.startsWith(VOR) || !n.endsWith(NACH)) continue;
            String a = URLDecoder.decode(n.substring(VOR.length(), n.length() - NACH.length()), StandardCharsets.UTF_8);
            l.add(new Version(a, x, Files.getLastModifiedTime(x).toMillis()));
        }
        l.sort(Comparator.comparingLong(Version::zeit).reversed().thenComparing(Version::alias));
        return l;
    }

    private void ablegen(Path p, String alias, Version alt, String text) throws IOException {
        Path w = wurzel(), o = ordner(p);
        Files.createDirectories(o);
        // liegt die Ablage doch in einem Git-Repo (z. B. Home-Ordner unter Git), ignoriert Git sie
        Path ig = w.resolve(".gitignore");
        if (!Files.exists(ig)) Files.writeString(ig, "*\n");
        Files.writeString(o.resolve("datei.info"), p.toAbsolutePath().normalize() + "\n");
        // erst daneben schreiben, dann tauschen: eine alte Version geht bei einem Fehler nicht verloren
        Path neu = Files.createTempFile(o, "neu", ".tmp");
        try {
            Files.writeString(neu, text);
            Files.move(neu, alt != null ? alt.ablage() : o.resolve(dateiname(alias)), StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(neu);
        }
    }

    // ================================================================ Befehle
    /** Datei des aktiven Tabs, sonst null mit Meldung */
    private Doc datei() {
        Doc d = ed.d();
        if (d.pfad != null && d.term == null) return d;
        ed.fehler("Versionen gibt es nur fuer Dateien (erst speichern)");
        return null;
    }

    private void speichern() {
        Doc d = datei();
        if (d == null) return;
        ed.popupFrage("Version von " + d.pfad.getFileName() + " speichern - Alias:", "", a -> speichernAls(d, a.strip()));
    }

    private void speichernAls(Doc d, String alias) {
        if (alias.isEmpty()) {
            ed.meldung = "abgebrochen (kein Alias)";
            return;
        }
        if (dateiname(alias).length() > 200) {
            ed.fehler("Alias ist zu lang");
            return;
        }
        try {
            Version alt = null;
            // ohne Gross/Klein: auf Mac und Windows waere es dieselbe Datei
            for (Version v : liste(d.pfad)) if (v.alias().equalsIgnoreCase(alias)) alt = v;
            if (alt == null) {
                schreiben(d, alias, null);
                return;
            }
            Version a = alt;
            ed.wz.auswahlTasten("Version \"" + a.alias() + "\" vom " + zeit(a) + " gibt es schon", List.of("[u] ueberschreiben", "[n] nicht speichern"), w -> {
                if (w.startsWith("[u]")) schreiben(d, a.alias(), a);
                else ed.meldung = "nicht gespeichert";
            });
        } catch (IOException | RuntimeException e) {
            ed.fehler("Versionen nicht lesbar: " + e);
        }
    }

    private void schreiben(Doc d, String alias, Version alt) {
        try {
            ablegen(d.pfad, alias, alt, d.t.toString());
            ed.meldung = "Version gespeichert: " + d.pfad.getFileName() + " als \"" + alias + "\"";
        } catch (IOException | RuntimeException e) {
            ed.fehler("Version nicht gespeichert: " + e);
        }
    }

    private static String zeit(Version v) {
        return ZEIT.format(LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(v.zeit()), ZoneId.systemDefault()));
    }

    /** Liste der Versionen der aktuellen Datei, die gewaehlte geht an aktion */
    private void waehlen(String was, Consumer<Version> aktion) {
        Doc d = datei();
        if (d == null) return;
        try {
            List<Version> l = liste(d.pfad);
            if (l.isEmpty()) {
                ed.meldung = "keine Versionen von " + d.pfad.getFileName() + " (Leertaste v s speichert eine)";
                return;
            }
            int b = 0;
            for (Version v : l) b = Math.max(b, v.alias().length());
            String jetzt = d.t.toString();
            Map<String, Version> m = new LinkedHashMap<>();
            for (Version v : l) {
                boolean gleich = Files.readString(v.ablage()).equals(jetzt);
                m.put(v.alias() + " ".repeat(b - v.alias().length()) + "   " + zeit(v) + (gleich ? "   = aktueller Inhalt" : ""), v);
            }
            ed.wz.auswahl(d.pfad.getFileName() + ": " + was, new ArrayList<>(m.keySet()), null, w -> aktion.accept(m.get(w)));
        } catch (IOException | RuntimeException e) {
            ed.fehler("Versionen nicht lesbar: " + e);
        }
    }

    private void einsetzen(Version v) {
        Doc d = ed.d();
        if (d.nurLesen) {
            ed.meldung = d.name() + " ist schreibgeschuetzt";
            return;
        }
        try {
            String s = Files.readString(v.ablage());
            if (s.contentEquals(d.t)) {
                ed.meldung = "\"" + v.alias() + "\" ist schon der aktuelle Inhalt";
                return;
            }
            int z = d.zeileVon(d.cursor), sp = d.spalte(d.cursor);
            d.merken();
            d.setText(s);
            z = Math.min(z, d.zeilen() - 1);
            d.cursor = Math.min(d.ende(z), d.anf(z) + sp);
            d.spalteMerk = -1;
            ed.meldung = "eingesetzt: \"" + v.alias() + "\" (u macht es rueckgaengig, Strg+S speichert die Datei)";
        } catch (IOException | RuntimeException e) {
            ed.fehler("Version nicht lesbar: " + e);
        }
    }

    private void loeschen(Version v) {
        ed.wz.auswahlTasten("Version \"" + v.alias() + "\" vom " + zeit(v) + " endgueltig loeschen?", List.of("[n] behalten", "[l] loeschen"), w -> {
            if (!w.startsWith("[l]")) return;
            try {
                Files.deleteIfExists(v.ablage());
                ed.meldung = "Version geloescht: \"" + v.alias() + "\"";
            } catch (IOException e) {
                ed.fehler("Version nicht geloescht: " + e);
            }
        });
    }

    void befehle(Map<String, Editor.Cmd> c) {
        /** @binding Versionen: Inhalt der Datei unter einem Alias ablegen (ausserhalb von Projekt und Git) */
        c.put("versionSave", a -> {
            if (a.isBlank()) speichern();
            else {
                Doc d = datei();
                if (d != null) speichernAls(d, a.strip());
            }
        });
        /** @binding Versionen: Aliase der Datei auflisten, ENTER setzt den Inhalt ein */
        c.put("versionLoad", a -> waehlen("Version einsetzen", this::einsetzen));
        /** @binding Versionen: eine Version der Datei loeschen */
        c.put("versionDelete", a -> waehlen("Version loeschen", this::loeschen));
    }
}
