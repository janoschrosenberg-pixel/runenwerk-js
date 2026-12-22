# RUNENWERK JS

Editor für TypeScript, React, Java und SQL in Java – nach dem Vorbild des RUNENWERK-Editors:
gleiche Keymap (`mode … extends …`, Tastenfolgen, `ANY`, Layouts), gleiche Befehlsnamen,
Mapping-Funktionen, Terminal, Dateimanager im Norton-Commander-Stil. Alles wird auf der CPU
in einen eigenen Bildpuffer gemalt (eigene Glyphen-Blits); Java zeigt nur das fertige Bild.
Keine Abhängigkeiten außer einem JDK ab 17.

```bash
sh build.sh                 # Windows: build.bat (laedt beim ersten Mal jdtls nach vendor/ und packt ihn in die Jar)
java -jar runenjs.jar       # oder run.sh / run.bat
```

## Konfiguration: `config.txt` neben der Jar

Beim ersten Start legt der Editor neben `runenjs.jar` an (ist der Ordner nicht beschreibbar: `~/.runenjs`):

- `config.txt` – **alles**: Arbeitsbereiche, Ausnahmen für den Index, Language Server, Formatierer,
  Datenbank-Treiber und -Konten, Schrift, F9/F10. Jede Einstellung ist dort kommentiert; `:reload` liest sie neu.
- `keymap.config` – Tastenbelegung. Die Vorgabe steckt in der Jar, diese Datei ergänzt und überschreibt sie
  (neue Tasten aus einer neuen Jar kommen so automatisch dazu).
  Menüs mit Untermenüs (in der Statuszeile, bleiben offen bis zu einem Befehl oder ESC):
  ```
  mode normal {
    menu SPACE g = Git {
      s = gitStatus        # Status          (Text hinter # steht im Menü)
      menu b = Branch {                     (Untermenü: SPACE g b ...)
        t = gitBranch ts   # TypeScript
      }
    }
  }
  ```
  Eine einfache Belegung auf einer Menü-Folge (z. B. `SPACE g b = …` aus einer alten Kopie) gilt nicht; der Editor meldet sie.
- `mapping/*.map` – eigene Befehle als Folge von Editor-Befehlen.
- `start.log`, `jdtls-daten/`, `jdtls-config/` – Log und Arbeitsdaten des Java Language Servers.

## Zwei Arbeitsbereiche

`ts.workspace` (TypeScript/React) und `java.workspace` (Java) in `config.txt`. Beide werden indiziert,
Strg+P sucht Dateinamen und Inhalt in beiden (`frontend/…`, `backend/…`). Ausnahmen: `ts.ignore` und
`java.ignore` – `node_modules` gilt für jeden Ordner dieses Namens, `/build` nur direkt im Arbeitsbereich.
Fehlt `ts.workspace`, fragt der Editor beim Start; `:workdir PFAD` und `:javaWorkdir PFAD` setzen sie und
tragen sie in `config.txt` ein. Die Hervorhebung richtet sich nach der Datei (`.ts/.tsx/.js/.jsx`, `.java`, `.sql`).

## Language Server

- **TypeScript**: `npm install -g typescript typescript-language-server` (`node_modules/.bin` geht vor).
- **Java**: Eclipse jdtls ist **in `runenjs.jar` eingebaut** (deshalb ist sie ca. 50 MB groß) und wird beim ersten Start
  daneben nach `jdtls-eingebaut/` entpackt – nichts zu installieren. jdtls braucht Java 21+: der Editor nimmt das Java,
  mit dem er läuft, wenn es 21+ ist, sonst sucht er ein JDK 21+ (JAVA_HOME, übliche Ordner) oder nimmt `java.lsp.java`.
  Maven- und Gradle-Projekte werden importiert. **Lombok** ist eingebaut (jdtls läuft mit `-javaagent:lombok.jar`), daher
  keine falschen Fehler bei `@Getter`, `@Data`, `@Builder`, `@Slf4j` …; eigene Version mit `java.lombok`.

**Aussehen** (`look` in config.txt): Vorgabe ist `hacker`, im Stil der Überwachungsmonitore aus den Hackerfilmen der 90er
(Staatsfeind Nr. 1):

- Farben: Nachtblau mit Cyan, Warnungen bernstein und rot, schlichter Hintergrund
- Kopfleiste: Kennung `RUNENWERK//JS`, nummerierte Tabs `[1] …`, Uhr, Lineal darunter
- Textbereich: Eckwinkel um den Text, Zeilennummern mit Nullen (`0042`), Bildlauf-Anzeige rechts mit Prozent
- Statuszeile: `LN 0042 COL 012`
- Fenster: Eckwinkel in Bernstein
- Blinkender Cursor (`cursor.blink = off` schaltet das ab)

**Gehaltene Tasten** (`j`, Pfeile) laufen ohne Nachziehen:
- Der Editor zeichnet erst, wenn keine Tasten mehr warten, und lässt zwischen zwei Bildern Zeit für die Eingabe.
- Die Eingabemethoden des Systems sind aus (`tasten.eingabemethode = off`). Sonst fragt macOS bei jeder Taste synchron
  nach, und Tastenwiederholungen stauen sich, solange ein Bild entsteht.
- Umlaute, tote Tasten und Option-/AltGr-Zeichen gehen trotzdem. Wer das Akzent-Popup beim Halten oder eine asiatische
  Eingabe braucht, setzt `tasten.eingabemethode = on`.

**Ausgaben farbig** (Terminal-Tabs, `.log`-Dateien):
- Maven: `[INFO]` blau, `[WARNING]` gelb, `[ERROR]` rot; Abschnitte (`--- plugin:goal`, `Building`) lila; BUILD SUCCESS grün,
  BUILD FAILURE rot; Downloads und Trennlinien gedimmt; `Tests run:` grün ohne Fehler, sonst rot.
- Logzeilen (Spring Boot, logback, log4j): Zeit, PID und Logger gedimmt, Level farbig, die Meldung bei WARN gelb und bei
  ERROR rot.
- Stacktraces: die Exception und `Caused by:` rot; Zeilen aus dem eigenen Code hell mit `Datei:Zeile` hervorgehoben;
  JDK, Spring, Bibliotheken und `node_modules` gedimmt.
- npm, tsc, javac: Fehler rot, Warnungen gelb, `Datei:Zeile` hervorgehoben.

`look = gruen` bringt die frühere Phosphor-Optik zurück.

**Hervorhebung** (Java, TypeScript/JSX, SQL, YAML, Diffs), `syntax.farben`:

- `auto` (Vorgabe) nimmt die Farben passend zum Look.
- `hacker`: Text weiß-cyan, Schlüsselwörter cyan, Kontrollfluss (`if`, `return`, `for`) pink, Typen aquamarin,
  Funktionen weiß, Texte phosphorgrün, Zahlen bernstein, `true`/`null`/`this` orange; Kommentare und Satzzeichen
  zurückgenommen.
- `neon`: Deklarationen violett, Typen cyan, Funktionen grün, Texte gelb.
- `gruen`: die Phosphor-Optik.

**Bildlauf**: Mausrad und Trackpad rollen die Ansicht, der Cursor wandert mit, sobald er sonst aus dem Bild liefe.
Eine Raste sind 3 Zeilen, das Trackpad rollt anteilig.

Definition (`gd`), Implementierung (`gi`), Hover (`K`), Vervollständigung, Referenzen (`gr`), Umbenennen (`F2`), Fehler (`]d`/`[d`)
gehen in beiden Sprachen. **Von Methode zu Methode**: `Strg+J` / `Strg+K` (oder `]m` / `[m`), mit Zähler.
**Call Hierarchy**: `Leertaste c c` (oder `gh`) zeigt alle Stellen, die die Methode/Funktion unter dem Cursor aufrufen,
als Liste; tippen filtert, ENTER springt hin.

**Methode extrahieren**: Codeblock markieren (`v` oder `V`), `Leertaste c m`, Namen eintippen – der Block wird eine
neue Methode (Java) bzw. Funktion (TypeScript), an seiner Stelle steht der Aufruf; Parameter und Rückgabewert
bestimmt der Language Server. Bietet er mehrere Ziele an (TypeScript: Modul, innere Funktion, Methode der Klasse),
wählt man aus einer Liste; leerer Name behält seinen Vorschlag.
**Auto-Import**: `Leertaste c i` importiert alles, was in der Datei fehlt (Fehler „cannot be resolved“ bzw. „Cannot
find name“). Gibt es nur einen Kandidaten, wird er genommen; bei mehreren (z. B. `List`: `java.util`, `java.awt` …)
wählt man aus einer Liste (Java: `java.util` oben, interne JDK-Pakete unten), „nicht importieren“ überspringt.
**Alle Aktionen an der Stelle** (Quickfixes, Importe, Refactorings des Servers): `Alt+ENTER`, auch mit Auswahl.

## Debugger (Java und JS/TS, gleiche Bedienung)

| Taste | |
|---|---|
| Leertaste d b | Haltepunkt an/aus (roter Punkt im Rand) |
| Leertaste d d | starten: in Java-Dateien Spring Boot im Debug-Modus (Profil `spring.profile`) und anhängen; in JS/TS-Dateien die aktuelle Datei mit Node (`debug.ts.type = chrome` für die App im Browser) |
| Leertaste d a | an Laufendes anhängen: Java auf `debug.java.port` (5005), Node auf 9229 |
| F3 / F8 / F7 / Shift+F8 | weiter / Schritt drüber / hinein / heraus (auch Leertaste d c / d n / d i / d o) |
| Leertaste d x | stoppen (Java: nur trennen, die Anwendung läuft weiter) |
| Leertaste d p | ins Debug-Panel: links Aufrufstapel, rechts Variablen; `j`/`k`, TAB, ENTER klappt auf bzw. wählt den Frame, `y` kopiert, ESC zurück |
| Leertaste d s | zurück in den Debug-Modus (nach ESC) |

**Debug-Modus:** Hält der Debugger an (Haltepunkt, Schritt), öffnet der Editor die Datei als Tab (falls noch nicht offen),
springt in die Zeile und wechselt in den Mode `DEBUG`. Die Statuszeile zeigt dann alle Tasten:

