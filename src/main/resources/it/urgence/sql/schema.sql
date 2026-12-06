CREATE TABLE IF NOT EXISTS paziente (
    codice_fiscale  TEXT PRIMARY KEY CHECK (length(codice_fiscale) = 16),
    nome            TEXT NOT NULL,
    cognome         TEXT NOT NULL,
    data_nascita    TEXT NOT NULL,
    telefono        TEXT,
    sesso           TEXT NOT NULL CHECK (sesso IN ('M', 'F')),
    indirizzo       TEXT
);

CREATE TABLE IF NOT EXISTS personale (
    codice_fiscale    TEXT PRIMARY KEY CHECK (length(codice_fiscale) = 16),
    matricola         TEXT NOT NULL UNIQUE,
    nome              TEXT NOT NULL,
    cognome           TEXT NOT NULL,
    data_nascita      TEXT NOT NULL,
    telefono          TEXT,
    turno             TEXT NOT NULL CHECK (turno IN ('MATTINA', 'POMERIGGIO', 'NOTTE')),
    ruolo             TEXT NOT NULL CHECK (ruolo IN ('MEDICO', 'INFERMIERE')),
    specializzazione  TEXT,
    max_pazienti      INTEGER CHECK (max_pazienti > 0),
    area              TEXT
);

CREATE TABLE IF NOT EXISTS box (
    codice  TEXT PRIMARY KEY,
    tipo    TEXT NOT NULL CHECK (tipo  IN ('VISITA', 'OSSERVAZIONE', 'RIANIMAZIONE')),
    stato   TEXT NOT NULL CHECK (stato IN ('LIBERO', 'OCCUPATO', 'IN_PULIZIA'))
);

CREATE TABLE IF NOT EXISTS accesso (
    id               INTEGER PRIMARY KEY,
    paziente_cf      TEXT NOT NULL,
    arrivo           TEXT NOT NULL,
    modalita_arrivo  TEXT NOT NULL CHECK (modalita_arrivo IN ('AUTONOMO', 'AMBULANZA')),
    sintomo          TEXT NOT NULL,
    note             TEXT,
    codice_triage    TEXT NOT NULL CHECK (codice_triage IN ('ROSSO', 'ARANCIONE', 'AZZURRO', 'VERDE', 'BIANCO')),
    stato            TEXT NOT NULL CHECK (stato IN ('IN_ATTESA', 'IN_CARICO', 'CONCLUSO')),
    box_codice       TEXT,
    medico_cf        TEXT,
    presa_in_carico  TEXT,
    dimissione       TEXT,
    esito            TEXT CHECK (esito IN ('DOMICILIO', 'RICOVERO', 'TRASFERIMENTO', 'ALLONTANAMENTO')),

    FOREIGN KEY (paziente_cf) REFERENCES paziente(codice_fiscale),
    FOREIGN KEY (box_codice)  REFERENCES box(codice),
    FOREIGN KEY (medico_cf)   REFERENCES personale(codice_fiscale)
);

CREATE TABLE IF NOT EXISTS variazione_triage (
    accesso_id  INTEGER NOT NULL,
    quando      TEXT NOT NULL,
    da          TEXT NOT NULL CHECK (da IN ('ROSSO', 'ARANCIONE', 'AZZURRO', 'VERDE', 'BIANCO')),
    a           TEXT NOT NULL CHECK (a  IN ('ROSSO', 'ARANCIONE', 'AZZURRO', 'VERDE', 'BIANCO')),
    CHECK (da <> a),

    PRIMARY KEY (accesso_id, quando),
    FOREIGN KEY (accesso_id) REFERENCES accesso(id) ON DELETE CASCADE
);