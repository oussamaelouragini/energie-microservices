package tn.epi.energie.reading.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Evenement publie sur RabbitMQ lorsqu'un releve depasse le seuil du compteur.
 * Routing key : seuil.depasse ; exchange : energie.exchange.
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