| Taste | im Code (`DEBUG`) |
|---|---|
| `n` / `i` / `o` | Schritt drüber / hinein / heraus (auch F8 / F7 / Shift+F8) |
| `c` | weiter bis zum nächsten Haltepunkt (auch F3) |
| `p` | Haltepunkt in der Cursorzeile an/aus |
| `x` | Debugger stoppen |
| `h j k l`, `w b`, `gg G`, `Strg+D` … | im Code umsehen (Text bleibt unverändert) |
| TAB / Shift+TAB | ins Variablen- bzw. Aufrufstapel-Fenster |
| ESC | Debug-Modus verlassen und Text bearbeiten, der Debugger bleibt stehen (`Leertaste d s` zurück) |

Im Variablen-Fenster (`DEBUG VARIABLEN`) wählt `j`/`k`, ENTER klappt Objekte und Listen auf bzw. zu und zeigt einfache
Werte vollständig in einem Kasten (`K` auch für Objekte), `y` kopiert den Wert. TAB wechselt weiter in den Aufrufstapel
(ENTER zeigt den Frame), noch einmal TAB zurück in den Code; ESC geht direkt in den Code. Schritte (`n i o c x`) gehen
auch aus den Fenstern.

Java nutzt JDI aus dem JDK (der Editor muss also mit einem JDK laufen, nicht nur mit einer JRE) und verbindet sich per
JDWP mit Java 21. JS/TS nutzt js-debug von Microsoft (Node und Chrome, Source Maps); beim ersten Start bietet der
Editor an, ihn herunterzuladen (`:installJsDebug`). TypeScript läuft mit Node 22.6+ direkt, sonst `debug.node.runtime = npx tsx`.

## Startkonfigurationen (wie in IntelliJ)

In `config.txt` mit denselben Feldern wie IntelliJs „Run > Edit Configurations > Application“, beliebig viele:

```
run.MeineApp.java      = C:/Program Files/Java/jdk-21     JRE (Ordner oder java.exe)
run.MeineApp.module    = mein-modul                       -cp: Maven-Modul (artifactId oder Ordner)
run.MeineApp.mainClass = de.firma.MeineApplication        Main class
run.MeineApp.args      = --spring.profiles.active=dev     Program arguments
run.MeineApp.vmArgs    = -Xmx1g                           VM options
run.MeineApp.workdir   = C:/projekte/backend              Working directory
run.MeineApp.env       = VAR=wert; VAR1=wert1             Environment variables
run.MeineApp.provided  = on                               Add dependencies with "provided" scope to classpath
run.MeineApp.mavenProfiles = dev                          Maven-Profile (-P), wie im Maven-Fenster angehakt
```

**Maven-Profile**: Ohne Angabe nimmt der Editor die Profile, die im Maven-Fenster von IntelliJ angehakt sind
(`.idea/workspace.xml`), sonst `maven.profiles` in `config.txt` (`!x` schaltet eines ab). Sie gelten für den Klassenpfad
und für den Java Language Server. Fehlt beim Start z. B. Tomcat („no ServletWebServerFactory“), liegt es meist an einem
Maven-Profil, das den Webserver nur dort einbindet. Maven-Profile sind etwas anderes als Spring-Profile.
Vor dem Bauen steht im Terminal-Tab, welche Maven-Profile gelten und woher sie kommen; steht dort „keine“, obwohl in
IntelliJ eines angehakt ist, hilft `maven.profiles = dev` in `config.txt`.

**Start ohne Bauen**: Den Klassenpfad holt Maven nur beim ersten Start und nach einer Änderung an einer `pom.xml` oder
den Profilen. Danach startet `java` sofort; die Klassen in `target/classes` hält der Java Language Server beim
Speichern aktuell, wie in IntelliJ. `Leertaste a b` baut einmalig neu, `java.run.build = always` jedes Mal.

**Stoppen**: `Leertaste a x` (oder `Strg+C` im Terminal-Tab). Läuft die Anwendung nach 5 s noch, wird sie hart beendet.

`Leertaste a a` startet, `Leertaste a d` startet im Debug-Modus und hängt den Debugger an, `Leertaste a b` baut vorher neu, `Leertaste a x` stoppt (bei
mehreren Konfigurationen erst eine Auswahl, die zuletzt benutzte oben). Im Terminal-Tab sieht man beide Schritte: Maven
kompiliert das Modul samt Nachbarmodulen (`-pl modul -am`) und schreibt den Klassenpfad, wobei Nachbarmodule wie in
IntelliJ als `target/classes` eingehen (nichts wird nach `~/.m2` installiert); dann startet `java` die Main-Klasse.

`args` wird unverändert übergeben, genau wie in IntelliJ. Achtung: Spring wertet nur `--spring.profiles.active=dev`
aus; ohne die beiden Striche ist kein Profil aktiv. Der automatische Start (ohne Startkonfiguration) setzt dagegen immer
das Profil aus `spring.profile`. Fehlt in einem der beiden Fälle eine Bean, liegt es meist an diesem Profilunterschied.

## Spring Boot

`Leertaste a a` startet die Anwendung im Java-Arbeitsbereich mit dem Profil aus `spring.profile` (Vorgabe `dev`),
`Leertaste a p` mit einem gewählten Profil (aus `spring.profiles` und `application-*.yml`), `Leertaste a d` im Debug-Modus
mit angehängtem Debugger, `Leertaste a x` stoppt sie. Gestartet wird über `mvnw`/`mvn spring-boot:run` oder
`gradlew bootRun`. Der Editor sucht die Klasse mit `@SpringBootApplication` und startet im Modul, in dem sie liegt
(bei mehreren Modulen werden die abhängigen vorher gebaut, bei mehreren Anwendungen fragt er); fest einstellen mit
`spring.module` und `spring.mainClass`, ganz eigener Befehl mit `spring.run` (`{profile}`). Gestartet wird in einem eigenen
Terminal-Tab („spring dev“): Der Befehl steht sichtbar darin, die Ausgabe läuft mit, Strg+C oder Leertaste a x stoppt.

## OpenAPI

**Erzeugte Quellen**: Steht in einer `pom.xml` das `openapi-generator-maven-plugin` (oder `swagger-codegen-maven-plugin`),
liest der Editor daraus Spezifikation (`inputSpec`), `output` und `sourceFolder` (auch aus `configOptions`,
`pluginManagement` und Eltern-pom, `${...}` aus `properties`). Der Ordner mit den erzeugten DTOs und Interfaces kommt in
den Index (Dateisuche, Volltextsuche), obwohl `target` sonst ausgenommen ist, und zu jdtls:

- jdtls bekommt ein Lifecycle-Mapping, damit m2e die Generatoren beim Import ausführt – auch ältere Plugin-Versionen,
  die das nicht selbst mitbringen.
- Fehlen die Quellen, erzeugt der Editor sie mit `mvn generate-sources` (Maven-Profile wie beim Start) und lässt jdtls die
  `pom.xml` neu einlesen; ebenso nach dem **Speichern der Spezifikation** (`openapi.generate = off` schaltet das ab).
  `Leertaste a g` erzeugt von Hand neu.
- Schaltet die `pom.xml` den Generator für Eclipse ab (`org.eclipse.m2e:lifecycle-mapping` mit `<ignore/>`), kennt jdtls
  den Ordner nicht; der Editor trägt ihn dann in die `.classpath` des Moduls ein (m2e behält solche Einträge,
  `openapi.classpath = off` meldet es nur).

Die Konsole (`:`) zeigt beim Start, welche Generatoren gefunden wurden und wohin sie schreiben.

**OpenAPI-Ansicht**: Eine YAML-Datei mit `openapi:` oder `swagger:` öffnet sich in einer eigenen Ansicht (OpenAPI 3 und
Swagger 2; `openapi.view = off` öffnet sie normal). Links ein Baum: Info, Server, Pfade mit ihren Operationen (farbig nach
Methode, mit `operationId` und `summary`), Parametern, Request-Body und Antworten, Schemas mit Feldern (`*` = Pflicht,
`-> X` = `$ref`, „unbenutzt“/„3x benutzt“), die übrigen Komponenten, Tags und die gefundenen Probleme. Rechts der
YAML-Text des gewählten Knotens. **`Leertaste o y`** (in der Ansicht `Leertaste y`) wechselt jederzeit zwischen Ansicht und normalem Puffer (gleiche Datei,
gleicher Undo-Verlauf); `ENTER` bearbeitet den gewählten Knoten im Puffer.

| Taste | |
|---|---|
| `j`/`k`, `gg`/`G`, `Strg+D`/`Strg+U` | wählen |
| `l`/`h`, `TAB` | auf-/zuklappen |
| `a` | anlegen, je nach Auswahl: Pfad (mit Methode, `operationId`, Pfadparametern, Antwort), Operation, Parameter, Antwort, Request-Body, Schema, Feld (Typ, Verweis auf ein Schema oder Liste davon, Pflichtfeld), Tag, Server |
| `r` | umbenennen: Schema (mit allen `$ref` der Datei), Pfad, Feld (auch in `required`), `operationId`, Parameter, Tag |
| `d d` | löschen (ein Feld auch aus `required`) |
| `J`/`K` | unter den Geschwistern verschieben |
| `f` | dem `$ref` folgen (auch in andere Dateien) |
| `U` | wo wird das Schema benutzt? |
| `p` | nächstes Problem |
| `/` | Baum filtern (`ESC` hebt den Filter auf) |
| `u`, `Strg+R` | rückgängig, wiederholen |
| `c` | Quellen neu erzeugen (wie `Leertaste a g`) |
| `ENTER`, `e`, `q` | in den Puffer, Cursor auf dem Knoten |

