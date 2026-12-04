package it.urgence.service;
import it.urgence.exception.ElementoDuplicatoException;
import it.urgence.exception.ElementoNonTrovatoException;
import it.urgence.exception.OperazioneNonConsentitaException;
import it.urgence.model.Paziente;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class PazienteService {

    private static final Comparator<Paziente> ORDINE_ALFABETICO =
            Comparator.comparing(Paziente::getCognome, String.CASE_INSENSITIVE_ORDER)
                      .thenComparing(Paziente::getNome, String.CASE_INSENSITIVE_ORDER);

    private final Map<String, Paziente> pazienti = new HashMap<>();

    public void registra(Paziente p) throws ElementoDuplicatoException {
        if (pazienti.containsKey(p.getCodiceFiscale())) {
            throw new ElementoDuplicatoException("Paziente già registrato: " + p.getCodiceFiscale());
        }
        pazienti.put(p.getCodiceFiscale(), p);
    }

    public Optional<Paziente> trova(String cf) {
        if (cf == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(pazienti.get(cf.trim().toUpperCase()));
    }

    public Paziente trovaObbligatorio(String cf) throws ElementoNonTrovatoException {
        return trova(cf).orElseThrow(
                () -> new ElementoNonTrovatoException("Nessun paziente con codice fiscale " + cf));
    }

    public List<Paziente> cerca(String testo) {
        if (testo == null) {
            return List.of();
        }
        String t = testo.trim().toLowerCase();
        return pazienti.values().stream()
                .filter(p -> p.getNomeCompleto().toLowerCase().contains(t)
                          || p.getCodiceFiscale().toLowerCase().contains(t))
                .sorted(ORDINE_ALFABETICO)
                .toList();
    }

    public void elimina(String cf) throws ElementoNonTrovatoException, OperazioneNonConsentitaException {
        Paziente p = trovaObbligatorio(cf);
        if (p.haAccessoInCorso()) {
            throw new OperazioneNonConsentitaException(
                    "Impossibile eliminare il paziente: ha un accesso in corso");
        }
        pazienti.remove(p.getCodiceFiscale());
    }

    public List<Paziente> tutti() {
        return pazienti.values().stream()
                .sorted(ORDINE_ALFABETICO)
                .toList();
    }
    
    public void ripristina(List<Paziente> elenco){
        pazienti.clear();
        
        for (Paziente paziente : elenco) {
            pazienti.put(paziente.getCodiceFiscale(), paziente);
        }
    }
}