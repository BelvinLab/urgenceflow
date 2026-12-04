package it.urgence.service;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.PropertyAccessor;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import it.urgence.exception.PersistenzaException;
import it.urgence.model.ArchivioDati;
import java.io.IOException;

import java.nio.file.Path;

/**
 *
 * @author belvinlabs
 */
public class BackupService {

    private final PersonaleService personaleService;
    private final PazienteService pazienteService;
    private final BoxService boxService;
    private final ProntoSoccorso prontoSoccorso;


    private final ObjectMapper mapper = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
            .setVisibility(PropertyAccessor.ALL,JsonAutoDetect.Visibility.NONE)
            .setVisibility(PropertyAccessor.FIELD,JsonAutoDetect.Visibility.ANY)
            .enable(SerializationFeature.INDENT_OUTPUT);


    public BackupService(PersonaleService personaleService,
            PazienteService pazienteService,
            BoxService boxService,
            ProntoSoccorso prontoSoccorso
    ) {
        this.personaleService = personaleService;
        this.pazienteService = pazienteService;
        this.boxService = boxService;
        this.prontoSoccorso = prontoSoccorso;

    }

    public ArchivioDati creaArchivio() {

        return new ArchivioDati(
                pazienteService.tutti(),
                personaleService.tutti(),
                boxService.tutti(),
                prontoSoccorso.getCodaOrdinata(),
                prontoSoccorso.getInCarico(),
                prontoSoccorso.getConclusi()
        );
    }

    public void esporta(ArchivioDati dati, Path file) throws PersistenzaException {
        try {
           mapper.writeValue(file.toFile(), dati);
        } catch (IOException e) {
            throw new PersistenzaException("Impossibile salvare il backup: "+file.getFileName(), e);
        }
    }

    public ArchivioDati importa(Path file) throws PersistenzaException {
        try {
           return mapper.readValue(file.toFile(), ArchivioDati.class);
        } catch (IOException e) {
            throw  new PersistenzaException("Impossibile leggere il backup: "+file.getFileName(), e);
        }
    }

    public void salvaBackup(Path file) throws PersistenzaException{
        esporta(creaArchivio(), file);
    }

    public void ripristinaBackup(Path file) throws PersistenzaException{
        ArchivioDati dati = importa(file);
        personaleService.ripristina(dati.personali());
        pazienteService.ripristina(dati.pazienti());
        boxService.ripristina(dati.box());
        prontoSoccorso.ripristina(dati.inCoda(), dati.inCarico(), dati.conclusi());
    }
}
