package it.urgence.service;

import static org.junit.jupiter.api.Assertions.*;

import it.urgence.exception.DatiNonValidiException;
import it.urgence.exception.ElementoDuplicatoException;
import it.urgence.exception.ElementoNonTrovatoException;
import it.urgence.exception.OperazioneNonConsentitaException;
import it.urgence.exception.UrgenceFlowException;
import it.urgence.model.Accesso;
import it.urgence.model.Paziente;
import it.urgence.model.enums.CodiceTriage;
import it.urgence.model.enums.ModalitaArrivo;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PazienteServiceTest {

    private PazienteService service;
    private Paziente mario, luigi, anna;

    @BeforeEach
    void prepara() throws DatiNonValidiException {
        service = new PazienteService();
        mario = new Paziente('M', "Via Emilia 1", "RSSMRA80A15H223K",
                "Mario", "Rossi", LocalDate.of(1980, 1, 15), "3400000000");
        luigi = new Paziente('M', "Via Po 2", "VRDLGU85B20H223W",
                "Luigi", "Verdi", LocalDate.of(1985, 2, 20), "3400000002");
        anna = new Paziente('F', "Via Roma 3", "BRNNNA90C30H223X",
                "Anna", "Bruni", LocalDate.of(1990, 3, 30), "3400000003");
    }

    @Test
    void unPazienteRegistratoSiTrovaPerCodiceFiscale() throws UrgenceFlowException {
        service.registra(mario);

        assertEquals(mario, service.trova("RSSMRA80A15H223K").orElseThrow());
    }

    @Test
    void laRicercaPerCodiceFiscaleIgnoraMaiuscoleESpazi() throws UrgenceFlowException {
        service.registra(mario);

        assertTrue(service.trova("  rssmra80a15h223k ").isPresent());
    }

    @Test
    void trovaConCodiceNulloOSconosciutoRestituisceVuoto() throws UrgenceFlowException {
        service.registra(mario);

        assertTrue(service.trova(null).isEmpty());
        assertTrue(service.trova("XXXXXX00X00X000X").isEmpty());
    }

    @Test
    void registrareDueVolteLoStessoPazienteVieneRifiutato() throws UrgenceFlowException {
        service.registra(mario);

        assertThrows(ElementoDuplicatoException.class, () -> service.registra(mario));
        assertEquals(1, service.tutti().size());
    }

    @Test
    void trovaObbligatorioLanciaUnEccezioneSeIlPazienteNonEsiste() {
        assertThrows(ElementoNonTrovatoException.class,
                () -> service.trovaObbligatorio("RSSMRA80A15H223K"));
    }

    @Test
    void tuttiRestituisceIPazientiInOrdineAlfabetico() throws UrgenceFlowException {
        service.registra(luigi);   // Verdi
        service.registra(mario);   // Rossi
        service.registra(anna);    // Bruni

        assertEquals(List.of(anna, mario, luigi), service.tutti());
    }

    @Test
    void cercaTrovaPerNomeSenzaBadareAlleMaiuscole() throws UrgenceFlowException {
        service.registra(mario);
        service.registra(luigi);
        service.registra(anna);

        assertEquals(List.of(mario), service.cerca("ROSSI"));
        assertEquals(List.of(luigi), service.cerca("luig"));
    }

    @Test
    void cercaTrovaAnchePerCodiceFiscale() throws UrgenceFlowException {
        service.registra(mario);
        service.registra(luigi);

        assertEquals(List.of(luigi), service.cerca("vrdlgu"));
    }

    @Test
    void cercaConTestoNulloRestituisceUnaListaVuota() throws UrgenceFlowException {
        service.registra(mario);

        assertTrue(service.cerca(null).isEmpty());
    }

    @Test
    void eliminareUnPazienteSenzaAccessiLoRimuove() throws UrgenceFlowException {
        service.registra(mario);

        service.elimina("RSSMRA80A15H223K");

        assertTrue(service.trova("RSSMRA80A15H223K").isEmpty());
    }

    @Test
    void eliminareUnPazienteConUnAccessoInCorsoVieneRifiutato() throws UrgenceFlowException {
        service.registra(mario);
        Accesso a = new Accesso(CodiceTriage.VERDE, mario, LocalDateTime.now().minusMinutes(10),
                ModalitaArrivo.AUTONOMO, "Febbre");
        mario.aggiungiAccesso(a);

        assertThrows(OperazioneNonConsentitaException.class,
                () -> service.elimina("RSSMRA80A15H223K"));
        assertTrue(service.trova("RSSMRA80A15H223K").isPresent());
    }

    @Test
    void eliminareUnPazienteInesistenteVieneRifiutato() {
        assertThrows(ElementoNonTrovatoException.class,
                () -> service.elimina("RSSMRA80A15H223K"));
    }
}
