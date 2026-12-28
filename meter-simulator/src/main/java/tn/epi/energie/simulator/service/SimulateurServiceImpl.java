package tn.epi.energie.simulator.service;

import feign.FeignException;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tn.epi.energie.simulator.client.CompteurClient;
import tn.epi.energie.simulator.client.ReleveClient;
import tn.epi.energie.simulator.dto.CompteurInfoResponse;
import tn.epi.energie.simulator.dto.ReleveRequest;
import tn.epi.energie.simulator.dto.ReleveResponse;
import tn.epi.energie.simulator.dto.SimulateurStatutResponse;
import tn.epi.energie.simulator.exception.ResourceNotFoundException;
import tn.epi.energie.simulator.exception.ServiceUnavailableException;

import java.time.LocalDateTime;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

/**
 * Implementation du simulateur de compteur numerique.
 *
 * <p>L'etat (actif, compteur cible, intervalle, pas, valeur courante, dernier
 * releve) est conserve en memoire : le simulateur n'a pas de base de donnees.
 * Quand la simulation est active, une tache planifiee incremente la valeur
 * courante et envoie un releve a reading-service via OpenFeign. Le seuil
 * d'alerte est verifie par reading-service (appel Feign vers meter-service),
 * ce qui declenche la chaine RabbitMQ puis email/notification en cas de
 * depassement.</p>
 */
@Slf4j
@Service
public class SimulateurServiceImpl implements ISimulateurService {

    private final ReleveClient releveClient;
    private final CompteurClient compteurClient;
    private final Long compteurIdDefaut;
    private final int intervalleDefaut;
    private final double pasDefaut;
    private final double valeurInitialeDefaut;
    private final ScheduledExecutorService planificateur;

    // Etat de la simulation (protege par le verrou de l'instance via synchronized)
    private boolean actif;
    private Long compteurId;
    private int intervalleSecondes;
    private double pas;
    private double valeurCourante;
    private long nombreRelevesEnvoyes;
    private Long dernierReleveId;
    private Boolean dernierDepassement;
    private LocalDateTime dateDernierEnvoi;
    private ScheduledFuture<?> tachePlanifiee;

