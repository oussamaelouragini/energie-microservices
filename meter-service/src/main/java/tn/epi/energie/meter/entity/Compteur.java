package tn.epi.energie.meter.entity;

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

/**
 * Compteur d'energie appartenant a un client.
 *
 * <p>La reference est unique et identifie le compteur fonctionnellement.
 * Le type est stocke sous forme de chaine (ELECTRICITE, EAU, GAZ). Le seuil
 * mensuel sert de reference aux releves pour detecter un depassement et
 * l'email du client permet aux autres services de l'identifier sans cle
 * etrangere entre bases.</p>
 */
@Entity
@Table(name = "compteurs")
@Getter
@Setter
@NoArgsConstructor
public class Compteur {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Reference unique du compteur (ex. CPT-ELEC-001). */
    @Column(name = "reference", nullable = false, unique = true, length = 50)
    private String reference;

    /** Type d'energie du compteur. */
    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 20)
    private TypeCompteur type;

    /** Seuil mensuel de consommation a ne pas depasser. */
    @Column(name = "seuil_mensuel", nullable = false)
    private Double seuilMensuel;

    /** Email du client proprietaire du compteur (reference logique vers security-service). */
    @Column(name = "email_client", nullable = false, length = 150)
    private String emailClient;
}
