package tn.epi.energie.reading.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Releve de consommation d'un compteur.
 *
 * <p>Le compteur est reference logiquement par {@code compteurId} (aucune cle
 * etrangere entre bases). La reference du compteur, l'email du client et le
 * seuil applique sont copies au moment du releve pour conserver un historique
 * fidele et permettre le filtrage par client sans appel supplementaire.</p>
 */
@Entity
@Table(name = "releves")
@Getter
@Setter
@NoArgsConstructor
public class Releve {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Identifiant logique du compteur dans db_meter. */
    @Column(name = "compteur_id", nullable = false)
    private Long compteurId;

    /** Reference du compteur au moment du releve. */
    @Column(name = "reference_compteur", nullable = false, length = 50)
    private String referenceCompteur;

    /** Email du client proprietaire du compteur. */
    @Column(name = "email_client", nullable = false, length = 150)
    private String emailClient;

    /** Valeur relevee (consommation). */
    @Column(name = "valeur", nullable = false)
    private Double valeur;

    /** Seuil mensuel du compteur au moment du releve. */
    @Column(name = "seuil_applique", nullable = false)
    private Double seuilApplique;

    /** Vrai si la valeur depasse strictement le seuil. */
    @Column(name = "depassement", nullable = false)
    private boolean depassement;

    /** Date et heure du releve. */
    @Column(name = "date_releve", nullable = false)
    private LocalDateTime dateReleve;
}
