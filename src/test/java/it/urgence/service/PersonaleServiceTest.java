package it.urgence.service;

import static org.junit.jupiter.api.Assertions.*;

import it.urgence.exception.DatiNonValidiException;
import it.urgence.exception.ElementoDuplicatoException;
import it.urgence.exception.ElementoNonTrovatoException;
import it.urgence.exception.OperazioneNonConsentitaException;
import it.urgence.exception.UrgenceFlowException;
import it.urgence.model.Accesso;
import it.urgence.model.Infermiere;
import it.urgence.model.Medico;
import it.urgence.model.Paziente;
import it.urgence.model.enums.CodiceTriage;
import it.urgence.model.enums.ModalitaArrivo;
import it.urgence.model.enums.Turno;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PersonaleServiceTest {

    private PersonaleService service;
    private Medico bianchi, neri;
    private Infermiere gialli;

    @BeforeEach
    void prepara() throws DatiNonValidiException {
        service = new PersonaleService();
        bianchi = new Medico("Medicina d'urgenza", "MED-014", Turno.MATTINA,
                "BNCNDR75C10H223Z", "Andrea", "Bianchi", LocalDate.of(1975, 3, 10), "3400000001");
        neri = new Medico("Cardiologia", "MED-020", Turno.NOTTE,
                "NRELRA78D50H223A", "Laura", "Neri", LocalDate.of(1978, 4, 10), "3400000004");
        gialli = new Infermiere("Triage", "INF-003", Turno.POMERIGGIO,
                "GLLSRA88E55H223B", "Sara", "Gialli", LocalDate.of(1988, 5, 15), "3400000005");
    }

    // Un accesso in attesa per un paziente nuovo (codice fiscale diverso ogni volta)
    private Accesso nuovoAccesso(String codiceFiscale) throws DatiNonValidiException {
        Paziente p = new Paziente('M', "Via Emilia 1", codiceFiscale,
                "Mario", "Rossi", LocalDate.of(1980, 1, 15), "3400000000");
        return new Accesso(CodiceTriage.VERDE, p, LocalDateTime.now().minusMinutes(10),
                ModalitaArrivo.AUTONOMO, "Febbre");
    }

    @Test
    void unMembroAggiuntoSiTrovaPerMatricola() throws UrgenceFlowException {
        service.aggiungi(bianchi);

        assertEquals(bianchi, service.trova("MED-014").orElseThrow());
        assertEquals(bianchi, service.trova(" MED-014 ").orElseThrow());
    }

    @Test
    void trovaConMatricolaNullaRestituisceVuoto() {
        assertTrue(service.trova(null).isEmpty());
    }

    @Test
    void unaMatricolaDuplicataVieneRifiutata() throws UrgenceFlowException {
        service.aggiungi(bianchi);

        assertThrows(ElementoDuplicatoException.class, () -> service.aggiungi(bianchi));
    }

    @Test
    void trovaObbligatorioLanciaUnEccezioneSeLaMatricolaNonEsiste() {
        assertThrows(ElementoNonTrovatoException.class,
                () -> service.trovaObbligatorio("MED-999"));
    }

    @Test
    void mediciEInfermieriSonoSeparati() throws UrgenceFlowException {
        service.aggiungi(bianchi);
        service.aggiungi(gialli);
        service.aggiungi(neri);

        List<Medico> medici = service.medici();
        assertEquals(2, medici.size());
        assertTrue(medici.containsAll(List.of(bianchi, neri)));
        assertEquals(List.of(gialli), service.infermieri());
    }

    @Test
    void ilMedicoDisponibileEQuelloMenoCarico() throws UrgenceFlowException {
        service.aggiungi(bianchi);
        service.aggiungi(neri);
        bianchi.assegna(nuovoAccesso("RSSMRA80A15H223K"));
        bianchi.assegna(nuovoAccesso("VRDLGU85B20H223W"));
        neri.assegna(nuovoAccesso("BRNNNA90C30H223X"));

        assertEquals(neri, service.cercaMedicoDisponibile().orElseThrow());
    }

    @Test
    void nessunMedicoDisponibileSeSonoTuttiAlCompleto() throws UrgenceFlowException {
        service.aggiungi(bianchi);
        bianchi.assegna(nuovoAccesso("RSSMRA80A15H223K"));
        bianchi.assegna(nuovoAccesso("VRDLGU85B20H223W"));
        bianchi.assegna(nuovoAccesso("BRNNNA90C30H223X"));

        assertTrue(service.cercaMedicoDisponibile().isEmpty());
    }

    @Test
    void nessunMedicoDisponibileSeCiSonoSoloInfermieri() throws UrgenceFlowException {
        service.aggiungi(gialli);

        assertTrue(service.cercaMedicoDisponibile().isEmpty());
    }

    @Test
    void unMedicoCheSegueDeiPazientiNonSiPuoEliminare() throws UrgenceFlowException {
        service.aggiungi(bianchi);
        bianchi.assegna(nuovoAccesso("RSSMRA80A15H223K"));

        assertThrows(OperazioneNonConsentitaException.class, () -> service.elimina("MED-014"));
        assertTrue(service.trova("MED-014").isPresent());
    }

    @Test
    void unMedicoLiberoEUnInfermiereSiPossonoEliminare() throws UrgenceFlowException {
        service.aggiungi(bianchi);
        service.aggiungi(gialli);

        service.elimina("MED-014");
        service.elimina("INF-003");

        assertTrue(service.medici().isEmpty());
        assertTrue(service.infermieri().isEmpty());
    }
}
