
package it.urgence;

import it.urgence.exception.PersistenzaException;
import it.urgence.exception.UrgenceFlowException;
import it.urgence.model.Accesso;
import it.urgence.model.Box;
import it.urgence.model.Infermiere;
import it.urgence.model.Medico;
import it.urgence.model.Paziente;
import it.urgence.model.enums.CodiceTriage;
import it.urgence.model.enums.Esito;
import it.urgence.model.enums.ModalitaArrivo;
import it.urgence.model.enums.TipoBox;
import it.urgence.model.enums.Turno;
import it.urgence.service.BackupService;
import it.urgence.service.BoxService;
import it.urgence.service.PazienteService;
import it.urgence.service.PersonaleService;
import it.urgence.service.ProntoSoccorso;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 *
 * @author belvinlabs
 */
public class Simulazione {
    
    private static final LocalDateTime GIORNO = LocalDateTime.of(2026,12,1,0,0);
    
    public static LocalDateTime alle(int ora,int min){
        return GIORNO.withHour(ora).withMinute(min);
    }
    
    public static void stampaCoda(String titolo, ProntoSoccorso ps){
        System.err.println("\n==="+titolo+"===");
        List<Accesso> accessi = ps.getCodaOrdinata();
        
        if (accessi.isEmpty()) {
            System.out.println("Nessun paziente in attesa");
            return;
        }
        int pos = 1;
        for (Accesso accesso : accessi) {
            
            System.out.printf("%d. %-10s %-20s arrivo %s  %s%n",
                    pos++,
                    accesso.getCodice(),
                    accesso.getPaziente().getNomeCompleto(),
                    accesso.getArrivo().toLocalTime(),
                    accesso.getSintomo());
        }
    }
    
