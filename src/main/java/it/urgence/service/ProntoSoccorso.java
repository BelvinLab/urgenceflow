package it.urgence.service;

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
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.PriorityQueue;
import java.util.stream.Stream;

/**
 *
 * @author belvinlabs
 */
public class ProntoSoccorso {

    private final PriorityQueue<Accesso> coda = new PriorityQueue<>();
    private final List<Accesso> inCarico = new ArrayList<>();
    private final List<Accesso> conclusi = new ArrayList<>();
    private int prossimoId = 1;

    public Accesso registraAccesso(CodiceTriage codice, Paziente p,
            LocalDateTime arrivo, ModalitaArrivo modalita,
            String sintomi) throws AccessoGiaIncorsoException, DatiNonValidiException {

        if(p.haAccessoInCorso()) {
            throw new AccessoGiaIncorsoException(p.getAccessoInCorso().get());
        }
        
        Accesso accesso = new Accesso(codice, p, arrivo, modalita, sintomi);
        accesso.assegnaId(prossimoId++);
        p.aggiungiAccesso(accesso);
        coda.add(accesso);
        return accesso;

    }

    public Optional<Accesso> prossimoInCoda() {
        return Optional.ofNullable(coda.peek());
    }

    public Accesso prendiInCarico(Box box, Medico medico, LocalDateTime ora) throws UrgenceFlowException {

        if (coda.isEmpty()) {
            throw new CodaVuotaException("Nessun paziente in attesa");
        }
        if (!box.isLibero()) {
            throw new BoxNonDisponibileException(box, box.getStato());
        }
        if (!medico.isDisponibile()) {
            throw new MedicoNonDisponibileException(medico);
        }

        Accesso a = coda.poll();
        medico.assegna(a);
        a.prendiInCarico(box, medico, ora);
        box.occupa(a);
        

        inCarico.add(a);
        return a;
    }
    
    public void rivaluta(Accesso accesso, CodiceTriage nuovo,LocalDateTime ora ) throws StatoAccessoNonValidoException{
        
        if (!coda.remove(accesso)) {
            throw new StatoAccessoNonValidoException(accesso, "Accesso non presente nella coda");
        }
        accesso.rivaluta(nuovo);
        coda.add(accesso);
    }
    
    public void dimetti(Accesso accesso , Esito esito, LocalDateTime ora) throws  StatoAccessoNonValidoException{
        
        if (!inCarico.contains(accesso)) {
            throw new StatoAccessoNonValidoException(accesso, "Questo accesso non è stato preso in carico");
        }
        
        Box b = accesso.getBox();
        Medico med = accesso.getMedico();
        accesso.dimetti(esito);
        b.libera();
        med.rilascia(accesso);
        inCarico.remove(accesso);
        conclusi.add(accesso);
                
    }
    
    public List<Accesso> getCodaOrdinata(){
        return coda.stream().sorted().toList();
    }
    public List<Accesso> getInCarico(){
        return List.copyOf(inCarico);
    }
    public List<Accesso> getConclusi(){
        return List.copyOf(conclusi);
    }
    
    public List<Accesso> pazientiOltreAttesa(LocalDateTime ora){
        return coda.stream()
               .filter(a->a.isOltreAttesaMassima(ora))
               .sorted()
               .toList();
    }
    
    public void ripristina(List<Accesso> inCoda, List<Accesso> inCarico, List<Accesso> conclusi) {
    this.coda.clear();
    this.coda.addAll(inCoda);

    this.inCarico.clear();
    this.inCarico.addAll(inCarico);

    this.conclusi.clear();
    this.conclusi.addAll(conclusi);

    this.prossimoId = Stream.of(inCoda, inCarico, conclusi)
            .flatMap(List::stream)
            .mapToInt(Accesso::getId)
            .max()
            .orElse(0) + 1;
}
}
