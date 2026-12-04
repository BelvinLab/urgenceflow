
package it.urgence.model;
import it.urgence.model.enums.CodiceTriage;

import java.time.LocalDateTime;

/**
 *
 * @author belvinlabs
 */
public record VariazioneTriage (
        
        LocalDateTime quando,
        CodiceTriage da,
        CodiceTriage a
        
) {
  
      
}