Die Änderungen gehen in den Text selbst: Kommentare, Formatierung und Einrückung bleiben, jede Aktion ist ein Undo-Schritt.
**Geprüft** wird bei jeder Änderung, auch im normalen Puffer (dort als Fehler/Warnung wie vom Language Server, `]d` springt):
`$ref` ins Leere, nicht deklarierte oder überzählige Pfadparameter, doppelte `operationId`, Operation ohne `responses`,
Pflichtfeld ohne Eintrag in `properties`, doppelte Schlüssel, fehlendes `info.title`/`info.version`. Im Puffer folgt `gd`
dem `$ref` der Zeile, `gr` auf dem Namen eines Schemas listet seine Verwendungen.

## Git

Oben rechts stehen Repo und Branch beider Arbeitsbereiche. Alle Befehle gelten für das Repo der aktuellen Datei `Leertaste g` öffnet das Git-Menü in der Statuszeile (Taste → Funktion); es bleibt offen, bis ein Befehl
läuft oder ESC kommt, BACKSPACE geht aus einem Untermenü (`b` Branch, `r` Pull Requests) eine Ebene höher:

| Taste | |
|---|---|
| Leertaste g b b | Branch wechseln: Liste, zuletzt benutzte Branches oben (aus dem Reflog), tippen filtert; ein neuer Name bietet „+ neuen Branch erstellen“ an (`git switch -c`); `g b t` / `g b j` für TS- bzw. Java-Repo |
| Leertaste g p / g P | pull / push (push legt bei neuen Branches den Upstream an) |
| Leertaste g c | commit: Fenster für die Nachricht; ist nichts vorgemerkt, wird alles committet |
| Leertaste g d | Datei mit einem Commit vergleichen: Liste aus dem Verlauf der Datei (auch über Umbenennungen), tippen filtert, Branch/Tag/Commit eintippen geht auch; verglichen wird der Text im Editor, auch ungespeichert |
| Leertaste g D | Datei mit HEAD vergleichen |
| Leertaste g r r / g r n | Pull Requests im SCM-Manager: Liste bzw. neuer Pull Request (siehe unten) |
| Leertaste g s | status unten: `j`/`k`, ENTER öffnet, `d` Diff gegen HEAD, `s` vormerken, `u` zurücknehmen, `x` verwerfen (gestaged und nicht gestaged, mit Rückfrage; neue Dateien werden gelöscht), `c` commit, `m` Merge-Editor, `M` Branch mergen, ESC schließt |
| Leertaste g R | reset --hard (nur nach Eintippen von `ja`) |
| Leertaste g m | Merge-Editor für Konflikte |
| Leertaste g M | Branch mergen: Branch wählen, `git merge`; bei Konflikten fragt ein Dialog pro Datei: `a` aktuelle Datei behalten, `i` ankommende übernehmen (beides löst den Konflikt und merkt die Datei vor, auf einer Seite gelöschte Dateien werden entfernt), `k` Konflikt bestehen lassen. Bleibt kein Konflikt übrig, wird der Merge committet; sonst löst der Merge-Editor den Rest, ein neues Leertaste g M fragt die offenen Dateien erneut ab |
| Leertaste g B | git blame an/aus: links neben den Zeilennummern Commit, Autor und Datum, unten die Commit-Nachricht der aktuellen Zeile; neue Zeilen erscheinen als „nicht committet“ |

**Merge-Editor** nach dem Vorbild von Emacs Ediff: oben **A** (deine Seite) und **B** (ihre Seite), unten **C**, das
Ergebnis (die Datei). `n`/`p` nächster/voriger Konflikt, TAB nächster offener, `a`/`b` A bzw. B übernehmen, `+` beide
(A dann B), `*` beide (B dann A), `r` Konfliktmarken zurück, `j`/`k` blättern, `e` C von Hand bearbeiten (Leertaste g m
kommt zurück), `q` fertig: speichert und merkt die Datei vor (`git add`), danach Leertaste g c.

**Diff-Ansicht** (Leertaste g d, g D, `d` im git status): nebeneinander wie beim Pull Request, links vorher (der
Commit), rechts nachher (der Text im Editor, auch ungespeichert), Zeile für Zeile ausgerichtet, ähnliche Zeilen
gegenübergestellt und die geänderten Wörter markiert. Die Übersicht zeigt den Commit (Hash, Datum, Autor, Nachricht).
ENTER springt an die Zeile in der Datei, `n`/`p` nächste/vorige Änderung, `r` vergleicht neu (nach Änderungen im
Editor), `w` Umbruch, `t` als Text (unified diff im Puffer, dort `]c` / `[c` Abschnitte), `q` schließt; alle Tasten
stehen in der Statuszeile. `diff.view = text` in config.txt zeigt gleich den Text.

### Pull Requests (SCM-Manager)

In `config.txt`: `scm.url` (z. B. `https://scm.firma.de/scm`) und `scm.apikey` (API-Schlüssel aus dem Profil im
SCM-Manager). Das Repo ist das der aktuellen Datei (Java- oder TypeScript-Projekt), sein Name kommt aus der Remote-URL (`…/repo/NAMESPACE/NAME`, sonst die letzten zwei Teile der URL); passt das nicht, `scm.repo.ORDNER = NAMESPACE/NAME` (ORDNER = Name des Repo-Ordners), `scm.repo` gilt nur für Repos ohne erkennbare URL. Angemeldet
wird mit Basic (Benutzer aus dem Schlüssel bzw. `scm.user`, Schlüssel als Passwort); `scm.auth = bearer` schickt ihn als
Bearer-Token.

- **Leertaste g r n** – neuer Pull Request: Quell-Branch (der aktuelle ist vorgewählt, wenn er gepusht ist; sonst steht
  es dabei), Ziel-Branch (der Standard-Branch vorgewählt), Titel (Vorschlag: letzter Commit), Beschreibung, dann Reviewer
  nacheinander aus der Liste aller Benutzer (nach Namen sortiert, tippen filtert), „fertig“ erstellt ihn. Die Liste
  kommt aus der Benutzerverwaltung des SCM-Managers; fehlt dafür das Recht, sammelt der Editor die Benutzer aus der
  Vervollständigung und aus Autoren und Reviewern der Pull Requests im Repo – tippen sucht dann weitere.
- **Leertaste g r r** – alle Pull Requests unten wie git status: `#`, Status, Quelle -> Ziel, Titel, Autor, Freigaben,
  offene Aufgaben. `j`/`k`, `s` Filter (offen, meine, zum Review, alle), `g` neu laden, `a` freigeben, `x` Freigabe
  zurücknehmen, `m` mergen, `R` ablehnen, `e` Reviewer, `n` neu, `w` im Browser, `y` Adresse in die Zwischenablage, TAB in den Text (Liste bleibt), ESC schließt.
- **ENTER** öffnet den Pull Request **nebeneinander**: links die Dateien (Status A/M/D/R, `+`/`-`, Zahl der Kommentare),
  vorne die **Übersicht** mit Beschreibung, Reviewern, Aufgaben und allen allgemeinen Kommentaren samt Antworten. In einer
  Datei steht links „vorher“ (Ziel-Branch), rechts „nachher“ (Quell-Branch), Zeile für Zeile ausgerichtet: entfernte
  Zeilen rot, neue grün, in geänderten Zeilen sind die geänderten Wörter kräftiger markiert, die Syntax ist gefärbt, lange
  Zeilen brechen um (`..` am Rand, `w` schaltet ab). Kommentare zu einer Zeile – auch die Befunde, die **Teamscale** als
  Zeilenkommentare schreibt – stehen als Kasten direkt darunter; **ENTER auf einem Kommentar springt an seine Codestelle**
  (bei Kommentaren ohne Zeilenbezug an eine im Text genannte, etwa `src/X.java:42`), ENTER auf einer Codezeile öffnet die
  Datei dort. `Leertaste g r r`, ENTER kommt an dieselbe Stelle zurück.

  Alle Tasten stehen **unten in der Statuszeile** (bei wenig Platz kürzer, die wichtigsten zuerst):

  | Taste | |
  |---|---|
  | `a` / `x` | freigeben / Freigabe zurücknehmen |
  | `m` | mergen: Strategie wählen (**Squash vorgewählt**, `scm.merge.strategy` ändert die Vorgabe), Commit-Nachricht (Vorschlag vom SCM-Manager), dann **Quell-Branch löschen** (vorgewählt, `scm.merge.deleteBranch = false` dreht es um) |
  | `R` | ablehnen, mit Begründung |
  | `c` | Kommentar schreiben: auf einer Codezeile zu dieser Zeile, sonst zum Pull Request (`\n` = neue Zeile) |
  | `C` | auf den Kommentar unter dem Cursor antworten |
  | `e` | Reviewer ändern: Liste aller Benutzer, ENTER wählt an/ab, tippen filtert/sucht, „übernehmen“ speichert |
  | `u` | Datei zurücksetzen: die gewählte Datei bekommt den Stand des Ziel-Branchs (gibt es sie dort nicht, wird sie gelöscht) und wird auf dem lokalen Quell-Branch committet – nur wenn der Quell-Branch ausgecheckt ist und die Datei lokal denselben Stand hat wie im Pull Request; danach Leertaste g P zum Pushen |
  | `j`/`k`, `Strg+D`/`Strg+U`, `gg`/`G` | bewegen |
  | `TAB` / `Shift+TAB` | nächstes/voriges Fenster: Dateiliste, vorher (links), nachher (rechts); das aktive ist hell markiert. In der Dateiliste wählen `j`/`k` die Datei, ENTER springt hinein |
  | `]f` / `[f`, `0` | nächste/vorige Datei, Übersicht |
  | `v`, `Strg+C Ziffer`, `y` | Zeilen auswählen (`j`/`k` erweitern, ESC hebt auf), dann in eine Speicherbank bzw. mit `y` in die Zwischenablage kopieren. Ohne Auswahl wird die Zeile unter dem Cursor kopiert. Vorher kopiert die alten Zeilen, nachher die neuen; in der Dateiliste den Pfad, auf einem Kommentar dessen Text. Gilt auch beim Vergleich mit einem Commit (Leertaste g d) |
  | `n` / `p` | nächste/vorige Änderung (auch über Dateien) |
  | `]k` / `[k` | nächster/voriger Kommentar |
  | `r`, `o`, `q` | neu laden, im Browser, zurück zur Liste |
  | `Y` | Adresse des Pull Requests in die Zwischenablage (`y` kopiert die gewählten Zeilen) |