    public SimulateurServiceImpl(ReleveClient releveClient,
                                 CompteurClient compteurClient,
                                 @Value("${app.simulateur.compteur-id}") Long compteurIdDefaut,
                                 @Value("${app.simulateur.intervalle-secondes}") int intervalleDefaut,
                                 @Value("${app.simulateur.pas}") double pasDefaut,
                                 @Value("${app.simulateur.valeur-initiale}") double valeurInitialeDefaut) {
        this.releveClient = releveClient;
        this.compteurClient = compteurClient;
        this.compteurIdDefaut = compteurIdDefaut;
        this.intervalleDefaut = intervalleDefaut;
        this.pasDefaut = pasDefaut;
        this.valeurInitialeDefaut = valeurInitialeDefaut;

        // Etat initial (simulation arretee) issu de la configuration centralisee
        this.compteurId = compteurIdDefaut;
        this.intervalleSecondes = intervalleDefaut;
        this.pas = pasDefaut;
        this.valeurCourante = valeurInitialeDefaut;
        this.actif = false;

        // Thread unique dedie aux releves automatiques
        this.planificateur = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread thread = new Thread(runnable, "simulateur-compteur");
            thread.setDaemon(true);
            return thread;
        });
    }

    @Override
    public synchronized SimulateurStatutResponse statut() {
        return construireStatut();
    }

    @Override
    public synchronized SimulateurStatutResponse demarrer(Long compteurChoisi, Integer intervalleChoisi,
                                                          Double pasChoisi, Double valeurInitialeChoisie) {
        Long cible = compteurChoisi != null ? compteurChoisi : compteurIdDefaut;
        int intervalle = intervalleChoisi != null ? intervalleChoisi : intervalleDefaut;
        double increment = pasChoisi != null ? pasChoisi : pasDefaut;
        double depart = valeurInitialeChoisie != null ? valeurInitialeChoisie : valeurInitialeDefaut;

        // 1. Verifier l'existence du compteur aupres de meter-service
        recupererCompteur(cible);

        // 2. Remplacer une eventuelle simulation deja en cours
        annulerTachePlanifiee();
        this.compteurId = cible;
        this.intervalleSecondes = intervalle;
        this.pas = increment;
        this.valeurCourante = depart;
        this.nombreRelevesEnvoyes = 0;
        this.dernierReleveId = null;
        this.dernierDepassement = null;
        this.dateDernierEnvoi = null;
        this.actif = true;

        // 3. Planifier un releve a chaque intervalle
        this.tachePlanifiee = planificateur.scheduleAtFixedRate(
                this::executerReleveAutomatique, intervalle, intervalle, TimeUnit.SECONDS);
        log.info("Simulation demarree : compteur {}, intervalle {} s, pas {}, valeur initiale {}",
                cible, intervalle, increment, depart);
        return construireStatut();
    }

    @Override
    public synchronized SimulateurStatutResponse arreter() {
        annulerTachePlanifiee();
        if (actif) {
            log.info("Simulation arretee pour le compteur {} (valeur courante {})", compteurId, valeurCourante);
        }
        this.actif = false;
        return construireStatut();
    }

    @Override
    public synchronized SimulateurStatutResponse releveImmediat() {
        // Un releve immediat consomme un pas supplementaire et est envoye sans attendre la planification
        double valeur = valeurCourante + pas;
        log.info("Releve immediat pour le compteur {} : valeur {}", compteurId, valeur);
        return envoyerEtMettreAJour(valeur, compteurId);
    }

    @Override
    public synchronized SimulateurStatutResponse forcerDepassement() {
        // 1. Lire le seuil d'alerte du compteur via meter-service
        CompteurInfoResponse compteur = recupererCompteur(compteurId);
        double seuil = compteur.getSeuilMensuel();
        // 2. Envoyer un releve strictement superieur au seuil (seuil + pas)
        double valeurForcee = seuil + pas;
        log.info("Depassement force pour le compteur {} : valeur {} > seuil {}",
                compteurId, valeurForcee, seuil);
        return envoyerEtMettreAJour(valeurForcee, compteurId);
    }

    /**
     * Releve automatique planifie : incremente la valeur et l'envoie a reading-service.
     * Les erreurs sont journalisees sans interrompre la planification.
     */
    private synchronized void executerReleveAutomatique() {
        if (!actif) {
            return;
        }
        double valeur = valeurCourante + pas;
        try {
            envoyerEtMettreAJour(valeur, compteurId);
        } catch (RuntimeException ex) {
            log.warn("Echec du releve automatique pour le compteur {} : {}", compteurId, ex.getMessage());
        }
    }

    /** Envoie un releve a reading-service puis met a jour l'etat du simulateur. */
    private SimulateurStatutResponse envoyerEtMettreAJour(double valeur, Long cible) {
        ReleveResponse reponse = envoyerReleve(cible, valeur);
        this.valeurCourante = valeur;
        this.dernierReleveId = reponse.getId();
        this.dernierDepassement = reponse.isDepassement();
        this.dateDernierEnvoi = reponse.getDateReleve() != null
                ? reponse.getDateReleve() : LocalDateTime.now();
        this.nombreRelevesEnvoyes++;
        return construireStatut();
    }

    private ReleveResponse envoyerReleve(Long cible, double valeur) {
        try {
            return releveClient.create(new ReleveRequest(cible, valeur, null));
        } catch (FeignException.NotFound ex) {
            throw new ResourceNotFoundException("Compteur introuvable : " + cible);
        } catch (FeignException ex) {
            throw new ServiceUnavailableException("Le service reading-service est indisponible");
        }
    }

    private CompteurInfoResponse recupererCompteur(Long id) {
        try {
            return compteurClient.getCompteur(id);
        } catch (FeignException.NotFound ex) {
            throw new ResourceNotFoundException("Compteur introuvable : " + id);
        } catch (FeignException ex) {
            throw new ServiceUnavailableException("Le service meter-service est indisponible");
        }
    }

    private void annulerTachePlanifiee() {
        if (tachePlanifiee != null) {
            tachePlanifiee.cancel(false);
            tachePlanifiee = null;
        }
    }

    private SimulateurStatutResponse construireStatut() {
        return SimulateurStatutResponse.builder()
                .actif(actif)
                .compteurId(compteurId)
                .intervalleSecondes(intervalleSecondes)
                .pas(pas)
                .valeurCourante(valeurCourante)
                .nombreRelevesEnvoyes(nombreRelevesEnvoyes)
                .dernierReleveId(dernierReleveId)
                .dernierDepassement(dernierDepassement)
                .dateDernierEnvoi(dateDernierEnvoi)
                .build();
    }

    /** Arrete proprement la tache planifiee a l'arret du service. */
    @PreDestroy
    public synchronized void fermerPlanificateur() {
        annulerTachePlanifiee();
        actif = false;
        planificateur.shutdownNow();
    }
}
