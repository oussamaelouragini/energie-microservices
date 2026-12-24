package tn.epi.energie.billing.entity;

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

import java.time.LocalDate;

/**
 * Facture de consommation d'energie.
 *
 * <p>Le montant est calcule par tranches a partir de la consommation totale de
 * la periode. Le compteur et le client sont references logiquement (sans cle
 * etrangere entre bases). Une facture est IMPAYEE a sa generation puis passe
 * a PAYEE lors du paiement.</p>
 */
@Entity
@Table(name = "factures")
@Getter
@Setter
@NoArgsConstructor
public class Facture {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Numero unique de facture (ex. FAC-20261224-AB12CD34). */
    @Column(name = "numero", nullable = false, unique = true, length = 40)
    private String numero;

    /** Identifiant logique du compteur dans db_meter. */
    @Column(name = "compteur_id", nullable = false)
    private Long compteurId;

    /** Reference du compteur facture. */
    @Column(name = "reference_compteur", nullable = false, length = 50)
    private String referenceCompteur;

    /** Email du client proprietaire de la facture. */
    @Column(name = "email_client", nullable = false, length = 150)
    private String emailClient;

    /** Debut de la periode facturee. */
    @Column(name = "periode_debut", nullable = false)
    private LocalDate periodeDebut;

    /** Fin de la periode facturee. */
    @Column(name = "periode_fin", nullable = false)
    private LocalDate periodeFin;

    /** Somme des valeurs des releves sur la periode. */
    @Column(name = "consommation_totale", nullable = false)
    private Double consommationTotale;

    /** Montant calcule par tranches. */
    @Column(name = "montant", nullable = false)
    private Double montant;

    /** Statut de paiement (IMPAYEE ou PAYEE). */
    @Enumerated(EnumType.STRING)
    @Column(name = "statut", nullable = false, length = 20)
    private StatutFacture statut;

    /** Date d'emission de la facture. */
    @Column(name = "date_emission", nullable = false)
    private LocalDate dateEmission;

    /** Date de paiement (nulle tant que la facture est IMPAYEE). */
    @Column(name = "date_paiement")
    private LocalDate datePaiement;
}