## Terminal

`Leertaste o t` öffnet ein Terminal als eigenen Tab (beliebig viele). Im Normal-Mode ist die Ausgabe ein normaler Text
(markieren, kopieren, suchen); `i` springt in die Eingabezeile unten, ENTER führt aus, ↑/↓ oder Strg+K/J durch den
Verlauf, Strg+H/L bewegen in der Zeile, Strg+C bricht den laufenden Befehl ab, ESC zurück in den Text. Es läuft eine
Shell (Windows `cmd.exe`, sonst die Login-Shell), `cd` und Variablen bleiben erhalten. Ohne Pseudo-Terminal laufen
Zeilenprogramme (`npm test`, `git log`, `mvn …`), aber keine Vollbildprogramme wie `vim` oder `top`.

**TAB vervollständigt** das Wort am Cursor:

- **Befehle** aus dem PATH und Shell-Befehle wie `cd` oder `export`
- **Pfade** relativ zum aktuellen Ordner der Shell, auch `~/`
  - Leerzeichen werden mit `\` geschützt, angefangene Anführungszeichen bleiben
  - versteckte Dateien erscheinen nur, wenn das Wort mit `.` beginnt
  - `cd` schlägt nur Ordner vor
- **git**: Unterbefehle und Aliase, Branches und Tags (`checkout`, `switch`, `merge`, `rebase`, `log`, `diff`, …), Remotes bei `push`/`pull`
- **npm/pnpm/yarn**: Skripte aus `package.json` (`npm run …`), im Vorschlag steht der Befehl des Skripts
- **mvn**: Phasen und gängige Goals, Profile aus `pom.xml` (`-P…`, auch mit Kommas)

Ein Treffer wird gleich eingesetzt. Bei mehreren setzt TAB den gemeinsamen Anfang ein und öffnet eine Liste über der
Eingabezeile:

- TAB, ↓ oder Strg+N/J gehen weiter; Shift+TAB, ↑ oder Strg+P/K zurück
- ENTER übernimmt den gewählten Eintrag, ESC schließt die Liste
- Weitertippen filtert die Liste; nach `/` zeigt sie den Inhalt dieses Ordners

Die Tasten der Liste stehen in `mode termcomplete` der `keymap.config`.

## Formatieren: `Leertaste c f`

- TypeScript/JavaScript mit **prettier** (`ts.format`, Vorgabe `prettier --stdin-filepath {file}`; installieren mit
  `npm install -D prettier` im Projekt).
- Java mit einem **Eclipse-Formatter-Profil** (`java.format.eclipse = formatter.xml`, optional `java.format.profile`) über
  jdtls – oder mit einem **IntelliJ-Code-Style**, ohne dass IntelliJ installiert sein muss: `java.format.intellij =
  stil.xml` (Export aus IntelliJ: Settings › Code Style › Java › Zahnrad › Export › „IntelliJ IDEA code style XML“). Ohne
  Angabe nimmt der Editor den Projektstil aus `.idea/codeStyles/Project.xml`, wenn das Projekt einen eigenen hat. Der
  Editor übersetzt den Stil in ein Profil für den eingebauten Formatter (`jdtls-format-intellij.xml` neben der Jar):
  Einrückung, Tabs, Zeilenlänge, Klammerstil, Umbrüche (wrap/chop/align), Leerzeilen, Annotationen, Leerzeichen,
  `@formatter:off`. Was der Eclipse-Formatter anders macht als IntelliJ, arbeitet der Editor danach nach: von Hand
  umbrochene Zeilen bleiben umbrochen, Javadoc wie bei IntelliJ (Einzeiler aufklappen, `<p>` an Leerzeilen, Leerzeile
  vor den Tags, `@param`/`@throws` ausrichten, Umbruch am Rand mit „Wrap comments“), fehlende `{}` bei „Force braces“,
  Leerzeilen zwischen Import-Gruppen (ohne Umsortieren), einzeilige Blöcke und `switch`-Ausdrücke. Abgeglichen mit
  IntelliJ 2026.2: IntelliJs Standardstil und Stile mit Tabs oder im Google-Stil kommen gleich heraus. Unterschiede
  bleiben bei „umbrechen, wenn zu lang“ (IntelliJ trennt manchmal an anderer Stelle), bei bündig ausgerichteten
  Argumenten, in denen selbst umbrochen wird, und bei einem Zeilenkommentar, auf den eine Zeile mit `/* … */` folgt.
  Wer doch IntelliJs eigenen Formatter will: `java.format.intellij.cmd` = `format.bat`/`format.sh` (IntelliJ muss dann
  geschlossen sein).

## Datenbank (Oracle oder jeder JDBC-Treiber)

In `config.txt`: `db.driver = ojdbc11.jar` und beliebig viele Konten
`db.account.NAME = jdbc:oracle:thin:@//host:1521/SERVICE | BENUTZER | PASSWORT`. In einer `.sql`-Datei:

| Taste | |
|---|---|
| Leertaste s q | neue, leere SQL-Datei für schnelle Abfragen (Konto wie zuletzt) |
| Strg+Enter | Statement am Cursor ausführen; im Visual-Mode (`v`/`V` markieren) die Auswahl, auch mit F5 oder Leertaste s s; Leertaste s f die ganze Datei, Leertaste s k das Konto |
| F5 | ganze Datei ausführen |
| F6 | Konto für diese Datei wählen (steht unten rechts: `DB dev`) |
| F4 / Leertaste s o | in die Ergebnistabelle dieser Datei (jede SQL-Datei hat ihre eigene): `hjkl`, `y` Zelle, `Y` ganze Zeile kommagetrennt, `Strg+C r Ziffer` Zeile kommagetrennt in eine Speicherbank, `Strg+A` alles kopieren, ENTER Zelle ganz zeigen; ESC zurück in den Text (die Tabelle bleibt), `q` oder Leertaste s O schließt sie |
| K (oder k über der ersten Zeile) | Kopfzeile; ENTER öffnet das Menü der Spalte: enthält, ist gleich, größer/kleiner, beginnt mit, leer/nicht leer, sortieren, Filter entfernen (`f` direkt, `F` alle Filter weg) |
| Strg+Leertaste, `.` | SQL-Vervollständigung aus den Metadaten des Kontos (Tabellen, Views, Spalten, nach `alias.` die Spalten der Tabelle); Leertaste s m lädt sie neu |
| Leertaste s c / s r / s x | Commit / Rollback / Abbrechen (`db.autocommit = off` ist die Vorgabe) |
| Leertaste s b | **Beziehungen der Tabellen** als Grafik (siehe unten) |

Statements enden mit `;`, einer Zeile mit nur `/` oder einer Leerzeile; PL/SQL-Blöcke (`BEGIN`, `DECLARE`,
`CREATE PROCEDURE` …) enden mit `/`. `DBMS_OUTPUT` erscheint im Terminal. Passwörter stehen im Klartext in `config.txt`.

## Vim

Die Vorgabe-Keymap ist Vim, gebaut aus denselben Bausteinen wie alles andere (umbelegbar in `keymap.config`):

