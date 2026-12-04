package it.urgence.service;

import static org.junit.jupiter.api.Assertions.*;

import it.urgence.exception.PersistenzaException;
import it.urgence.exception.UrgenceFlowException;
import it.urgence.model.Accesso;
import it.urgence.model.Box;
import it.urgence.model.Medico;
import it.urgence.model.Paziente;
import it.urgence.model.enums.CodiceTriage;
import it.urgence.model.enums.ModalitaArrivo;
import it.urgence.model.enums.StatoBox;
import it.urgence.model.enums.TipoBox;
import it.urgence.model.enums.Turno;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class BackupServiceTest {

    private static final LocalDateTime ORE_10 = LocalDateTime.of(2026, 11, 20, 10, 0);

    @TempDir
    Path cartella;              // dossier temporaire créé et supprimé par JUnit

    private Path file;

    // Les services "d'origine", qui contiennent les données à sauvegarder
    private PersonaleService personaleService;
    private PazienteService pazienteService;
    private BoxService boxService;
    private ProntoSoccorso prontoSoccorso;
    private BackupService backup;

    private Paziente mario;
    private Medico bianchi;
    private Box b1;

    @BeforeEach
    void prepara() throws UrgenceFlowException {
        file = cartella.resolve("backup.json");

        personaleService = new PersonaleService();
        pazienteService = new PazienteService();
        boxService = new BoxService();
        prontoSoccorso = new ProntoSoccorso();
        backup = new BackupService(personaleService, pazienteService, boxService, prontoSoccorso);

        mario = new Paziente('M', "Via Emilia 1", "RSSMRA80A15H223K",
                "Mario", "Rossi", LocalDate.of(1980, 1, 15), "3400000000");
        bianchi = new Medico("Medicina d'urgenza", "MED-014", Turno.MATTINA,
                "BNCNDR75C10H223Z", "Andrea", "Bianchi", LocalDate.of(1975, 3, 10), "3400000001");
        b1 = new Box("B1", TipoBox.VISITA);

        pazienteService.registra(mario);
        personaleService.aggiungi(bianchi);
        boxService.aggiungi(b1);
    }

    // Crée des services VIDES et restaure le fichier dedans :
    // on prouve ainsi que les données viennent bien du fichier, et pas de la mémoire.
    private BackupService servizieVuotiRipristinati() {
        personaleService = new PersonaleService();
        pazienteService = new PazienteService();
        boxService = new BoxService();
        prontoSoccorso = new ProntoSoccorso();
        BackupService nuovo = new BackupService(personaleService, pazienteService, boxService, prontoSoccorso);
        nuovo.ripristinaBackup(file);
        return nuovo;
    }

    @Test
    void salvareERipristinareRestituisceGliStessiDati() throws UrgenceFlowException{
        prontoSoccorso.registraAccesso(CodiceTriage.VERDE, mario, ORE_10,
                ModalitaArrivo.AUTONOMO, "Febbre");
        backup.salvaBackup(file);
        

        servizieVuotiRipristinati();

        assertEquals(1, pazienteService.tutti().size());
        assertEquals(1, personaleService.tutti().size());
        assertEquals(1, boxService.tutti().size());
        assertEquals(1, prontoSoccorso.getCodaOrdinata().size());
        assertEquals("RSSMRA80A15H223K",
                prontoSoccorso.getCodaOrdinata().get(0).getPaziente().getCodiceFiscale());
        assertEquals(CodiceTriage.VERDE, prontoSoccorso.getCodaOrdinata().get(0).getCodice());
    }

    @Test
    void ilRipristinoConservaILegamiTraOggetti() throws UrgenceFlowException {
        prontoSoccorso.registraAccesso(CodiceTriage.VERDE, mario, ORE_10,
                ModalitaArrivo.AUTONOMO, "Febbre");
        backup.salvaBackup(file);

        servizieVuotiRipristinati();

        Paziente pazienteDelServizio = pazienteService.trova("RSSMRA80A15H223K").orElseThrow();
        Accesso accessoInCoda = prontoSoccorso.getCodaOrdinata().get(0);

        // assertSame : MÊME objet en mémoire, pas seulement des données égales
        assertSame(pazienteDelServizio, accessoInCoda.getPaziente());
        assertSame(accessoInCoda, pazienteDelServizio.getStoricoAccessi().get(0));
    }

    @Test
    void unAccessoInCaricoVieneRipristinatoConBoxEMedico() throws UrgenceFlowException {
        prontoSoccorso.registraAccesso(CodiceTriage.AZZURRO, mario, ORE_10,
                ModalitaArrivo.AUTONOMO, "Trauma polso");
        prontoSoccorso.prendiInCarico(b1, bianchi, ORE_10.plusMinutes(15));
        backup.salvaBackup(file);

        servizieVuotiRipristinati();

        Accesso inCarico = prontoSoccorso.getInCarico().get(0);
        Box boxRipristinato = boxService.trova("B1").orElseThrow();
        Medico medicoRipristinato = personaleService.medici().get(0);

        assertEquals(StatoBox.OCCUPATO, boxRipristinato.getStato());
        assertSame(boxRipristinato, inCarico.getBox());
        assertSame(medicoRipristinato, inCarico.getMedico());
        assertEquals(1, medicoRipristinato.getCarico());
    }

    @Test
    void dopoIlRipristinoINuoviIdNonSiRipetono() throws UrgenceFlowException {
        Accesso primo = prontoSoccorso.registraAccesso(CodiceTriage.VERDE, mario, ORE_10,
                ModalitaArrivo.AUTONOMO, "Febbre");
        backup.salvaBackup(file);

        servizieVuotiRipristinati();

        Paziente giulia = new Paziente('F', "Via Roma 2", "CNTGLI92D45H223L",
                "Giulia", "Conti", LocalDate.of(1992, 4, 5), "3400000002");
        pazienteService.registra(giulia);
        Accesso secondo = prontoSoccorso.registraAccesso(CodiceTriage.BIANCO, giulia,
                ORE_10.plusMinutes(5), ModalitaArrivo.AUTONOMO, "Mal di gola");

        assertNotEquals(primo.getId(), secondo.getId());
        assertEquals(primo.getId() + 1, secondo.getId());
    }

    @Test
    void unFileInesistenteLanciaPersistenzaException() {
        Path inesistente = cartella.resolve("non-esiste.json");

        assertThrows(PersistenzaException.class, () -> backup.ripristinaBackup(inesistente));
    }
}