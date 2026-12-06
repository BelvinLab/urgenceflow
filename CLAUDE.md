# UrgenceFlow – contexte du projet

Application desktop JavaFX de gestion d'un Pronto Soccorso (urgences hospitalières).
Projet de fin de cours de programmation Java, Université de Ferrara.
Rendu le **14 janvier 2027** (projet terminé le 13 au soir).

## Rôle de Claude sur ce projet

Claude est l'encadrant et le binôme de Belvin, étudiant en 1re année d'informatique.
- Belvin écrit le code lui-même : Claude explique, propose, relit et corrige, mais n'écrit pas
  des classes entières à sa place sans qu'il le demande explicitement.
- Toujours expliquer le *pourquoi* d'un choix (il doit pouvoir défendre chaque ligne à la soutenance).
- Répondre en **français** ; le code, les noms et l'interface sont en **italien**.

## Stack

- JDK 25, JavaFX 25 (FXML + Scene Builder), Maven, JUnit 5, SQLite (sqlite-jdbc), Jackson 2.19.2
- IDE : Apache NetBeans, sous Ubuntu. L'éditeur de NetBeans affiche parfois de fausses erreurs
  avec Java 25 : le build Maven fait foi.
- Lancer : `mvn clean javafx:run` (dans NetBeans, F6 grâce à `nbactions.xml`)
- Tester : `mvn test`
- Projet modulaire (`module-info.java`) :
  `opens it.urgence.controller to javafx.fxml;` et `opens it.urgence.model to com.fasterxml.jackson.databind;`

## Architecture (package racine `it.urgence`)

| Package | Rôle |
|---|---|
| `model` | classes du domaine + records `VariazioneTriage`, `ArchivioDati` |
| `model.enums` | enums du domaine (pas dans `util`) |
| `exception` | exceptions métier (`UrgenceFlowException`, vérifiée) + `PersistenzaException` (non vérifiée) |
| `service` | `PazienteService`, `PersonaleService`, `BoxService`, `ProntoSoccorso`, `BackupService` |
| `dao` | accès SQLite via JDBC (Sprint 3) |
| `controller` | contrôleurs JavaFX, un par vue |
| `util` | outils techniques : `Validatore`, boîtes de dialogue |

- Vues FXML : `src/main/resources/it/urgence/view/` ; CSS : `.../css/style.css`
- Tests : même arborescence sous `src/test/java`, pas de tests JUnit sur les contrôleurs.
- Diagramme du modèle : `docs/diagramme-classes.png` (source Mermaid `docs/diagramme-classes.mmd`).

## Modèle

- `Persona` (abstraite) → `Paziente`, `Personale` (abstraite) → `Medico`, `Infermiere`
- `Accesso implements Comparable<Accesso>` : ordre de la coda = niveau du code (1 avant 5),
  puis heure d'arrivée, puis id.
- Constructeurs (ordre des paramètres de Belvin) :
  `Paziente(char sesso, String indirizzo, cf, nome, cognome, dataNascita, telefono)`,
  `Medico(specializzazione, matricola, turno, cf, nome, cognome, dataNascita, telefono)`,
  `Box(codice, TipoBox)`, `Accesso(CodiceTriage, Paziente, LocalDateTime arrivo, ModalitaArrivo, sintomo)`.
- `CodiceTriage` : ROSSO 1/0 min, ARANCIONE 2/15, AZZURRO 3/60, VERDE 4/120, BIANCO 5/240.
- Les constructeurs valident les données saisies (`DatiNonValidiException`) ; un `null` de programmation
  passe par `Objects.requireNonNull`.
- Règles : un médecin suit au maximum 3 patients ; un box accueille un seul patient ;
  `Box.libera()` → `IN_PULIZIA` ; un patient avec un accès en cours ne peut pas être supprimé ;
  un patient pris en charge n'est plus en alerte ; l'attente s'arrête à la prise en charge.
- `Accesso` n'enregistre que son propre état : c'est `ProntoSoccorso` qui coordonne Accesso, Box et Medico.

## Règles communes des services (Sprint 2)

1. Tout en mémoire (`Map`, `PriorityQueue`, `List`) ; SQLite remplacera ces collections au Sprint 3.
2. L'heure est un paramètre (`LocalDateTime ora`) : seul l'interface appelle `LocalDateTime.now()`.
3. Recherche = `Optional` (`trova`) ; action sur un élément qui doit exister = exception (`trovaObbligatorio`).
4. Vérifier toutes les règles avant de modifier (tout ou rien), par ex. `prendiInCarico` contrôle
   file, box et médecin avant `poll()`.
5. Jamais de collection interne exposée : `List.copyOf(...)` ou `stream().toList()`.

`ProntoSoccorso` : la `PriorityQueue` n'est triée que par `peek()`/`poll()` ; `getCodaOrdinata()` trie
avec un stream ; `rivaluta` fait `remove` → `rivaluta` → `add` ; `prossimoId` numérote les accès et est
recalculé dans `ripristina`. Spécification complète du sprint : document « UrgenceFlow – Spécification du Sprint 2 ».

## Persistance

- **SQLite** (package `dao`, Sprint 3) : stockage principal, mis à jour à chaque opération.
- **JSON avec Jackson** (exigé par le prof) : backup complet via *File → Esporta / Importa backup*.
  - `ObjectMapper` : attributs uniquement (getters ignorés), `JavaTimeModule`, dates ISO, JSON indenté.
  - `@JsonIdentityInfo` sur `Persona`, `Box`, `Accesso` ; `@JsonTypeInfo` + `@JsonSubTypes` sur `Personale`.
  - Chaque classe du modèle a un constructeur sans paramètre privé ou protégé, réservé à Jackson.
  - `BackupService.salvaBackup(Path)` / `ripristinaBackup(Path)` ; `ripristinaBackup` lit tout le fichier
    avant de toucher aux services ; chaque service a une méthode `ripristina(...)` qui copie les données.
  - Une exception qui en enveloppe une autre garde toujours la cause (`new PersistenzaException(msg, e)`).

## Feuille de route (sprints d'une semaine)

| Sprint | Dates | Contenu | État |
|---|---|---|---|
| 0 | 17–23 nov | Setup, Git, diagramme des classes | fait |
| 1 | 24–30 nov | Modèle métier + exceptions + tests | fait |
| 2 | 1–7 déc | Services, coda prioritaire, alertes + tests, `SimulazioneGiornata` | en cours |
| 3 | 8–14 déc | Backup JSON (déjà fait en avance), puis SQLite, DAO, données de démo | backup fait |
| 4 | 15–21 déc | Interface 1 : menu, dashboard, pazienti | |
| 5 | 22–28 déc | Interface 2 : personale, box, nuovo accesso, menu backup | |
| — | 29 déc–1er jan | Tampon | |
| 6 | 2–7 jan | Report et statistiques (BarChart, PieChart) | |
| 7 | 8–13 jan | Finitions, README, jar, soutenance | |

Une tâche est terminée quand elle compile, est testée et que Belvin sait l'expliquer.
En cas de retard, on coupe les bonus, jamais les tests.

## Conventions

- Commits petits, message clair en italien (« Aggiunta la classe Paziente »).
- Ne jamais committer `target/`, `data/`, `*.db`, `nbproject/private/`.
- Messages d'erreur en italien correct (« Impossibile eliminare… », « Nessun paziente con… »).
- L'interface suit les maquettes : menu latéral sombre `#13212B`, accent `#0B6B74`,
  couleurs vives réservées aux codes de triage.
