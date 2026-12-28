package tn.epi.energie.notification.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Notification d'alerte creee lorsqu'un releve depasse le seuil d'un compteur.
 *
 * <p>Elle conserve les informations de l'evenement (compteur, releve, valeur,
 * seuil), le contenu de l'email envoye et son statut d'envoi. Le champ
 * {@code lue} permet au client de marquer la notification comme traitee.</p>
 */
@Entity
@Table(name = "notifications")
@Getter
@Setter
@NoArgsConstructor
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Identifiant logique du compteur dans db_meter. */
    @Column(name = "compteur_id", nullable = false)
    private Long compteurId;

    /** Identifiant logique du releve dans db_reading. */
    @Column(name = "releve_id", nullable = false)
    private Long releveId;

    /** Reference du compteur concernee par l'alerte. */
    @Column(name = "reference_compteur", nullable = false, length = 50)
    private String referenceCompteur;

    /** Email du destinataire de l'alerte. */
    @Column(name = "destinataire", nullable = false, length = 150)
    private String destinataire;

    /** Sujet de l'email envoye. */
    @Column(name = "sujet", nullable = false, length = 200)
    private String sujet;

    /** Corps du message d'alerte. */
    @Column(name = "message", nullable = false, length = 1000)
    private String message;

    /** Valeur du releve ayant declenche l'alerte. */
    @Column(name = "valeur_releve", nullable = false)
    private Double valeurReleve;

    /** Seuil d'alerte du compteur au moment du releve. */
    @Column(name = "seuil", nullable = false)
    private Double seuil;

    /** Resultat de l'envoi de l'email (ENVOYEE ou ECHEC). */
    @Enumerated(EnumType.STRING)
    @Column(name = "statut_envoi", nullable = false, length = 20)
    private StatutEnvoi statutEnvoi;

    /** Indique si la notification a ete lue par le client. */
    @Column(name = "lue", nullable = false)
    private boolean lue;

    /** Date et heure de traitement de l'alerte. */
    @Column(name = "date_envoi", nullable = false)
    private LocalDateTime dateEnvoi;
}
