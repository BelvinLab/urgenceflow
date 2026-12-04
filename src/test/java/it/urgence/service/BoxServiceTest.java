package it.urgence.service;

import static org.junit.jupiter.api.Assertions.*;

import it.urgence.exception.DatiNonValidiException;
import it.urgence.exception.ElementoDuplicatoException;
import it.urgence.exception.ElementoNonTrovatoException;
import it.urgence.exception.OperazioneNonConsentitaException;
import it.urgence.exception.UrgenceFlowException;
import it.urgence.model.Accesso;
import it.urgence.model.Box;
import it.urgence.model.Paziente;
import it.urgence.model.enums.CodiceTriage;
import it.urgence.model.enums.ModalitaArrivo;
import it.urgence.model.enums.TipoBox;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BoxServiceTest {

    private BoxService service;
    private Box visita1, visita2, rianimazione;
    private Accesso accesso;

    @BeforeEach
    void prepara() throws DatiNonValidiException {
        service = new BoxService();
        visita1 = new Box("V1", TipoBox.VISITA);
        visita2 = new Box("V2", TipoBox.VISITA);
        rianimazione = new Box("R1", TipoBox.RIANIMAZIONE);
        Paziente p = new Paziente('M', "Via Emilia 1", "RSSMRA80A15H223K",
                "Mario", "Rossi", LocalDate.of(1980, 1, 15), "3400000000");
        accesso = new Accesso(CodiceTriage.VERDE, p, LocalDateTime.now().minusMinutes(10),
                ModalitaArrivo.AUTONOMO, "Febbre");
    }

    @Test
    void unBoxAggiuntoSiTrovaPerCodice() throws UrgenceFlowException {
        service.aggiungi(visita1);

        assertEquals(visita1, service.trova("V1").orElseThrow());
        assertEquals(visita1, service.trova(" V1 ").orElseThrow());
    }

    @Test
    void trovaConCodiceNulloRestituisceVuoto() {
        assertTrue(service.trova(null).isEmpty());
    }

    @Test
    void unCodiceDuplicatoVieneRifiutato() throws UrgenceFlowException {
        service.aggiungi(visita1);

        assertThrows(ElementoDuplicatoException.class, () -> service.aggiungi(visita1));
    }

    @Test
    void trovaObbligatorioLanciaUnEccezioneSeIlBoxNonEsiste() {
        assertThrows(ElementoNonTrovatoException.class, () -> service.trovaObbligatorio("V9"));
    }

    @Test
    void tuttiRestituisceIBoxOrdinatiPerCodice() throws UrgenceFlowException {
        service.aggiungi(visita2);
        service.aggiungi(rianimazione);
        service.aggiungi(visita1);

        assertEquals(List.of(rianimazione, visita1, visita2), service.tutti());
    }

    @Test
    void cercaBoxLiberoRispettaIlTipo() throws UrgenceFlowException {
        service.aggiungi(visita1);
        service.aggiungi(rianimazione);

        assertEquals(rianimazione, service.cercaBoxLibero(TipoBox.RIANIMAZIONE).orElseThrow());
        assertTrue(service.cercaBoxLibero(TipoBox.OSSERVAZIONE).isEmpty());
        assertTrue(service.cercaBoxLibero(null).isEmpty());
    }

    @Test
    void cercaBoxLiberoSaltaIBoxOccupatiEInPulizia() throws UrgenceFlowException {
        service.aggiungi(visita1);
        service.aggiungi(visita2);
        visita1.occupa(accesso);

        assertEquals(visita2, service.cercaBoxLibero(TipoBox.VISITA).orElseThrow());

        visita1.libera();   // IN_PULIZIA: non ancora utilizzabile
        visita2.occupa(accesso);
        assertTrue(service.cercaBoxLibero(TipoBox.VISITA).isEmpty());
    }

    @Test
    void unBoxOccupatoNonSiPuoEliminare() throws UrgenceFlowException {
        service.aggiungi(visita1);
        visita1.occupa(accesso);

        assertThrows(OperazioneNonConsentitaException.class, () -> service.elimina("V1"));
        assertTrue(service.trova("V1").isPresent());
    }

    @Test
    void unBoxLiberoSiPuoEliminare() throws UrgenceFlowException {
        service.aggiungi(visita1);

        service.elimina("V1");

        assertTrue(service.trova("V1").isEmpty());
    }
}
