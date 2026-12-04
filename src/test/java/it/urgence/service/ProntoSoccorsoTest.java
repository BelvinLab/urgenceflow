package it.urgence.service;

import static org.junit.jupiter.api.Assertions.*;

import it.urgence.exception.AccessoGiaIncorsoException;
import it.urgence.exception.BoxNonDisponibileException;
import it.urgence.exception.CodaVuotaException;
import it.urgence.exception.DatiNonValidiException;
import it.urgence.exception.MedicoNonDisponibileException;
import it.urgence.exception.StatoAccessoNonValidoException;
import it.urgence.exception.UrgenceFlowException;
import it.urgence.model.Accesso;
import it.urgence.model.Box;
import it.urgence.model.Medico;
import it.urgence.model.Paziente;
import it.urgence.model.enums.CodiceTriage;
import it.urgence.model.enums.Esito;
import it.urgence.model.enums.ModalitaArrivo;
import it.urgence.model.enums.StatoAccesso;
import it.urgence.model.enums.StatoBox;
import it.urgence.model.enums.TipoBox;
import it.urgence.model.enums.Turno;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ProntoSoccorsoTest {

    // Un'ora fissa NEL PASSATO: il costruttore di Accesso rifiuta un arrivo futuro
    private static final LocalDateTime ORE_10 = LocalDateTime.of(2026, 11, 20, 10, 0);

    private ProntoSoccorso ps;
    private Paziente mario, luigi, anna, paola;
    private Box box1, box2;
    private Medico medico;

    @BeforeEach
    void prepara() throws DatiNonValidiException {
        ps = new ProntoSoccorso();
        mario = creaPaziente("RSSMRA80A15H223K", "Mario");
        luigi = creaPaziente("VRDLGU85B20H223W", "Luigi");
        anna  = creaPaziente("BRNNNA90C30H223X", "Anna");
        paola = creaPaziente("FRRPLA70D12H223Y", "Paola");
        box1 = new Box("B1", TipoBox.VISITA);
        box2 = new Box("B2", TipoBox.VISITA);
        medico = new Medico("Medicina d'urgenza", "MED-014", Turno.MATTINA,
                "BNCNDR75C10H223Z", "Andrea", "Bianchi", LocalDate.of(1975, 3, 10), "3400000001");
    }

    private Paziente creaPaziente(String codiceFiscale, String nome) throws DatiNonValidiException {
        return new Paziente('M', "Via Emilia 1", codiceFiscale,
                nome, "Rossi", LocalDate.of(1980, 1, 15), "3400000000");
    }

    // Registra un accesso per il paziente, arrivato "minuti" dopo le 10:00
    private Accesso registra(Paziente p, CodiceTriage codice, int minuti) throws UrgenceFlowException {
        return ps.registraAccesso(codice, p, ORE_10.plusMinutes(minuti),
                ModalitaArrivo.AUTONOMO, "Febbre");
    }

    // ---------- 1. Registrazione di un accesso ----------

    @Test
    void registrareUnAccessoLoMetteInCoda() throws UrgenceFlowException {
        Accesso a = registra(mario, CodiceTriage.VERDE, 0);

        assertEquals(StatoAccesso.IN_ATTESA, a.getStato());
        assertEquals(List.of(a), ps.getCodaOrdinata());
        assertTrue(mario.haAccessoInCorso());
    }

    @Test
    void ogniAccessoRiceveUnIdDiverso() throws UrgenceFlowException {
        Accesso a1 = registra(mario, CodiceTriage.VERDE, 0);
        Accesso a2 = registra(luigi, CodiceTriage.VERDE, 5);

        assertNotEquals(a1.getIdAccesso(), a2.getIdAccesso());
    }

    @Test
    void unPazienteConUnAccessoInCorsoVieneRifiutato() throws UrgenceFlowException {
        registra(mario, CodiceTriage.VERDE, 0);

        assertThrows(AccessoGiaIncorsoException.class,
                () -> registra(mario, CodiceTriage.ROSSO, 10));
        assertEquals(1, ps.getCodaOrdinata().size());
    }

    @Test
    void unPazienteDimessoPuoTornareInPronto() throws UrgenceFlowException {
        Accesso primo = registra(mario, CodiceTriage.VERDE, 0);
        ps.prendiInCarico(box1, medico, ORE_10.plusMinutes(30));
        ps.dimetti(primo, Esito.DOMICILIO, ORE_10.plusMinutes(60));

        Accesso secondo = registra(mario, CodiceTriage.BIANCO, 90);

        assertEquals(StatoAccesso.IN_ATTESA, secondo.getStato());
        assertEquals(2, mario.getStoricoAccessi().size());
    }

    // ---------- 2. Ordine della coda ----------

    @Test
    void laCodaOrdinataSegueIlCodiceEPoiLArrivo() throws UrgenceFlowException {
        Accesso bianco = registra(mario, CodiceTriage.BIANCO, 0);
        Accesso verde1 = registra(luigi, CodiceTriage.VERDE, 5);
        Accesso rosso  = registra(anna, CodiceTriage.ROSSO, 20);
        Accesso verde2 = registra(paola, CodiceTriage.VERDE, 10);

        assertEquals(List.of(rosso, verde1, verde2, bianco), ps.getCodaOrdinata());
    }

    @Test
    void prossimoInCodaEIlPiuUrgenteSenzaToglierloDallaCoda() throws UrgenceFlowException {
        registra(mario, CodiceTriage.VERDE, 0);
        Accesso arancione = registra(luigi, CodiceTriage.ARANCIONE, 10);

        assertEquals(arancione, ps.prossimoInCoda().orElseThrow());
        assertEquals(2, ps.getCodaOrdinata().size());
    }

    @Test
    void prossimoInCodaEVuotoSeNonCeNessuno() {
        assertTrue(ps.prossimoInCoda().isEmpty());
    }

    // ---------- 3. Presa in carico ----------

    @Test
    void prendereInCaricoChiamaIlPiuUrgente() throws UrgenceFlowException {
        registra(mario, CodiceTriage.VERDE, 0);
        Accesso rosso = registra(luigi, CodiceTriage.ROSSO, 10);
        LocalDateTime ora = ORE_10.plusMinutes(12);

        Accesso chiamato = ps.prendiInCarico(box1, medico, ora);

        assertEquals(rosso, chiamato);
        assertEquals(StatoAccesso.IN_CARICO, chiamato.getStato());
        assertEquals(box1, chiamato.getBox());
        assertEquals(medico, chiamato.getMedico());
    }

    @Test
    void prendereInCaricoOccupaIlBoxECaricaIlMedico() throws UrgenceFlowException {
        Accesso a = registra(mario, CodiceTriage.AZZURRO, 0);

        ps.prendiInCarico(box1, medico, ORE_10.plusMinutes(30));

        assertEquals(StatoBox.OCCUPATO, box1.getStato());
        assertEquals(a, box1.getAccessoCorrente());
        assertEquals(1, medico.getCarico());
    }

    @Test
    void prendereInCaricoSpostaLAccessoDallaCodaAgliInCarico() throws UrgenceFlowException {
        Accesso a = registra(mario, CodiceTriage.AZZURRO, 0);

        ps.prendiInCarico(box1, medico, ORE_10.plusMinutes(30));

        assertTrue(ps.getCodaOrdinata().isEmpty());
        assertEquals(List.of(a), ps.getInCarico());
    }

    @Test
    void prendereInCaricoConCodaVuotaLanciaCodaVuota() {
        assertThrows(CodaVuotaException.class,
                () -> ps.prendiInCarico(box1, medico, ORE_10));
    }

    @Test
    void unBoxOccupatoVieneRifiutatoEIlPazienteRestaInCoda() throws UrgenceFlowException {
        registra(mario, CodiceTriage.VERDE, 0);
        Accesso luigiInAttesa = registra(luigi, CodiceTriage.VERDE, 5);
        ps.prendiInCarico(box1, medico, ORE_10.plusMinutes(10));   // box1 ora è occupato

        assertThrows(BoxNonDisponibileException.class,
                () -> ps.prendiInCarico(box1, medico, ORE_10.plusMinutes(15)));
        assertEquals(List.of(luigiInAttesa), ps.getCodaOrdinata());
        assertEquals(StatoAccesso.IN_ATTESA, luigiInAttesa.getStato());
    }

    @Test
    void unBoxInPuliziaVieneRifiutato() throws UrgenceFlowException {
        Accesso a = registra(mario, CodiceTriage.VERDE, 0);
        registra(luigi, CodiceTriage.VERDE, 5);
        ps.prendiInCarico(box1, medico, ORE_10.plusMinutes(10));
        ps.dimetti(a, Esito.DOMICILIO, ORE_10.plusMinutes(40));    // box1 ora è IN_PULIZIA

        assertThrows(BoxNonDisponibileException.class,
                () -> ps.prendiInCarico(box1, medico, ORE_10.plusMinutes(45)));
        assertEquals(1, ps.getCodaOrdinata().size());
    }

    @Test
    void unMedicoCon3PazientiVieneRifiutatoEIlPazienteRestaInCoda() throws UrgenceFlowException {
        registra(mario, CodiceTriage.VERDE, 0);
        registra(luigi, CodiceTriage.VERDE, 1);
        registra(anna, CodiceTriage.VERDE, 2);
        Accesso paolaInAttesa = registra(paola, CodiceTriage.VERDE, 3);
        ps.prendiInCarico(box1, medico, ORE_10.plusMinutes(10));
        ps.prendiInCarico(box2, medico, ORE_10.plusMinutes(10));
        ps.prendiInCarico(new Box("B3", TipoBox.VISITA), medico, ORE_10.plusMinutes(10));

        Box box4 = new Box("B4", TipoBox.VISITA);
        assertThrows(MedicoNonDisponibileException.class,
                () -> ps.prendiInCarico(box4, medico, ORE_10.plusMinutes(15)));
        assertEquals(List.of(paolaInAttesa), ps.getCodaOrdinata());
        assertEquals(StatoBox.LIBERO, box4.getStato());
        assertEquals(3, medico.getCarico());
    }

    // ---------- 4. Rivalutazione del triage ----------

    @Test
    void rivalutareUnAccessoInCodaLoRiordina() throws UrgenceFlowException {
        Accesso verde = registra(mario, CodiceTriage.VERDE, 0);
        Accesso azzurro = registra(luigi, CodiceTriage.AZZURRO, 10);

        ps.rivaluta(verde, CodiceTriage.ARANCIONE, ORE_10.plusMinutes(20));

        assertEquals(CodiceTriage.ARANCIONE, verde.getCodice());
        assertEquals(List.of(verde, azzurro), ps.getCodaOrdinata());
        assertEquals(verde, ps.prossimoInCoda().orElseThrow());
    }

    @Test
    void rivalutareNonDuplicaLAccessoInCoda() throws UrgenceFlowException {
        Accesso a = registra(mario, CodiceTriage.VERDE, 0);

        ps.rivaluta(a, CodiceTriage.ROSSO, ORE_10.plusMinutes(5));

        assertEquals(List.of(a), ps.getCodaOrdinata());
    }

    @Test
    void rivalutareRegistraLoStorico() throws UrgenceFlowException {
        Accesso a = registra(mario, CodiceTriage.VERDE, 0);

        ps.rivaluta(a, CodiceTriage.ROSSO, ORE_10.plusMinutes(5));

        assertEquals(1, a.getStoricoTriage().size());
        assertEquals(CodiceTriage.VERDE, a.getStoricoTriage().get(0).da());
        assertEquals(CodiceTriage.ROSSO, a.getStoricoTriage().get(0).a());
    }

    @Test
    void rivalutareUnAccessoGiaInCaricoVieneRifiutato() throws UrgenceFlowException {
        Accesso a = registra(mario, CodiceTriage.VERDE, 0);
        ps.prendiInCarico(box1, medico, ORE_10.plusMinutes(10));

        assertThrows(StatoAccessoNonValidoException.class,
                () -> ps.rivaluta(a, CodiceTriage.ROSSO, ORE_10.plusMinutes(20)));
        assertEquals(CodiceTriage.VERDE, a.getCodice());
        assertTrue(ps.getCodaOrdinata().isEmpty());
    }

    // ---------- 5. Dimissione ----------

    @Test
    void dimettereConcludeLAccessoELiberaLeRisorse() throws UrgenceFlowException {
        Accesso a = registra(mario, CodiceTriage.AZZURRO, 0);
        ps.prendiInCarico(box1, medico, ORE_10.plusMinutes(30));

        ps.dimetti(a, Esito.RICOVERO, ORE_10.plusMinutes(90));

        assertEquals(StatoAccesso.CONCLUSO, a.getStato());
        assertEquals(Esito.RICOVERO, a.getEsito());
        assertEquals(StatoBox.IN_PULIZIA, box1.getStato());
        assertNull(box1.getAccessoCorrente());
        assertEquals(0, medico.getCarico());
        assertTrue(ps.getInCarico().isEmpty());
        assertEquals(List.of(a), ps.getConclusi());
        assertFalse(mario.haAccessoInCorso());
    }

    @Test
    void dimettereUnAccessoAncoraInCodaVieneRifiutato() throws UrgenceFlowException {
        Accesso a = registra(mario, CodiceTriage.VERDE, 0);

        assertThrows(StatoAccessoNonValidoException.class,
                () -> ps.dimetti(a, Esito.DOMICILIO, ORE_10.plusMinutes(10)));
        assertEquals(List.of(a), ps.getCodaOrdinata());
    }

    @Test
    void dimettereDueVolteVieneRifiutato() throws UrgenceFlowException {
        Accesso a = registra(mario, CodiceTriage.VERDE, 0);
        ps.prendiInCarico(box1, medico, ORE_10.plusMinutes(10));
        ps.dimetti(a, Esito.DOMICILIO, ORE_10.plusMinutes(40));

        assertThrows(StatoAccessoNonValidoException.class,
                () -> ps.dimetti(a, Esito.DOMICILIO, ORE_10.plusMinutes(50)));
        assertEquals(1, ps.getConclusi().size());
    }

    @Test
    void leListeRestituiteNonSonoModificabili() throws UrgenceFlowException {
        registra(mario, CodiceTriage.VERDE, 0);

        assertThrows(UnsupportedOperationException.class, () -> ps.getCodaOrdinata().clear());
        assertThrows(UnsupportedOperationException.class, () -> ps.getInCarico().clear());
        assertThrows(UnsupportedOperationException.class, () -> ps.getConclusi().clear());
    }

    // ---------- 6. Allerte di attesa ----------

    @Test
    void pazientiOltreAttesaTrovaSoloChiHaSuperatoIlMassimo() throws UrgenceFlowException {
        Accesso arancione = registra(mario, CodiceTriage.ARANCIONE, 0);   // max 15 min
        registra(luigi, CodiceTriage.VERDE, 0);                            // max 120 min

        List<Accesso> inRitardo = ps.pazientiOltreAttesa(ORE_10.plusMinutes(30));

        assertEquals(List.of(arancione), inRitardo);
    }

    @Test
    void pazientiOltreAttesaSonoOrdinatiPerPriorita() throws UrgenceFlowException {
        Accesso bianco = registra(mario, CodiceTriage.BIANCO, 0);          // max 240 min
        Accesso arancione = registra(luigi, CodiceTriage.ARANCIONE, 60);   // max 15 min

        List<Accesso> inRitardo = ps.pazientiOltreAttesa(ORE_10.plusMinutes(300));

        assertEquals(List.of(arancione, bianco), inRitardo);
    }

    @Test
    void unPazienteInCaricoNonEPiuInAllerta() throws UrgenceFlowException {
        registra(mario, CodiceTriage.ARANCIONE, 0);
        ps.prendiInCarico(box1, medico, ORE_10.plusMinutes(5));

        assertTrue(ps.pazientiOltreAttesa(ORE_10.plusMinutes(60)).isEmpty());
    }

    @Test
    void nessunaAllertaSeLaCodaEVuota() {
        assertTrue(ps.pazientiOltreAttesa(ORE_10).isEmpty());
    }
}
