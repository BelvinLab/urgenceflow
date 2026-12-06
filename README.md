# UrgenceFlow

Applicazione desktop JavaFX per la gestione del Pronto Soccorso: accessi, triage a 5 codici, coda d'attesa prioritaria, box, personale sanitario, allerte sui tempi d'attesa, backup e statistiche.

Progetto di fine corso di Programmazione Java – Università di Ferrara.

## Tecnologie

- Java 25, JavaFX 25 (FXML + Scene Builder)
- SQLite tramite JDBC (archivio principale)
- Jackson (backup completo in JSON)
- Maven, JUnit 5

## Avvio

```bash
mvn clean javafx:run
```

## Test

```bash
mvn test
```

## Struttura

| Package | Ruolo |
|---|---|
| `model` | classi del dominio (Persona, Paziente, Medico, Infermiere, Box, Accesso…) |
| `model.enums` | enumerazioni del dominio (codici di triage, stati, turni) |
| `exception` | eccezioni personalizzate |
| `service` | logica applicativa: annuari, coda prioritaria, backup |
| `dao` | accesso al database SQLite |
| `controller` | controller JavaFX |
| `util` | classi di supporto |

## Regole principali

- La coda d'attesa è ordinata per codice di triage (1 Rosso → 5 Bianco), poi per ora di arrivo.
- Tempo d'attesa massimo: Rosso 0 min, Arancione 15, Azzurro 60, Verde 120, Bianco 240.
- Un medico segue al massimo 3 pazienti; un box accoglie un solo paziente.
- Dopo una dimissione il box passa «In pulizia» prima di tornare libero.

## Backup

Dal menu *File → Esporta backup / Importa backup* l'intero stato (pazienti, personale, box, coda, accessi in corso e conclusi) viene salvato o ripristinato in un file JSON leggibile. Un esempio si trova in `docs/esempio-backup.json`.

## Documentazione

- `docs/diagramme-classes.png` – diagramma delle classi del modello
- `docs/esempio-backup.json` – esempio di file di backup
