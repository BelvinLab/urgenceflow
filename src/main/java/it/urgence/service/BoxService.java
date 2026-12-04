
package it.urgence.service;

import it.urgence.exception.ElementoDuplicatoException;
import it.urgence.exception.ElementoNonTrovatoException;
import it.urgence.exception.OperazioneNonConsentitaException;
import it.urgence.model.Box;
import it.urgence.model.enums.StatoBox;
import it.urgence.model.enums.TipoBox;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 *
 * @author belvinlabs
 */
public class BoxService {
    private Map<String,Box> box = new HashMap<>();
    
    public  void aggiungi(Box b) throws ElementoDuplicatoException{
        if (box.containsKey(b.getCodice())) {
            throw new  ElementoDuplicatoException("Il box già registrato "+b.getCodice());
        }
        box.put(b.getCodice(), b);
    }
    
    public Optional<Box> trova(String codice){
        if (codice == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(box.get(codice.trim()));
    }
    
    public Box trovaObbligatorio(String codice) throws ElementoNonTrovatoException{
        return trova(codice).orElseThrow(
                () ->  new ElementoNonTrovatoException("Nessun box registrato con codice :"+codice));
    }
    
    public void elimina(String codice) throws ElementoNonTrovatoException,OperazioneNonConsentitaException{
        Box b = trovaObbligatorio(codice);
        
        if (b.getStato() == StatoBox.OCCUPATO) {
            throw new OperazioneNonConsentitaException("Impossibile eliminare un box occupato");
        }
        box.remove(b.getCodice());
    }
    
    public List<Box> tutti(){
        return box.values().stream().sorted(
                Comparator.comparing(Box::getCodice,String.CASE_INSENSITIVE_ORDER)
        ).toList();
    }
    
   public Optional<Box> cercaBoxLibero(TipoBox tipo){
       if (tipo == null) {
           return Optional.empty();
                   
       }
       return box.values().stream()
               .filter(b -> (b.getTipo() == tipo) && (b.getStato() == StatoBox.LIBERO)).findFirst();
       
   }
   
   public void ripristina(List<Box> elenco){
       this.box.clear();
       
       for (Box box1 : elenco) {
           this.box.put(box1.getCodice(), box1);
       }
   }
    
}
