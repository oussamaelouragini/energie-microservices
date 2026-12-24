package tn.epi.energie.notification.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import tn.epi.energie.notification.entity.StatutEnvoi;

import java.time.LocalDateTime;

/**
 * Representation d'une notification renvoyee par l'API.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Notification d'alerte de depassement de seuil")
public class NotificationResponse {

    private Long id;
    private Long compteurId;
    private Long releveId;
    private String referenceCompteur;
    private String destinataire;
    private String sujet;
    private String message;
    private Double valeurReleve;
    private Double seuil;
    private StatutEnvoi statutEnvoi;
    private boolean lue;
    private LocalDateTime dateEnvoi;
}
