/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Record.java to edit this template
 */
package it.urgence.model;

import java.io.Serializable;
import java.util.List;

/**
 *
 * @author belvinlabs
 */
public record ArchivioDati(
        List<Paziente> pazienti,
        List<Personale> personali,
        List<Box> box,
        List<Accesso> inCoda,
        List<Accesso> inCarico,
        List<Accesso> conclusi
) {
    
   

}
