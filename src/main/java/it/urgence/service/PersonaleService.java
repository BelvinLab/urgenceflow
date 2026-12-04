package it.urgence.service;
import it.urgence.exception.ElementoDuplicatoException;
import it.urgence.exception.ElementoNonTrovatoException;
import it.urgence.exception.OperazioneNonConsentitaException;
import it.urgence.model.Infermiere;
import it.urgence.model.Medico;
import it.urgence.model.Personale;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class PersonaleService {

    private final Map<String, Personale> membri = new HashMap<>();

    public void aggiungi(Personale p) throws ElementoDuplicatoException {
        if (membri.containsKey(p.getMatricola())) {
            throw new ElementoDuplicatoException("Matricola già registrata: " + p.getMatricola());
        }
        membri.put(p.getMatricola(), p);
    }

    public Optional<Personale> trova(String matricola) {
        if (matricola == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(membri.get(matricola.trim()));
    }

    public Personale trovaObbligatorio(String matricola) throws ElementoNonTrovatoException {
        return trova(matricola).orElseThrow(
                () -> new ElementoNonTrovatoException("Nessun membro del personale con matricola " + matricola));
    }

    public void elimina(String matricola) throws ElementoNonTrovatoException, OperazioneNonConsentitaException {
        Personale p = trovaObbligatorio(matricola);
        if (p instanceof Medico m && m.getCarico() > 0) {
            throw new OperazioneNonConsentitaException(
                    "Impossibile eliminare un medico che segue dei pazienti");
        }
        membri.remove(p.getMatricola());
    }

    public List<Medico> medici() {
        return membri.values().stream()
                .filter(p -> p instanceof Medico)
                .map(p -> (Medico) p)
                .toList();
    }

    public List<Infermiere> infermieri() {
        return membri.values().stream()
                .filter(p -> p instanceof Infermiere)
                .map(p -> (Infermiere) p)
                .toList();
    }

    public Optional<Medico> cercaMedicoDisponibile() {
        return medici().stream()
                .filter(Medico::isDisponibile)
                .min(Comparator.comparingInt(Medico::getCarico));
    }
    
    public List<Personale> tutti(){
        return membri.values().stream().toList();
    }
    
    public void ripristina(List<Personale> elenco){
        membri.clear();
        for (Personale personale : elenco) {
            membri.put(personale.getMatricola(), personale);
        }
    }
}