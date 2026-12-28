package tn.epi.energie.simulator.service;

import tn.epi.energie.simulator.dto.SimulateurStatutResponse;

/**
 * Contrat metier du simulateur de compteur numerique.
 */
public interface ISimulateurService {

    SimulateurStatutResponse statut();

    SimulateurStatutResponse demarrer(Long compteurId, Integer intervalleSecondes,
                                      Double pas, Double valeurInitiale);

    SimulateurStatutResponse arreter();

    SimulateurStatutResponse releveImmediat();

    SimulateurStatutResponse forcerDepassement();
}
