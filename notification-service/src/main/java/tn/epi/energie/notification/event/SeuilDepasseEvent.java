package tn.epi.energie.notification.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Evenement recu depuis RabbitMQ (publie par reading-service).
 * Doit rester compatible avec le JSON produit par le producteur.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SeuilDepasseEvent {

    private Long releveId;
    private Long compteurId;
    private String referenceCompteur;
    private String clientEmail;
    private Double valeurReleve;
    private Double seuil;
    private LocalDateTime dateReleve;
}