    public static void main(String[] args) {
        PersonaleService personaleService = new PersonaleService();
        PazienteService pazienteService = new PazienteService();
        BoxService boxService = new BoxService();
        ProntoSoccorso ps = new ProntoSoccorso();
        BackupService backupService = new BackupService(personaleService, pazienteService, boxService, ps);
 
        try {
            Medico bianchi = new Medico("Medicina d'urgenza", "MED-014", Turno.MATTINA,
                    "BNCNDR75C10H223Z", "Andrea", "Bianchi", LocalDate.of(1975, 3, 10), "3400000001");
            Medico romano = new Medico("Medicina d'urgenza", "MED-022", Turno.MATTINA,
                    "RMNCHR82E45H223W", "Chiara", "Romano", LocalDate.of(1982, 5, 5), "3400000002");
            Medico greco = new Medico("Anestesia e rianimazione", "MED-031", Turno.MATTINA,
                    "GRCPTR70H12H223Q", "Pietro", "Greco", LocalDate.of(1970, 6, 12), "3400000003");

            Infermiere ferri = new Infermiere("Triage", "INF-105", Turno.MATTINA,
                    "FRRMRT88L50H223T", "Marta", "Ferri", LocalDate.of(1988, 7, 10), "3400000004");
            Infermiere russo = new Infermiere("Area box", "INF-112", Turno.MATTINA,
                    "RSSDVD90M20H223U", "Davide", "Russo", LocalDate.of(1990, 8, 20), "3400000005");

            personaleService.aggiungi(bianchi);
            personaleService.aggiungi(romano);
            personaleService.aggiungi(greco);
            personaleService.aggiungi(ferri);
            personaleService.aggiungi(russo);

            boxService.aggiungi(new Box("R1", TipoBox.RIANIMAZIONE));
            boxService.aggiungi(new Box("B1", TipoBox.VISITA));
            boxService.aggiungi(new Box("B2", TipoBox.VISITA));
            boxService.aggiungi(new Box("O1", TipoBox.OSSERVAZIONE));
            
            // 2. Arrivi tra le 8:50 e le 10:00
            Paziente caruso = new Paziente('F', "Via Roma 12", "CRSNNA98B60H223V",
                    "Anna", "Caruso", LocalDate.of(1998, 2, 20), "3400000011");
            Paziente conti = new Paziente('F', "Viale Umberto I 4", "CNTGLI92D45H223L",
                    "Giulia", "Conti", LocalDate.of(1992, 4, 5), "3400000012");
            Paziente lombardi = new Paziente('F', "Via Emilia 88", "LMBSRA07A41H223X",
                    "Sara", "Lombardi", LocalDate.of(2007, 1, 1), "3400000013");
            Paziente ferraro = new Paziente('M', "Via Gorizia 3", "FRRPLA81C12H223Y",
                    "Paolo", "Ferraro", LocalDate.of(1981, 3, 12), "3400000014");
            Paziente moretti = new Paziente('M', "Corso Garibaldi 20", "MRTLRT48A01H223Q",
                    "Alberto", "Moretti", LocalDate.of(1948, 1, 1), "3400000015");
            Paziente esposito = new Paziente('M', "Via Emilia 120", "SPSLCU59M12H223K",
                    "Luca", "Esposito", LocalDate.of(1959, 8, 12), "3400000016");

            for (Paziente p : List.of(caruso, conti, lombardi, ferraro, moretti, esposito)) {
                pazienteService.registra(p);
            }

            ps.registraAccesso(CodiceTriage.VERDE, caruso, alle(8, 52),
                    ModalitaArrivo.AUTONOMO, "Distorsione caviglia");
            ps.registraAccesso(CodiceTriage.AZZURRO, conti, alle(9, 28),
                    ModalitaArrivo.AUTONOMO, "Trauma polso destro");
            ps.registraAccesso(CodiceTriage.BIANCO, lombardi, alle(9, 44),
                    ModalitaArrivo.AUTONOMO, "Mal di gola");
            Accesso accessoFerraro = ps.registraAccesso(CodiceTriage.VERDE, ferraro, alle(9, 50),
                    ModalitaArrivo.AUTONOMO, "Ferita alla mano");
           Accesso a = ps.registraAccesso(CodiceTriage.ROSSO, moretti, alle(9, 55),
                    ModalitaArrivo.AMBULANZA, "Dolore toracico acuto");
            ps.registraAccesso(CodiceTriage.ARANCIONE, esposito, alle(9, 58),
                    ModalitaArrivo.AMBULANZA, "Dispnea");
            
           stampaCoda("Coda alle 10:00", ps);
           
            ps.prendiInCarico(boxService.cercaBoxLibero(TipoBox.VISITA).get(), personaleService.cercaMedicoDisponibile().get(), alle(10, 5));
            ps.prendiInCarico(boxService.cercaBoxLibero(TipoBox.OSSERVAZIONE).get(), personaleService.cercaMedicoDisponibile().get(), alle(10, 5));
            ps.prendiInCarico(boxService.cercaBoxLibero(TipoBox.VISITA).get(), personaleService.cercaMedicoDisponibile().get(), alle(10, 5));
            ps.rivaluta(accessoFerraro, CodiceTriage.ARANCIONE, alle(10, 10));
            
            stampaCoda("Coda alle 10:10", ps);
            
            ps.dimetti(a, Esito.DOMICILIO, alle(10, 30));
            System.out.println("Ora il box "+a.getBox().getCodice()+ " è "+ a.getBox().getStato());
            
            System.out.println("Alle 11:00: allerte (Pazienti oltre l'attesa)");
            for (Accesso accesso : ps.pazientiOltreAttesa(alle(11, 0))) {
                System.out.println(accesso.getPaziente().getNomeCompleto()+" "+accesso.getCodice() +" "+accesso.getMinutiDiRitardo(alle(11, 0)) );
            }
            
            try {
                ps.registraAccesso(CodiceTriage.ROSSO, conti, GIORNO, ModalitaArrivo.AMBULANZA, "Mal di testa");
            } catch (UrgenceFlowException e) {
                System.out.println("\n[Errore previsto] " + e.getMessage());
            }
            
            Path path = Path.of("data","Simulazione.json");
            Files.createDirectories(path.getParent());
            backupService.salvaBackup(path);
            System.out.println("\nBackup esportato in " + path.toAbsolutePath());
            
            
            
        } catch (UrgenceFlowException | PersistenzaException e) {
            System.err.println("Errore inatteso: " + e.getMessage());
        } catch (java.io.IOException e) {
            System.err.println("Impossibile creare la cartella data: " + e.getMessage());
        }

    }

}