- **Zähler** vor allem: `3j`, `5x`, `2dw`, `d3w`, `3p`, `3ifoo<ESC>`, `10G`, `50%`
- **Bewegungen**: `h j k l w W b B e E ge gE 0 ^ $ _ + - gg G H M L f t F T ; , % { } n N` sowie `'a` und `` `a ``
- **Operatoren** (Mode `operator`): `d c y > < gu gU g~`, doppelt für ganze Zeilen (`dd cc yy >> guu`)
- **Textobjekte**: `iw aw iW aW i" a" i' a' i` a` i( a( ib i{ a{ iB i[ a[ i< a< it at ip ap am im af if`
- **Methode markieren**: `vam` waehlt die ganze Methode/Funktion um den Cursor (mit Javadoc, Kommentaren und Annotationen darueber), `vim` nur den Rumpf; nochmal `am` in der Auswahl nimmt die naechst aeussere Methode. Steht der Cursor im Kopf, in der Javadoc oder auf einer Annotation, gilt die Methode darunter. Geht auch mit Operatoren: `dam`, `yam`, `cim`, `>am`. Java, JavaScript und TypeScript (auch Pfeilfunktionen und Lambdas, wenn keine Methode drumherum liegt); `af`/`if` sind gleichwertig
- **Kurzformen**: `x X s S C D Y p P r R ~ J gJ Strg+A Strg+X`
- **Visual**: `v`, `V`, `Strg+V` (Block mit `I`, `A`, `$A`, `c`, `d`, `y`, `r`, `~`), `o`, `gv`, `p` ersetzt die Auswahl, `:` gibt `'<,'>`
- **Register** `"a`–`"z` (`"A` hängt an), `"0`, `"1`–`"9`, `"-`, `"_`, `"+`; `:reg`
- **Marken** `ma`, `'a`, `` `a ``, `''`, `'<` `'>`; `:marks`
- **Makros** `qa … q`, `@a`, `@@`, `3@a`; **Wiederholen** mit `.`
- **Suche** `/ ? n N * #`; `:noh`, ESC blendet die Markierung aus
- **Rollen** `Strg+D/U/F/B/E/Y`, `zz zt zb`
- **Ex** `:w :q :q! :wq :x :e DATEI :N :$`, `:s/a/b/g`, `:%s/…/…/gi`, `:'<,'>s/…`, `:5,10s/…` (Vim-Muster mit `\( \) \| \< \>`, Ersatz mit `& \1 \r`)
- **Insert-Mode**: `Strg+W` (Wort löschen), `Strg+U`, `Strg+T`/`Strg+D` (Einrückung), `Strg+H`, `Strg+C`/`Strg+[` wie ESC

## Tastaturlayouts: `Strg+G`

Der Editor hat ein eigenes Tastaturlayout, unabhängig vom Betriebssystem: Er rechnet jedes getippte Zeichen
über das Systemlayout auf die Taste zurück und belegt sie neu. Vorgabe ist **en_US**, auch wenn macOS oder
Windows auf Deutsch steht. `Strg+G` (Mac: `Cmd+G`) schaltet weiter: en_US → de_DE → prog. Das aktive Layout
steht farbig neben dem Mode in der Statuszeile (EN cyan, DE gelb, PROG pink). Befehl: `layout [NAME]`.

- **en_US**: US-Belegung (`[ ] { } ; ' \` ohne AltGr)
- **de_DE**: deutsche Belegung; ist das System nicht deutsch, kommen `[ ] { } | \ @ ~` wie gewohnt mit AltGr (Mac: Option)
- **prog**: Die Buchstabentasten tragen nur Ziffern und Sonderzeichen, alle anderen Tasten bleiben wie bei en_US.
  Links liegt ein Ziffernblock mit Klammern und `=` daneben (Shift wie auf der US-Zahlenreihe, aufgebaut wie die
  NUM-/SYM-Ebene von Miryoku). Rechts liegen die häufigsten Zeichen zum Programmieren und für Vim
  (`0 $ ( ) / - +`):

  ```
  Q W E R T      [{  7&  8*  9(  ]}        Y U I O P      !?  (<  )>  "'  &#
  A S D F G      ;:  4$  5%  6^  =+        H J K L        -_  0.  +*  /\
  Z X C V B      `~  1!  2@  3#  \|        N M            $%  |~
  ```

  Im prog-Layout zeigt der Hintergrund des Textes die ganze Tastatur mit ihrer Belegung (blass, unten im Bild):
  mittig das Zeichen ohne Shift, oben links das mit Shift, oben rechts die Aufschrift der Taste; die von prog
  umbelegten Tasten sind heller umrandet. Solange Shift gehalten wird, leuchten alle Tasten mit ihrem Shift-Zeichen
  groß in der Mitte (das ohne Shift klein oben links), daneben steht `SHIFT`; bei eingeschalteter Feststelltaste gilt
  das für die Buchstabentasten (`FESTSTELL`). `layout.prog.bild = off` in `config.txt` blendet sie aus.

`Strg`-Befehle bleiben in jedem Layout auf denselben Buchstaben. Bei prog gilt der Buchstabe von en_US.

In `keymap.config`:

```
set layouts en_US de_DE prog   # Reihenfolge für Strg+G, das erste gilt beim Start
set system auto                # Systemlayout: auto (Eingabequelle des Systems), de_DE oder en_US
layout custom extends de_DE {  # eigenes Layout: Zeichen ersetzen, dann in set layouts aufnehmen
  z = y
}
```

Ist die Eingabequelle des Systems weder deutsch noch englisch (und `set system auto`), übersetzt der Editor nichts.

## Kopieren und Einfügen: 10 Speicherbänke

`Strg+C Ziffer` kopiert, `Strg+V Ziffer` fügt ein (die Ziffer darf mit oder ohne gehaltenes Strg kommen).
Bank `1` ist die Systemzwischenablage. Löschen und Kopieren mit Vim-Befehlen (`dd`, `x`, `yy` …) überschreibt sie
nicht mehr; nur `Strg+C 1` und Vims Register `"+` (`"+yy`) schreiben hinein. Bank `0` ist Vims Standardregister, also
das zuletzt Gelöschte oder Kopierte (wie `p`); `2`–`9` sind eigene Ablagen im Editor. Das gilt überall:

| Wo | Strg+C Ziffer | Strg+V Ziffer |
|---|---|---|
| Normal-Mode | aktuelle Zeile | hinter dem Cursor (wie `p`) |
| Visual-Mode (auch Block) | Auswahl | ersetzt die Auswahl |
| Insert-Mode | aktuelle Zeile | am Cursor |
| Terminal-Eingabe, `:`-Zeile, Fenster (Commit-Nachricht, Arbeitsordner …) | Eingabe | in die Eingabe |
| Auswahlliste (Branch, Konto, Profil …) | gewählter Eintrag | in den Filter (z. B. neuer Branch-Name) |
| Dateimanager | Name der gewählten Datei (der volle Pfad zusätzlich in Bank 0), ohne Auswahl der Suchtext | ins Suchfeld |
| Ergebnistabelle | Zelle; auf der Kopfzeile die ganze Spalte; `Strg+C r Ziffer`: ganze Zeile kommagetrennt | – |
| Debug-Panel | Wert der Variable | – |

Umkopieren: `Strg+C b VON NACH` kopiert eine Bank in eine andere, z. B. `Strg+C b 0 5` legt den vollen Pfad aus
dem Dateimanager (Bank 0) in Ablage 5, `Strg+C b 3 1` bringt Ablage 3 in die Systemzwischenablage.

Ohne Ziffer bleibt alles wie gewohnt: `Strg+V j` ist weiter die Block-Auswahl (eindeutig auch mit `Strg+Shift+V`),
`Strg+C` beendet den Insert-Mode bzw. bricht im Terminal den Befehl ab (sofort bei der nächsten Taste, sonst nach 1 s).
In der Ergebnistabelle kopiert auch `y` auf der Kopfzeile die ganze Spalte.

In eigenen Belegungen steht `DIGIT` für eine Ziffer 0–9, die als letztes Argument an den Befehl geht
(`Ctrl-c DIGIT = bankCopy`).

## Übersicht aller Tasten: `bindings`

`:bindings` öffnet einen schreibgeschützten Tab mit allen Tastenbelegungen als Tabelle, je Mode: Taste, Befehl,
Beschreibung. `bindings normal` zeigt nur einen Mode, `bindings git` nur Zeilen mit dem Text; `q` schließt den Tab.
Am Ende stehen die Befehle ohne Taste (in der Befehlszeile aufrufbar).

- **Tasten** kommen direkt aus `keymap.config` und `sondertasten.config`, so wie der Editor sie gelesen hat. Was du
  gegenüber der Vorgabe geändert hast, ist mit `[eigene Belegung: …]` markiert.
- **Sondertasten**: Was früher fest im Programm stand (Maus, `Strg+[` als ESC, ESC am Hover-Fenster), steht jetzt in
  `sondertasten.config` (`mode immer` gilt vor jedem Mode, `mode info` solange das Hover-Fenster offen ist). Fehlt die
  Datei neben der Jar, legt der Editor sie beim Start an.
- **Beschreibungen** entstehen beim Bauen: `tools/BindingDoku.java` liest das Javadoc mit dem Tag `@binding`, das über
  jeder Befehlsregistrierung steht, und `@binding-arg ARG = Text` für einzelne Argumente (z. B. `motion w`); das
  Ergebnis landet als `vorgaben/befehle.txt` in der Jar. Mapping-Funktionen beschreibt der `//`-Kommentar über `fun`.

```java
/**
 * @binding Bildlauf
 * @binding-arg halfDown = halbe Seite runter
 */
c.put("scroll", this::rollen);
```

## Leertaste: Kategorien in der Statuszeile

Alle Befehle hinter der Leertaste sind nach Kategorien geordnet. Die Leertaste zeigt die Kategorien in der
Statuszeile (`g Git`, `c Code`, `s SQL`, `a Anwendung`, `d Debug`, `o Öffnen`; im Visual-Mode die für die Auswahl:
`s SQL`, `c Code`), ESC blendet sie wieder aus. Eine Kategorie zeigt ihre Tasten mit Funktion.
**Unterkategorien sind farbig** (violette Taste, Titel mit `»`), direkte Befehle haben eine dunkle Taste. Das Menü
bleibt offen bis zu einem Befehl oder ESC, BACKSPACE geht eine Ebene höher. Wer die Kategorien dauerhaft im
Normalmodus sehen will: `statuszeile.kategorien = on` in `config.txt`.

| Kategorie | Tasten |
|---|---|
| `g` Git | `s` Status, `c` Commit, `p`/`P` Pull/Push, `d`/`D` Diff, `m` Merge-Editor, `M` Branch mergen, `B` Blame, `R` Reset, Unterkategorien `b` Branch und `r` Pull Requests |
| `c` Code | `f` formatieren, `r` umbenennen, `i` Importe, `a` Code Actions, `h` Doku, `e`/`E` nächster/voriger Fehler, `c` Aufrufer, `d` Definition, `I` Implementierung, `u` Verwendungen; im Visual-Mode `m` Methode auslagern |
| `s` SQL | `s` Statement, `f` ganze Datei, `q` neue SQL-Datei, `k` Konto, `o`/`O` Ergebnis/zu, `c`/`r`/`x` Commit/Rollback/Abbrechen, `m` Metadaten neu |
| `a` Anwendung | `a` starten, `d` mit Debugger, `p` Profil, `b` bauen und starten, `x` stoppen, `g` OpenAPI generieren |
| `d` Debug | `d` starten, `a` anhängen, `b`/`B` Haltepunkt/alle weg, `c` weiter, `n`/`i`/`o` Schritte, `x` stoppen, `p` Panel, `s` Debug-Tasten |
| `o` Öffnen | `t` Terminal, `y` OpenAPI-Ansicht, `b` Dateibaum |
| `v` Versionen | `s` Inhalt unter einem Alias speichern, `v` Aliase auflisten und einsetzen, `d` löschen (siehe „Versionen einer Datei“) |
| `n` Neu | `n` Datei hier, `o` Datei in Ordner, `j` Java-Typ, `r` React-Komponente, `u` Komponente aus JSX (siehe „Dateien anlegen“) |
| `j` Jira | `m` meine Tickets, `s` Sprint-Board, `o` Ticket öffnen, `r` neu laden, `b` im Browser, `t` Tagebuch heute, `T` Tagebuch: Tag wählen, `u` Monatsübersicht, `U` Monat wählen (siehe „Jira“) |
| `p` Personen | `a` SCM-Benutzer zuordnen, `e` Person bearbeiten, `o` personen.tsv, `t` Template einfügen, `T` Template bearbeiten (siehe „Personen und Templates“) |
| `e` E-Mail | `e` Posteingang, `n` neue Mail, `a` antworten, `A` allen antworten, `w` weiterleiten, `d` löschen, `s` senden, `r` neu laden, `c` neu anmelden, `i` Verbindung (siehe „E-Mail“) |
| `m` Mattermost | `m` Kanal öffnen, `d` private Nachricht, `u` nächster ungelesener, `s` senden, `+` reagieren, `e` Emoji einfügen, `r` neu laden, `p` Personenliste neu, `c` neu anmelden, `i` Verbindung (siehe „Mattermost“) |

Frühere Kürzel ohne Kategorie sind umgezogen: `Leertaste f` → `c f`, `r` → `c r`, `i` → `c i`, `h` → `c h`, `e` → `c e`,
`c` → `c c`, `m` → `c m`, `b` → `g b b`, `t` → `o t`, `y` → `o y`, `q` → `s q`, `o`/`O` → `s o`/`s O`. Stehen die alten
Zeilen noch in der eigenen `keymap.config` (sie begann als Kopie der Vorgabe), werden sie übergangen.

## Dateibaum: `Strg+N`

`Strg+N` (oder `Leertaste o b`) blendet links einen Dateibaum ein und wieder aus. Beim Einblenden ist die Datei des
aktiven Tabs gewählt und alle Ordner bis zu ihr sind aufgeklappt; solange der Baum sichtbar ist, folgt er dem
Tab-Wechsel. Wurzel ist der Arbeitsordner, liegt die Datei woanders, das Git-Repo der Datei (sonst ihr Ordner).
Ordner stehen vor Dateien, `.git` fehlt. Die Breite steht in `config.txt` (`baum.breite = 32` Zeichen, höchstens die
halbe Fensterbreite).

| Taste (im Baum) | |
|---|---|
| j / k, Pfeile, PGUP/PGDN, gg / G | bewegen |
| l / → | Ordner aufklappen (offen: hinein), Datei öffnen |
| ENTER | Ordner auf-/zuklappen, Datei öffnen (die Tasten gehen zum Text) |
| o | Datei öffnen, die Tasten bleiben im Baum |
| h / ← | Ordner zuklappen, sonst zum Ordner darüber |
| n | neue Datei im gewählten Ordner (wie `Leertaste n n`) |
| y | Pfad (relativ zum Projekt) in die Zwischenablage |
| `-` / C | Wurzel einen Ordner höher / gewählten Ordner zur Wurzel machen |
| r | Ordner neu lesen (nach Änderungen außerhalb des Editors) |
| ESC / TAB | Tasten zum Text, der Baum bleibt sichtbar (`Strg+N` blendet ihn aus) |
| q / Strg+N | ausblenden |

Mit der Maus: Klick auf einen Ordner klappt ihn auf oder zu, Klick auf eine Datei öffnet sie, das Rad rollt den Baum.
Die Datei des aktiven Tabs ist links farbig markiert, Dateien in anderen Tabs sind heller.

## Versionen einer Datei (Leertaste v)

Stände einer Datei unter einem Alias ablegen, unabhängig von Git und außerhalb des Projektordners:

| Taste | |
|---|---|
| Leertaste v s | **speichern**: Alias eintippen, ENTER legt den Inhalt im Editor ab (auch ungespeicherte Änderungen). Gibt es den Alias schon, fragt der Editor vor dem Überschreiben (Groß/Klein zählt nicht) |
| Leertaste v v | **einsetzen**: alle Aliase der Datei mit Datum, neueste zuerst, tippen filtert; ENTER tauscht den Inhalt im Editor aus. `u` macht es rückgängig, auf die Platte kommt er erst mit `Strg+S` |
| Leertaste v d | **löschen**, mit Rückfrage |

Jede Datei hat ihre eigenen Aliase, zugeordnet über den vollen Pfad: Nach Umbenennen oder Verschieben erscheinen die
alten nicht mehr in der Liste, liegen aber noch in der Ablage. Die Ablage ist `~/.runenjs/versionen`, ein anderer Ordner
geht mit `versionen.ordner = /pfad` in `config.txt`. Eine `.gitignore` darin hält sie auch dann aus Git heraus, wenn der
Ordner in einem Repo liegt.

## Dateien anlegen (Leertaste n)

| Taste | |
|---|---|
| Leertaste n n | **neue Datei neben der aktuellen**: Name eintippen (auch `unter/ordner/name.ts`), ENTER legt sie an und öffnet sie. `.java` bekommt Paket und Klassenrumpf, `Name.tsx`/`Name.jsx` einen Komponentenrumpf |
| Leertaste n o | **neue Datei in einem Ordner des Projekts**: erst die Ordnerliste (der Ordner der aktuellen Datei steht oben und ist gewählt, tippen filtert unscharf, ein neuer Pfad bietet „+ neuer Ordner“ an), dann der Name. `node_modules`, `target`, `build`, `dist` und versteckte Ordner fehlen in der Liste |
| Leertaste n j | **Java-Typ** wie in IntelliJ: `c` Klasse, `i` Interface, `r` Record, `e` Enum, `a` Annotation, `x` Exception, `A` abstrakte Klasse; dann Ordner (nur Quellordner `src/.../java`) und Name. Das Paket kommt aus dem Pfad hinter `src/main/java` bzw. `src/test/java`, sonst aus einer Java-Datei im Ordner |
| Leertaste n r | **React-Komponente**: Ordner, Name (wird groß geschrieben), `Name.tsx` (bzw. `.jsx` ohne TypeScript) mit `import React`, Props-Interface und Funktion mit Default-Export |
| Leertaste n u | **fehlende Komponente aus der Verwendung**: Cursor auf `<Adresse name={name} alter={13} />` (auch auf `</Adresse>`): legt `Adresse.tsx` neben der Datei an, mit allen Attributen als Props und fügt `import Adresse from './Adresse';` in die aktuelle Datei ein |

Die Typen der Props: Literale direkt (`"x"` string, `{13}` number, Attribut ohne Wert boolean, Arrays, Pfeilfunktionen,
Vergleiche), Bezeichner, Felder und Aufrufe über den TypeScript Language Server (Hover, bei Aufrufen der Rückgabetyp).
Typen aus anderen Dateien (`Kunde`) bekommen den Import aus der aktuellen Datei; was sich nicht ermitteln oder
importieren lässt (z. B. ein nicht exportierter lokaler Typ), wird `any`. Nicht-selbstschließende Tags bekommen
`children`. Gibt es die Komponente schon im Projekt, sagt der Editor wo (`Leertaste c i` importiert sie).

## Mattermost (Leertaste m)

In `config.txt`:

```
mattermost.server = https://chat.example.org
mattermost.user = name
mattermost.password = geheim
# oder statt Benutzer und Passwort ein persönliches Zugriffstoken:
# mattermost.token = ...
mattermost.interval = 30
```

Beim Start meldet sich der Editor an (REST-API v4), gleicht einmal die Kanäle mit ihren Zählern ab und öffnet den
**Websocket** (`/api/v4/websocket`). Der Client ist **sparsam mit dem Server**:

- Neue, geänderte und gelöschte Nachrichten, Reaktionen und der Lesestand kommen mit ihrem Inhalt über den Websocket
  und werden direkt eingearbeitet, **ohne weitere Anfragen**.
- **Nachrichten gibt es nur für den gewählten Kanal** (es ist immer höchstens einer). Ohne gewählten Kanal werden
  keine Nachrichten geladen, nur die Zähler oben laufen mit. Für einen anderen Kanal wechselt man aktiv hinein
  (`Leertaste m m`); er ersetzt den bisherigen im selben Chat-Tab, dessen Entwurf bleibt aufgehoben.
- Die Kanalliste wird mit Websocket nur alle 10 Minuten abgeglichen (dazu nach einem Neuverbinden und wenn ein Kanal
  dazukommt, höchstens einmal je 30 Sekunden), ohne Websocket alle `mattermost.interval` Sekunden (mindestens 60).
  Der gewählte Kanal holt ohne Websocket höchstens alle 30 Sekunden nur die Änderungen seit der letzten Abfrage.
- Die **Personenliste** wird einmal geladen und in `mattermost-nutzer.tsv` neben `config.txt` gespeichert; danach
  kommt sie aus der Datei. Neu geladen wird sie nur mit `Leertaste m p`.
- Bei Fehlern wartet der Client immer länger (5 s, 10 s, 20 s … bis 10 Minuten), auch beim Neuverbinden des
  Websockets. Eine **abgelehnte Anmeldung wird nicht wiederholt**, bis `Leertaste m c` neu verbindet.
- `Leertaste m i` zeigt den Stand und die Zahl der Anfragen seit dem Start.

`mattermost.live = off` schaltet den Websocket ab, `mattermost.websocket` setzt eine eigene Adresse (z. B. hinter
einem Proxy).
Oben in der Tab-Leiste steht `MM` (alles gelesen, live), `MM~` (alles gelesen, ohne Websocket), farbig hinterlegt
`MM 3 neu` bzw. `MM 3 neu @1` bei Erwähnungen (rot), `MM !` bei einem Fehler (Leertaste m m zeigt ihn,
`Leertaste m i` den Stand von Anmeldung und Websocket). Stumm geschaltete Kanäle zählen nur Erwähnungen.

**Emojis**: Kurznamen in Nachrichten (`:tada:`, `:+1:`) erscheinen als farbiges Emoji, Reaktionen stehen unter der
Nachricht (`[👍 2  🎉 1]`); eigene Emojis des Servers bleiben als `:name:` (farbig) stehen. **Strg+E** im Insert-Mode
(oder `Leertaste m e`) öffnet die Emoji-Auswahl: ein Raster mit Suchfeld (tippen sucht in Namen und Aliasen),
**Strg+H/J/K/L** oder die Pfeile wählen, ENTER fügt das Emoji an der Cursorstelle ein, ESC schließt. Zuletzt benutzte
stehen vorn (`emoji-zuletzt.txt` neben `config.txt`), eigene Emojis des Servers kommen als `:name:` hinzu. Die
Auswahl geht in jedem Puffer; Emojis werden überall farbig über zwei Spalten gezeichnet.

**Namen erwähnen**: `@` im Entwurf öffnet die Vorschlagsliste mit den Personen aus der Personenliste (Benutzername und
voller Name, tippen filtert auch über Vor- und Nachnamen, dazu `@here`, `@channel`, `@all`); ENTER oder TAB setzt
den Namen ein, ESC schließt die Liste. Strg+Leertaste nach einem angefangenen `@name` öffnet sie wieder.

**Private Nachricht**: `Leertaste m d` listet die Personen aus der Personenliste (tippen filtert), ENTER wählt den
Direktkanal (gibt es ihn noch nicht, wird er angelegt).

**Reagieren**: Cursor auf eine Nachricht im Chat (auch auf ihre Folge- oder Reaktionszeile), `Leertaste m +` öffnet
dieselbe Emoji-Auswahl, ENTER reagiert mit dem gewählten Emoji. Eigene Reaktionen tragen ein `*` (`[👍 2*]`);
dasselbe Emoji noch einmal nimmt die eigene Reaktion zurück.

`Leertaste m m` listet die Kanäle (ungelesene zuerst, Direktnachrichten als `@name`, tippen filtert) und wählt den
Kanal im **Chat-Tab**. Der Tab ist ein normaler Puffer mit allen Vim-Befehlen: oben der Verlauf (Uhrzeit, Name,
Text), unter der Trennlinie der Entwurf. **Strg+Enter** (oder `Leertaste m s`) sendet den Entwurf; neue Nachrichten
erscheinen sofort, Entwurf und Cursor bleiben dabei stehen. Ein sichtbarer Chat gilt als gelesen (gemeldet
höchstens alle 10 Sekunden). `Leertaste m u` wählt den nächsten Kanal mit Ungelesenem, `Leertaste m r` lädt
Kanalliste und Kanal sofort neu, `Leertaste m c` meldet sich neu an, `:q` schließt den Chat (dann ist kein Kanal
mehr gewählt).

## E-Mail (Leertaste e)

Kleiner Mailclient für Microsoft Exchange über **EWS** (Exchange Web Services, SOAP über HTTPS; jeder Exchange, den
Outlook über RPC/HTTP oder MAPI/HTTP erreicht, bietet auch EWS). In `config.txt`:

```
mail.server = mail.firma.de          # oder die ganze Adresse https://mail.firma.de/EWS/Exchange.asmx
mail.user = FIRMA\name               # oder name@firma.de
mail.password = geheim
mail.address = name@firma.de         # eigene Adresse, damit "allen antworten" sie weglässt
# mail.token = ...                   # statt Benutzer/Passwort ein OAuth-Token (Bearer), z. B. für Exchange Online
```

Angemeldet wird mit NTLM oder Basic (was der Server anbietet). Beim Start meldet sich der Editor an und zählt dann alle
`mail.interval` Sekunden (Vorgabe 60) die ungelesenen Mails im Posteingang (eine kleine Anfrage). Oben in der
Tab-Leiste steht `Mail` bzw. hinterlegt `Mail 3 neu`, bei einem Fehler `Mail !`; kommt eine neue Mail, zeigt die
Statuszeile Absender und Betreff. Eine **abgelehnte Anmeldung wird nicht wiederholt** (sonst sperrt das Active
Directory das Konto), bis `Leertaste e c` neu anmeldet.

| Taste | |
|---|---|
| Leertaste e e | Posteingang: die neuesten `mail.count` Mails (Vorgabe 50), `*` = ungelesen; ENTER öffnet eine Mail (sie gilt dann als gelesen) |
| Leertaste e n | neue Mail: `An:`, `Cc:`, `Betreff:`, darunter nach der Trennlinie der Text; **Strg+Enter** (oder `Leertaste e s`) sendet, Adressen mit Komma trennen |
| Leertaste e a / A | auf die geöffnete Mail antworten bzw. allen antworten (Betreff `AW:`, Original zitiert) |
| Leertaste e w | weiterleiten (Betreff `WG:`) |
| Leertaste e d | Mail unter dem Cursor bzw. die geöffnete in „Gelöschte Elemente“ (mit Rückfrage) |
| Leertaste e r / c / i | neu laden, neu anmelden, Verbindungsstand |

Gesendete Mails landen in „Gesendete Elemente“. Anhänge zeigt der Client nur an (`[Anhang]`), öffnen geht im Outlook.
`mail.proxy` setzt einen Proxy, falls der Server nur über einen erreichbar ist.

### Beziehungen der Tabellen (Leertaste s b)

`Leertaste s b` in einer SQL-Datei liest die Fremdschlüssel des Kontos (Oracle: eine Abfrage im Datenwörterbuch,
andere Datenbanken über JDBC je Tabelle) und lässt eine Tabelle wählen; die unter dem Cursor ist vorgewählt, Tabellen
mit Beziehungen zeigen ihre Anzahl. Die Ansicht in einem eigenen Tab:

- **Mitte**: die gewählte Tabelle mit allen Spalten, Typ und `NOT NULL`; `PK` Primärschlüssel, `FK` Fremdschlüssel,
  `PF` beides.
- **Links**: die Tabellen, auf die sie verweist; **rechts**: die Tabellen, die auf sie verweisen. Bei den Nachbarn
  stehen die Schlüsselspalten (`a` zeigt alle Spalten).
- **Linien** verbinden die Fremdschlüsselspalte mit der Zielspalte, der **Pfeil** zeigt zur Tabelle, auf die verwiesen
  wird; mehrere Fremdschlüssel auf dieselbe Tabelle haben je eine Linie, ein Verweis auf sich selbst ist eine Schleife.

| Taste | |
|---|---|
| h / l | links / rechts (Mitte dazwischen) |
| j / k | Tabelle auf der Seite wählen (in der Mitte: Spalten blättern); die Statuszeile nennt die Fremdschlüssel |
| ENTER | gewählte Tabelle in die Mitte |
| BACKSPACE, Strg+O | zurück zur vorigen Mitte |
| t, / | andere Tabelle wählen |
| a | bei den Nachbarn alle Spalten / nur Schlüssel |
| y | `JOIN … ON …` zur gewählten Tabelle in die Zwischenablage |
| r | Fremdschlüssel und Spalten neu laden |
| q, ESC | schließen |

## Personen und Templates (Leertaste p)

**Personen** ordnen jedem SCM-Benutzer (die Quelle) eine Mail-Adresse und einen Mattermost-Benutzer zu, dazu Anrede,
Name und eine eigene ID. Gespeichert wird in `personen.tsv` neben `config.txt` (Tabulator getrennt, im Editor
änderbar). `Leertaste p a` lädt die SCM-Benutzer und zeigt für jeden, der noch nicht zugeordnet ist, ein Formular:

| Feld | Vorschlag |
|---|---|
| ID | der SCM-Benutzername (für `template review ID`) |
| Anrede | `personen.anrede` aus `config.txt` (Vorgabe `Hallo`) |
| Name | der Vorname aus dem Anzeigenamen im SCM-Manager (auch bei „Nachname, Vorname“) |
| Mail | die Adresse aus dem SCM-Manager |
| Mattermost | der passende Benutzer aus der Mattermost-Personenliste: gleicher Name, gleicher Mail-Anfang oder gleicher voller Name |

TAB/Shift-TAB oder Pfeile wechseln das Feld, **Strg+Leertaste** geht die passenden Mattermost-Benutzer durch (zum
getippten Text), Strg+U leert das Feld, ENTER speichert, Strg+X überspringt, ESC bricht ab (ein neuer Abgleich macht
mit den übrigen weiter). `Leertaste p e` bearbeitet eine Person. Mit dem Recht, Benutzer zu lesen, kommt die
SCM-Benutzerliste in einem Stück; ohne dieses Recht sammelt der Editor die Benutzer wie die Reviewer-Suche über die
Vorschläge (Suchen mit zwei Buchstaben, bei voller Trefferzahl mit einem Buchstaben mehr), das dauert etwas länger.

**Templates** sind Textbausteine in `templates/NAME.template` neben `config.txt`; `review.template` ist vorgegeben:

```
<anrede> <name>. Kannst du bitte ein Review machen: <bank1>
```

`:template review anna` (oder `Leertaste p t`, dann Template und Person wählen) fügt es an der Cursorstelle ein.
Platzhalter: `<anrede>`, `<name>`, `<id>`, `<mail>`, `<mattermost>`, `<scm>` aus `personen.tsv`, `<bank0>` bis
`<bank9>` aus den Speicherbänken (`<bank1>` = Zwischenablage). `Leertaste p T` öffnet ein Template zum Bearbeiten;
eigene Templates legt man einfach als Datei dazu.

**Reviewer hinzufügen und benachrichtigen**: in der Pull-Request-Liste und in der Ansicht eines Pull Requests `E`.
Person wählen (aus `personen.tsv`); sie wird als Reviewer gesetzt (bisherige bleiben), die Adresse des Pull Requests
kommt in Speicherbank 1 (Zwischenablage), und das `review`-Template geht als Direktnachricht per **Mattermost** an
ihren Mattermost-Benutzer.

## Jira (Leertaste j)

In `config.txt`:

```
jira.server = https://jira.example.org
jira.user = name
jira.password = geheim
# Jira Cloud: E-Mail als jira.user und ein API-Token als jira.password; oder ein persönliches Zugriffstoken:
# jira.token = ...
jira.project = PROJ
```

| Taste | |
|---|---|
| Leertaste j m | **meine Tickets**: alle mir zugewiesenen, offenen Tickets, nach Status gruppiert (Schlüssel, Typ, Priorität, Titel). `jira.mine.jql` ändert die Abfrage |
| Leertaste j s | **Sprint-Board**: aktiver Sprint des Boards von `jira.project` (Scrum-Board bevorzugt, `jira.board = ID` wählt eins fest) mit den Spalten des Boards, Karten mit Schlüssel, Bearbeiter und Titel, Zeitraum, Resttage, Sprint-Ziel, Fortschrittsbalken und einer Übersicht nach Bearbeiter |
| Leertaste j o | **Ticket öffnen**: Schlüssel eintippen (vorbelegt mit dem Schlüssel unter dem Cursor; eine Zahl allein ergänzt `jira.project`). Eigener Puffer mit Typ, Status, Priorität, Bearbeiter, Melder, Daten, Labels, Komponenten, Beschreibung, Unteraufgaben, Verknüpfungen und Kommentaren. **Akzeptanzkriterien** stehen als eigener Abschnitt unter der Beschreibung: jedes Feld, dessen Name „Akzeptanz“, „Acceptance“, „Abnahme“ oder „Checkliste“ enthält (Textlisten mit `*`/`#` werden zu `- Punkt`, Checklisten zu `[x]`/`[ ]`); `jira.acceptance = customfield_12345` (oder der Feldname) legt das Feld fest |
| Leertaste j r | den Jira-Puffer neu laden |
| Leertaste j b | Ticket unter dem Cursor (oder des Puffers) im Browser |
| Leertaste j t | **Tagebuch**: jetzt erfassen und die Datei von heute öffnen |
| Leertaste j T | Tagebuch: einen früheren Tag wählen (neueste zuerst) |
| Leertaste j u | **Monatsübersicht**: an welchen Tickets an welchem Arbeitstag gearbeitet wurde |
| Leertaste j U | Monatsübersicht: einen anderen Monat wählen |

**Tagebuch**: Solange der Editor läuft, schreibt er beim Start und dann jede Stunde (`jira.journal.interval` Minuten)
die mir zugewiesenen Tickets mit Status-Kategorie „In Arbeit“ in eine Datei je Tag: `jira-tage/JJJJ-MM-TT.txt` neben
`config.txt` (`jira.journal = Ordner` wählt einen anderen, `off` schaltet es ab). Jede Zeile: Schlüssel, Status,
`seit HH:MM` (zuerst gesehen), Titel. Ist ein Ticket später am Tag nicht mehr in Arbeit, bleibt es mit
`seit … bis HH:MM` stehen; kommt es zurück, fällt das `bis` wieder weg. Eine Anfrage je Erfassung.

```
# 2026-11-20 - meine Tickets in Bearbeitung (zuletzt erfasst 15:00)

DEMO-7  In Arbeit  seit 09:00 bis 13:00  Login reparieren
OPS-2   Review     seit 09:00            Server neu starten
```

**Monatsübersicht**: Aus den Tagesdateien entsteht je Monat eine Datei `JJJJ-MM.txt` im selben Ordner, mit einer Zeile je
Arbeitstag. Bei jeder Erfassung wird der laufende Monat neu geschrieben, ältere Monate ohne Übersicht werden ergänzt.
Tickets von Samstag und Sonntag stehen beim nächsten Montag, am Monatsende also gegebenenfalls im nächsten Monat. Tage
ohne Tickets fehlen. Beim Öffnen wird die Übersicht frisch erzeugt: Korrekturen gehören deshalb in die Tagesdatei.

```
1.12.2026: DEMO-1, DEMO-2
2.12.2026: DEMO-5
```

Die Jira-Puffer sind schreibgeschützt; **ENTER auf einem Schlüssel** (`PROJ-12`, im Board auf jeder Zeile einer
Karte) öffnet das Ticket, Strg+O springt zurück, `q` schließt.

## Update

Beim Start fragt der Editor im Hintergrund das neueste Release auf GitHub ab. Ist es neuer als die laufende Version,
erscheint eine Frage mit den Überschriften der Release-Notizen: `j` lädt `runenjs.jar`, prüft Größe und Inhalt,
ersetzt die laufende Jar (die bisherige bleibt als `runenjs.jar.alt` daneben) und startet mit derselben Befehlszeile
neu; `n` fragt beim nächsten Start wieder, `u` überspringt diese Version. Mit ungespeicherten Änderungen wird nur
installiert, der Neustart bleibt dir überlassen. `:updateCheck` sucht jederzeit von Hand (auch nach einer
übersprungenen Version). `update.check = off` schaltet die Prüfung beim Start ab, `update.restart = off` den
automatischen Neustart. Heruntergeladen wird nur von GitHub.

Unter **Windows** ist die laufende Jar gesperrt: Der Editor lädt die neue als `runenjs.jar.neu` und startet einen
kleinen Helfer (aus der Kopie `runenjs.jar.alt`). Der wartet, bis der Editor beendet ist, ersetzt die Jar und startet
ihn mit derselben Befehlszeile neu; was er tut, steht in `update.log` neben `config.txt`. Mit ungespeicherten
Änderungen wird erst beim Beenden ersetzt, neu starten musst du dann selbst.

### Proxy

Verbindungen ins Internet (Update, Downloads wie js-debug) gehen über den Proxy des Systems: macOS-Netzwerk-
einstellungen, Windows-Interneteinstellungen oder `HTTPS_PROXY`/`HTTP_PROXY`. Eine automatische Proxy-Konfiguration
(PAC-Datei) wertet Java nicht aus; dann den Proxy in `config.txt` eintragen:

```
proxy = proxy.firma.de:8080
# mit Anmeldung (Sonderzeichen als %XX, z. B. @ = %40):
# proxy = http://benutzer:passwort@proxy.firma.de:8080
# proxy = off       ohne Proxy, proxy = system   Proxy des Systems (Vorgabe)
```

Interne Dienste (Mattermost, Jira, SCM-Manager) laufen weiter direkt; brauchen sie einen Proxy, gilt
`mattermost.proxy`, `jira.proxy` bzw. `scm.proxy` mit denselben Werten. Schlägt eine Verbindung fehl, nennt die
Meldung den Weg (direkt oder über welchen Proxy) und den Grund (keine Verbindung, Name unbekannt, Proxy-Anmeldung
abgelehnt, TLS-Fehler bei einem Firmen-Proxy mit eigenem Zertifikat).

## Weitere Tasten

| Taste | Befehl |
|---|---|
| Strg+N | Dateibaum links ein-/ausblenden (siehe „Dateibaum“) |
| Strg+P | Dateimanager mit Suchfeld: links Dateinamen (Teilfolge), rechts Treffer im Inhalt; Platzhalter siehe unten |
| `:` | Terminal (`open`, `w`, `q`, `workdir`, `run npm test`, `help`, Zeilennummer …) |
| gd / F12, Strg+O | Definition, zurück; in Ausgaben (Terminal, Logs) springt `gd` auf einer Stacktrace-Zeile (`at demo.Kasse.summe(Kasse.java:21)`, `at fn (/pfad/x.ts:12:5)`) oder `Datei:Zeile` (Maven `Kasse.java:[21,13]`, tsc `app.ts(3,7)`) in die Datei des Projekts; Zeilen aus JDK und Bibliotheken meldet es als „nicht im Projekt“ |
| gi / Strg+F12 | zur Implementierung (Interface, abstrakte Methode, auch auf dem Interface-Namen); bei mehreren eine Auswahlliste mit Klasse, Zeile und Datei (tippen filtert, ENTER springt), bei genau einer direkt hin |
| K, gr, F2, Leertaste c f | Hover, Referenzen, Umbenennen, Formatieren |
| v/V … Leertaste c m | markierten Block in eine neue Methode auslagern |
| Leertaste c i, Alt+ENTER (Leertaste c a) | fehlende Importe (Auswahl bei mehreren Kandidaten), alle Code Actions an der Stelle |
| Strg+J / Strg+K | nächste / vorige Methode |
| Leertaste g b b | Branch wechseln oder neuen erstellen |
| Strg+L / Strg+H | nur die aktuelle Zeile wortweise nach rechts / links schieben; verlässt der Cursor die Zeile, steht sie wieder normal |
| Leertaste o t | Terminal-Tab |
| Strg+H/J/K/L | wo h/j/k/l getippt werden (Suchfeld im Dateimanager, Terminal, Listen): bewegen |
| Strg+Enter, F5, F6 | SQL: Statement, Datei, Konto |
| ]d / [d | nächster / vorheriger Fehler |
| Strg+Leertaste | Vorschläge (nach `.` automatisch), mit Auto-Import |
| F9 / F10 | `npm run build` / `npx tsc --noEmit`, Ausgabe im Terminal |
| F11 | Vollbild an/aus |

**Platzhalter in der Suche (Strg+P):**
- Dateinamen:
  - `*` steht für beliebig viele Zeichen (ohne `/`), `**` auch über Ordner, `?` für genau ein Zeichen.
  - Beispiele: `*.java`, `*Service` (erst `UserService.java`, dann `ServiceTest.java`), `Kunden*Repo`, `K?sse`, `src/**/Test*.ts`, `test/*/*.json`.
  - Mit einer Endung (`*.ts`) muss der Name dort enden, `app.tsx` passt also nicht.
- Inhalt: `*` steht für beliebig viel innerhalb einer Zeile (`get*Id`, `import*List`), `\*` sucht einen echten Stern.
- Ohne `*` und `?` sucht die Suche wie bisher (Teilfolge im Namen, genauer Text im Inhalt).

Im Dateimanager: `/` oder Strg+F ins Suchfeld, ESC zu den Ergebnissen, TAB reihum Suchfeld – linke Spalte – rechte Spalte (Shift+TAB zurück, Klick ins Suchfeld geht auch),
ENTER öffnet (bei Inhaltstreffern an der Zeile), F2 neue Datei, F5 kopieren, F6 verschieben,
r umbenennen, F7 Ordner, F8 löschen, Strg+W macht den Ordner zum Arbeitsordner.

## Wenn kein Fenster kommt

Jede Exception landet mit Stacktrace in `start.log` (auch Fehler beim Zeichnen) – bei Problemen diese Datei mitschicken.

Der Editor schreibt beim Start `start.log` neben die Jar:
Java-Version, Betriebssystem, Schrift, Arbeitsordner und ob das Fenster sichtbar ist. Fehler beim Start
erscheinen zusätzlich als Fenster und in der Konsole. Nötig ist Java 17 oder neuer (`java -version`).

Steht unten „Language Server beendet“ oder „nicht gefunden“: Im Terminal (`:`) und in `start.log` stehen die
letzten Ausgaben des Servers. Meist fehlt `npm install -g typescript typescript-language-server`, oder der
npm-Ordner (Windows: `%APPDATA%\npm`) ist nicht im `Path`. `:lspRestart` startet beide Language Server neu.
