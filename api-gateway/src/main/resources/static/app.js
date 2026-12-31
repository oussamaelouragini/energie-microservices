'use strict';

/* =====================================================================
   Interface web de demonstration - logique JavaScript (sans framework).
   ---------------------------------------------------------------------
   Principes :
   - la page est servie par la Gateway (http://localhost:8080) : les appels
     fetch vers /api/... sont donc de meme origine (aucun CORS) ;
   - le JWT est stocke dans sessionStorage (efface a la fermeture de
     l'onglet) et les roles sont lus dans la charge utile du JWT pour
     afficher ou masquer l'espace administrateur et le simulateur ;
   - les erreurs 400, 401, 403, 404 (et les autres) sont affichees dans un
     bandeau avec le message renvoye par le serveur.
   ===================================================================== */

const CLE_SESSION_JWT = 'energie.jwt';
const TAILLE_PAGE = 100; // taille maximale acceptee par les services metier
const DELAI_POLLING_SIMULATEUR_MS = 3000;

// Vue courante de l'application : tableau-de-bord, admin ou simulateur.
let vueActive = 'tableau-de-bord';
// Minuterie de rafraichissement automatique du statut du simulateur.
let minuterieSimulateur = null;
// Compteurs indexes par identifiant (reference et seuil utilises par le compteur numerique).
const compteursParId = new Map();
// Dernier statut recu du simulateur, conserve pour rafraichir le compteur numerique.
let dernierStatutSimulateur = null;

/* ---------------------------------------------------------------------
   Erreur metier / HTTP levee par requeteApi
   --------------------------------------------------------------------- */
class ErreurApi extends Error {
  constructor(statut, message) {
    super(message);
    this.nom = 'ErreurApi';
    this.statut = statut;
  }
}

/* =====================================================================
   Utilitaires d'affichage
   ===================================================================== */

// Raccourci de selection d'un element par identifiant.
function element(id) {
  return document.getElementById(id);
}

// Echappe le HTML pour eviter toute injection depuis les donnees de l'API.
function echapperHtml(valeur) {
  const texte = valeur === null || valeur === undefined ? '' : String(valeur);
  return texte.replace(/[&<>"']/g, (caractere) => ({
    '&': '&amp;',
    '<': '&lt;',
    '>': '&gt;',
    '"': '&quot;',
    "'": '&#39;'
  }[caractere]));
}

// Formate une date ISO (AAAA-MM-JJ) en date lisible.
function formaterDate(valeur) {
  if (!valeur) {
    return '—';
  }
  return String(valeur).slice(0, 10);
}

// Formate une date-heure ISO (AAAA-MM-JJTHH:MM:SS) en AAAA-MM-JJ HH:MM.
function formaterDateHeure(valeur) {
  if (!valeur) {
    return '—';
  }
  return String(valeur).replace('T', ' ').slice(0, 16);
}

// Formate une quantite (consommation, seuil, valeur) avec au plus 2 decimales.
function formaterQuantite(valeur) {
  if (valeur === null || valeur === undefined || Number.isNaN(Number(valeur))) {
    return '—';
  }
  return Number(valeur).toLocaleString('fr-FR', { maximumFractionDigits: 2 });
}

// Formate un montant avec exactement 2 decimales, suivi de l'unite monetaire.
function formaterMontant(valeur) {
  if (valeur === null || valeur === undefined || Number.isNaN(Number(valeur))) {
    return '—';
  }
  const nombre = Number(valeur).toLocaleString('fr-FR', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2
  });
  return nombre + ' DT';
}

// Traduit le type technique d'un compteur en libelle lisible.
function libelleTypeCompteur(type) {
  const libelles = { ELECTRICITE: 'Électricité', EAU: 'Eau', GAZ: 'Gaz' };
  return libelles[type] || type || '—';
}

// Affiche un message dans le bandeau (type : erreur, succes ou info).
function afficherBandeau(type, texte) {
  const bandeau = element('bandeau');
  bandeau.className = 'bandeau ' + type;
  element('bandeau-texte').textContent = texte;
  bandeau.hidden = false;
}

// Masque le bandeau de messages.
function masquerBandeau() {
  element('bandeau').hidden = true;
}

// Affiche une erreur API avec un libelle clair pour les codes 400, 401, 403, 404.
function afficherErreur(erreur) {
  if (!(erreur instanceof ErreurApi)) {
    console.error(erreur);
    afficherBandeau('erreur', 'Erreur inattendue : ' + (erreur && erreur.message ? erreur.message : 'inconnue'));
    return;
  }
  if (erreur.statut === 0) {
    afficherBandeau('erreur', erreur.message);
    return;
  }
  const libelles = {
    400: 'requête invalide',
    401: 'non authentifié',
    403: 'accès refusé',
    404: 'ressource introuvable'
  };
  const libelle = libelles[erreur.statut] ? ` (${libelles[erreur.statut]})` : '';
  afficherBandeau('erreur', `Erreur ${erreur.statut}${libelle} : ${erreur.message}`);
}

/* =====================================================================
   Gestion du JWT et de la session (sessionStorage)
   ===================================================================== */

function obtenirJeton() {
  return sessionStorage.getItem(CLE_SESSION_JWT);
}

function enregistrerJeton(jeton) {
  sessionStorage.setItem(CLE_SESSION_JWT, jeton);
}

function supprimerJeton() {
  sessionStorage.removeItem(CLE_SESSION_JWT);
}

// Decode la partie charge utile (payload) d'un JWT sans verifier la signature
// (la signature est verifiee par la Gateway a chaque appel /api/**).
function decoderJwt(jeton) {
  try {
    const parties = jeton.split('.');
    if (parties.length !== 3) {
      return null;
    }
    const base64 = parties[1].replace(/-/g, '+').replace(/_/g, '/');
    const complete = base64 + '='.repeat((4 - (base64.length % 4)) % 4);
    const octets = Uint8Array.from(atob(complete), (caractere) => caractere.charCodeAt(0));
    return JSON.parse(new TextDecoder().decode(octets));
  } catch (erreur) {
    return null;
  }
}

function obtenirPayload() {
  const jeton = obtenirJeton();
  return jeton ? decoderJwt(jeton) : null;
}

// Verifie la presence d'une date d'expiration (claim exp, en secondes) future.
function jetonEstValide(payload) {
  return Boolean(payload && typeof payload.exp === 'number' && payload.exp * 1000 > Date.now());
}

// Retourne la liste des roles lus dans le payload du JWT.
function rolesUtilisateur() {
  const payload = obtenirPayload();
  if (!payload) {
    return [];
  }
  if (Array.isArray(payload.roles)) {
    return payload.roles;
  }
  if (typeof payload.roles === 'string') {
    return payload.roles.split(',').map((role) => role.trim()).filter(Boolean);
  }
  return [];
}

function estAdmin() {
  return rolesUtilisateur().includes('ROLE_ADMIN');
}

function emailUtilisateur() {
  const payload = obtenirPayload();
  if (!payload) {
    return '';
  }
  return payload.email || payload.sub || '';
}

/* =====================================================================
   Client HTTP (fetch) vers la Gateway
   ===================================================================== */

// Effectue un appel API et normalise les erreurs.
// options : { methode, corps, avecJeton }
async function requeteApi(chemin, { methode = 'GET', corps, avecJeton = true } = {}) {
  const enTetes = { Accept: 'application/json' };
  if (corps !== undefined) {
    enTetes['Content-Type'] = 'application/json';
  }
  const jeton = obtenirJeton();
  if (avecJeton && jeton) {
    enTetes.Authorization = 'Bearer ' + jeton;
  }

  let reponse;
  try {
    reponse = await fetch(chemin, {
      method: methode,
      headers: enTetes,
      body: corps !== undefined ? JSON.stringify(corps) : undefined
    });
  } catch (erreur) {
    throw new ErreurApi(0, 'Serveur injoignable. Vérifiez que la Gateway (http://localhost:8080) et les services sont démarrés.');
  }

  // Lecture du corps en texte puis tentative de parsing JSON (204 = corps vide).
  const texte = await reponse.text();
  let donnees = null;
  if (texte) {
    try {
      donnees = JSON.parse(texte);
    } catch (erreur) {
      donnees = null;
    }
  }

  if (!reponse.ok) {
    const message = (donnees && (donnees.message || donnees.error || donnees.detail))
      || texte
      || `Erreur HTTP ${reponse.status}`;
    // Jeton expire ou invalide sur un appel authentifie : on revient a la connexion.
    if (avecJeton && reponse.status === 401) {
      expirerSession();
    }
    throw new ErreurApi(reponse.status, message);
  }

  return donnees;
}

// Extrait le tableau d'elements d'une reponse Page Spring Data ou d'une liste.
function extraireListe(donnees) {
  if (Array.isArray(donnees)) {
    return donnees;
  }
  if (donnees && Array.isArray(donnees.content)) {
    return donnees.content;
  }
  return [];
}

// Met a jour la pastille de comptage (nombre total ou longueur de la liste).
function majPastille(idPastille, donnees, liste) {
  const total = donnees && typeof donnees.totalElements === 'number' ? donnees.totalElements : liste.length;
  element(idPastille).textContent = String(total);
}

// Bouton icone « supprimer » (corbeille SVG sans dependance externe).
// Affiche pour tous : l'admin supprime n'importe quelle ligne, le client uniquement les siennes.
function boutonSupprimer(action, id, libelle) {
  const texte = `Supprimer ${libelle}`;
  return `<button type="button" class="btn btn-petit btn-danger btn-icone"`
    + ` data-action="${action}" data-id="${echapperHtml(id)}"`
    + ` title="${echapperHtml(texte)}" aria-label="${echapperHtml(texte)}">`
    + '<svg class="icone-supprimer" viewBox="0 0 24 24" width="16" height="16" aria-hidden="true" focusable="false">'
    + '<path fill="currentColor" d="M6 19c0 1.1.9 2 2 2h8c1.1 0 2-.9 2-2V7H6v12zM19 4h-3.5l-1-1h-5l-1 1H5v2h14V4z"/>'
    + '</svg></button>';
}

/* =====================================================================
   Authentification : deux interfaces distinctes (connexion et inscription)
   ===================================================================== */

// Retourne l'interface d'authentification correspondant au fragment d'URL
// (#/inscription ; toute autre valeur, y compris vide, correspond a la connexion).
function nomInterfaceAuthDepuisHash() {
  return window.location.hash === '#/inscription' ? 'inscription' : 'connexion';
}

// Affiche uniquement l'interface demandee et masque l'autre.
function afficherInterfaceAuth(nom) {
  const inscription = nom === 'inscription';
  element('vue-connexion').hidden = inscription;
  element('vue-inscription').hidden = !inscription;
}

// Bascule entre les interfaces connexion et inscription en mettant a jour le
// fragment d'URL (#/connexion ou #/inscription) pour que les liens et le
// bouton Retour du navigateur fonctionnent.
function basculerInterfaceAuth(nom) {
  const hash = '#/' + nom;
  if (window.location.hash !== hash) {
    window.location.hash = hash;
  }
  afficherInterfaceAuth(nom);
}

/* =====================================================================
   Session : affichage des vues authentifiee / non authentifiee
   ===================================================================== */

// Affiche l'ecran de connexion / inscription et masque l'application.
function afficherVueAuthentification() {
  element('vue-app').hidden = true;
  element('vue-auth').hidden = false;
  afficherInterfaceAuth(nomInterfaceAuthDepuisHash());
  element('btn-deconnexion').hidden = true;
  element('utilisateur-email').textContent = '';
  element('utilisateur-roles').innerHTML = '';
  element('nav-admin').hidden = true;
  element('nav-simulateur').hidden = true;
  element('panneau-admin').hidden = true;
  element('panneau-simulateur').hidden = true;
  element('panneau-tableau-de-bord').hidden = false;
  element('liste-compteurs').innerHTML = '';
  vueActive = 'tableau-de-bord';
  compteursParId.clear();
  dernierStatutSimulateur = null;
  activerOngletVisuel('tableau-de-bord');
  viderTableaux();
}

// Vide les tableaux du tableau de bord (deconnexion / expiration de session).
function viderTableaux() {
  ['corps-compteurs', 'corps-releves', 'corps-notifications', 'corps-factures'].forEach((id) => {
    element(id).innerHTML = '';
  });
  ['compteur-compteurs', 'compteur-releves', 'compteur-notifications', 'compteur-factures'].forEach((id) => {
    element(id).textContent = '0';
  });
}

// Met a jour uniquement le style des onglets (sans declencher de chargement).
function activerOngletVisuel(nom) {
  document.querySelectorAll('.onglet').forEach((bouton) => {
    const actif = bouton.dataset.vue === nom;
    bouton.classList.toggle('actif', actif);
    bouton.setAttribute('aria-selected', actif ? 'true' : 'false');
  });
}

// Ouvre l'application apres une connexion reussie (ou un jeton deja present).
function demarrerSession() {
  const payload = obtenirPayload();
  if (!payload || !jetonEstValide(payload)) {
    expirerSession();
    return;
  }

  const roles = rolesUtilisateur();
  const admin = roles.includes('ROLE_ADMIN');

  // L'application n'utilise pas de fragment : on retire #/connexion ou #/inscription.
  if (window.location.hash.startsWith('#/')) {
    history.replaceState(null, '', window.location.pathname + window.location.search);
  }

  element('vue-auth').hidden = true;
  element('vue-app').hidden = false;
  element('btn-deconnexion').hidden = false;
  element('utilisateur-email').textContent = emailUtilisateur();
  element('utilisateur-roles').innerHTML = roles
    .map((role) => {
      const classe = role === 'ROLE_ADMIN' ? 'badge-admin' : 'badge-client';
      const libelle = role === 'ROLE_ADMIN' ? 'Administrateur' : (role === 'ROLE_CLIENT' ? 'Client' : role);
      return `<span class="badge ${classe}">${echapperHtml(libelle)}</span>`;
    })
    .join(' ');

  // L'espace admin reste reserve a ROLE_ADMIN ; le panneau simulateur est visible
  // par tous en lecture seule, le pilotage n'etant affiche qu'aux administrateurs.
  element('nav-admin').hidden = !admin;
  element('nav-simulateur').hidden = false;
  element('carte-pilotage-simulateur').hidden = !admin;
  element('simulateur-lecture-seule').hidden = admin;
  demarrerMinuterieSimulateur();

  activerOnglet('tableau-de-bord');
}

// Quitte la session localement (sans appel serveur) et revient a la connexion.
function expirerSession() {
  supprimerJeton();
  arreterMinuterieSimulateur();
  afficherVueAuthentification();
}

// Deconnexion volontaire depuis le bouton de l'en-tete.
function deconnecter() {
  expirerSession();
  masquerBandeau();
  afficherBandeau('info', 'Vous êtes déconnecté.');
}

// Verifie le jeton present au chargement de la page.
function initialiserSession() {
  const jeton = obtenirJeton();
  if (!jeton) {
    afficherVueAuthentification();
    return;
  }
  const payload = decoderJwt(jeton);
  if (!payload || !jetonEstValide(payload)) {
    supprimerJeton();
    afficherVueAuthentification();
    afficherBandeau('info', 'Session expirée ou jeton invalide. Veuillez vous reconnecter.');
    return;
  }
  demarrerSession();
}

/* =====================================================================
   Authentification : connexion et inscription
   ===================================================================== */

// Execute une action asynchrone en desactivant le bouton submit du formulaire.
async function executerActionFormulaire(formulaire, action) {
  const bouton = formulaire.querySelector('button[type="submit"]');
  if (bouton) {
    bouton.disabled = true;
  }
  try {
    await action();
  } catch (erreur) {
    afficherErreur(erreur);
  } finally {
    if (bouton) {
      bouton.disabled = false;
    }
  }
}

// Connexion : POST /api/auth/signin, stockage du JWT puis ouverture de l'application.
function soumettreConnexion(evenement) {
  evenement.preventDefault();
  const formulaire = evenement.currentTarget;
  return executerActionFormulaire(formulaire, async () => {
    const email = element('connexion-email').value.trim();
    const motDePasse = element('connexion-mot-de-passe').value;
    const reponse = await requeteApi('/api/auth/signin', {
      methode: 'POST',
      corps: { email, password: motDePasse },
      avecJeton: false
    });
    if (!reponse || !reponse.token) {
      throw new ErreurApi(500, 'Réponse de connexion sans jeton JWT.');
    }
    const payload = decoderJwt(reponse.token);
    if (!payload) {
      throw new ErreurApi(500, 'Jeton JWT illisible.');
    }
    enregistrerJeton(reponse.token);
    formulaire.reset();
    masquerBandeau();
    demarrerSession();
    afficherBandeau('succes', `Connexion réussie : ${reponse.email || payload.email || email}.`);
  });
}

// Inscription : POST /api/auth/signup (cree toujours un compte ROLE_CLIENT).
function soumettreInscription(evenement) {
  evenement.preventDefault();
  const formulaire = evenement.currentTarget;
  return executerActionFormulaire(formulaire, async () => {
    const email = element('inscription-email').value.trim();
    const motDePasse = element('inscription-mot-de-passe').value;
    const utilisateur = await requeteApi('/api/auth/signup', {
      methode: 'POST',
      corps: { email, password: motDePasse },
      avecJeton: false
    });
    formulaire.reset();
    // Retour a l'interface de connexion avec l'email pre-rempli pour enchainer directement.
    basculerInterfaceAuth('connexion');
    element('connexion-email').value = utilisateur.email || email;
    element('connexion-mot-de-passe').focus();
    masquerBandeau();
    afficherBandeau('succes', `Compte créé pour ${utilisateur.email || email}. Vous pouvez maintenant vous connecter.`);
  });
}

/* =====================================================================
   Navigation par onglets (tableau de bord, admin, simulateur)
   ===================================================================== */

function activerOnglet(nom) {
  // Defense en profondeur : un client ne peut pas ouvrir l'espace admin.
  if (nom === 'admin' && !estAdmin()) {
    nom = 'tableau-de-bord';
  }
  vueActive = nom;
  activerOngletVisuel(nom);
  element('panneau-tableau-de-bord').hidden = nom !== 'tableau-de-bord';
  element('panneau-admin').hidden = nom !== 'admin';
  element('panneau-simulateur').hidden = nom !== 'simulateur';

  if (nom === 'tableau-de-bord') {
    chargerTableauDeBord();
    if (estAdmin()) {
      chargerStatutSimulateur({ silencieux: true });
    }
  } else if (nom === 'simulateur') {
    // La reference et le seuil du compteur viennent de la liste des compteurs.
    if (compteursParId.size === 0) {
      chargerCompteurs();
    }
    chargerStatutSimulateur({ silencieux: false });
  }
}

/* =====================================================================
   Tableau de bord : compteurs, releves, notifications, factures
   ===================================================================== */

// Charge les quatre listes du tableau de bord en parallele.
async function chargerTableauDeBord() {
  await Promise.all([
    chargerCompteurs(),
    chargerReleves(),
    chargerNotifications(),
    chargerFactures()
  ]);
}

// Compteurs : GET /api/compteurs (client = les siens, admin = tous).
async function chargerCompteurs() {
  const corps = element('corps-compteurs');
  try {
    const donnees = await requeteApi(`/api/compteurs?page=0&size=${TAILLE_PAGE}`);
    const compteurs = extraireListe(donnees);
    // Index des compteurs pour retrouver la reference et le seuil du compteur simule.
    compteursParId.clear();
    compteurs.forEach((compteur) => compteursParId.set(String(compteur.id), compteur));
    if (dernierStatutSimulateur) {
      afficherStatutSimulateur(dernierStatutSimulateur);
    }
    majPastille('compteur-compteurs', donnees, compteurs);
    mettreAJourDatalistCompteurs(compteurs);
    if (compteurs.length === 0) {
      corps.innerHTML = '<tr><td colspan="6" class="vide">Aucun compteur.</td></tr>';
      return;
    }
    corps.innerHTML = compteurs.map((compteur) => {
      const action = boutonSupprimer('supprimer-compteur', compteur.id, 'le compteur ' + compteur.reference);
      return `
      <tr>
        <td>${echapperHtml(compteur.id)}</td>
        <td><strong>${echapperHtml(compteur.reference)}</strong></td>
        <td>${echapperHtml(libelleTypeCompteur(compteur.type))}</td>
        <td>${echapperHtml(formaterQuantite(compteur.seuilMensuel))}</td>
        <td>${echapperHtml(compteur.emailClient)}</td>
        <td>${action}</td>
      </tr>`;
    }).join('');
  } catch (erreur) {
    corps.innerHTML = '<tr><td colspan="6" class="vide">Compteurs indisponibles.</td></tr>';
    afficherErreur(erreur);
  }
}

// Alimente la liste de suggestions d'identifiants de compteurs (formulaires admin).
function mettreAJourDatalistCompteurs(compteurs) {
  element('liste-compteurs').innerHTML = compteurs
    .map((compteur) => `<option value="${echapperHtml(compteur.id)}">${echapperHtml(compteur.reference)} — ${echapperHtml(compteur.emailClient)}</option>`)
    .join('');
}

// Releves : GET /api/releves, badge "Alerte" si depassement.
async function chargerReleves() {
  const corps = element('corps-releves');
  try {
    const donnees = await requeteApi(`/api/releves?page=0&size=${TAILLE_PAGE}`);
    const releves = extraireListe(donnees);
    majPastille('compteur-releves', donnees, releves);
    if (releves.length === 0) {
      corps.innerHTML = '<tr><td colspan="6" class="vide">Aucun relevé.</td></tr>';
      return;
    }
    corps.innerHTML = releves.map((releve) => {
      const badge = releve.depassement
        ? '<span class="badge badge-alerte">Alerte</span>'
        : '<span class="badge badge-ok">Normal</span>';
      const action = boutonSupprimer('supprimer-releve', releve.id, 'le relevé #' + releve.id);
      return `
        <tr>
          <td>${echapperHtml(formaterDateHeure(releve.dateReleve))}</td>
          <td class="cellule-compteur"><strong>${echapperHtml(releve.referenceCompteur)}</strong><br><small>#${echapperHtml(releve.compteurId)}</small></td>
          <td>${echapperHtml(formaterQuantite(releve.valeur))}</td>
          <td>${echapperHtml(formaterQuantite(releve.seuilApplique))}</td>
          <td>${badge}</td>
          <td>${action}</td>
        </tr>`;
    }).join('');
  } catch (erreur) {
    corps.innerHTML = '<tr><td colspan="6" class="vide">Relevés indisponibles.</td></tr>';
    afficherErreur(erreur);
  }
}

// Notifications : GET /api/notifications, bouton "Marquer lue" si non lue.
async function chargerNotifications() {
  const corps = element('corps-notifications');
  try {
    const donnees = await requeteApi(`/api/notifications?page=0&size=${TAILLE_PAGE}`);
    const notifications = extraireListe(donnees);
    majPastille('compteur-notifications', donnees, notifications);
    if (notifications.length === 0) {
      corps.innerHTML = '<tr><td colspan="7" class="vide">Aucune notification.</td></tr>';
      return;
    }
    corps.innerHTML = notifications.map((notification) => {
      const badgeEnvoi = notification.statutEnvoi === 'ENVOYEE'
        ? '<span class="badge badge-ok">Envoyée</span>'
        : '<span class="badge badge-alerte">Échec</span>';
      const badgeLecture = notification.lue
        ? '<span class="badge badge-neutre">Lue</span>'
        : '<span class="badge badge-attention">Non lue</span>';
      const actions = [];
      if (!notification.lue) {
        actions.push(`<button type="button" class="btn btn-petit btn-secondaire" data-action="lire-notification" data-id="${echapperHtml(notification.id)}">Marquer lue</button>`);
      }
      actions.push(boutonSupprimer('supprimer-notification', notification.id, 'la notification #' + notification.id));
      const action = actions.length > 0
        ? `<div class="actions-cellule">${actions.join('')}</div>`
        : '<span class="texte-secondaire">—</span>';
      return `
        <tr>
          <td>${echapperHtml(formaterDateHeure(notification.dateEnvoi))}</td>
          <td class="cellule-compteur"><strong>${echapperHtml(notification.referenceCompteur)}</strong><br><small>#${echapperHtml(notification.compteurId)}</small></td>
          <td class="cellule-message">${echapperHtml(notification.message)}</td>
          <td>${echapperHtml(notification.destinataire)}</td>
          <td>${badgeEnvoi}</td>
          <td>${badgeLecture}</td>
          <td>${action}</td>
        </tr>`;
    }).join('');
  } catch (erreur) {
    corps.innerHTML = '<tr><td colspan="7" class="vide">Notifications indisponibles.</td></tr>';
    afficherErreur(erreur);
  }
}

// Factures : GET /api/factures, bouton "Payer" pour les factures IMPAYEE.
async function chargerFactures() {
  const corps = element('corps-factures');
  try {
    const donnees = await requeteApi(`/api/factures?page=0&size=${TAILLE_PAGE}`);
    const factures = extraireListe(donnees);
    majPastille('compteur-factures', donnees, factures);
    if (factures.length === 0) {
      corps.innerHTML = '<tr><td colspan="7" class="vide">Aucune facture.</td></tr>';
      return;
    }
    corps.innerHTML = factures.map((facture) => {
      const payee = facture.statut === 'PAYEE';
      const badgeStatut = payee
        ? '<span class="badge badge-ok">Payée</span>'
        : '<span class="badge badge-attention">Impayée</span>';
      const actions = [];
      if (payee) {
        actions.push(`<span class="texte-secondaire">${facture.datePaiement ? 'Payée le ' + echapperHtml(formaterDate(facture.datePaiement)) : '—'}</span>`);
      } else {
        actions.push(`<button type="button" class="btn btn-petit btn-primaire" data-action="payer-facture" data-id="${echapperHtml(facture.id)}">Payer</button>`);
      }
      actions.push(boutonSupprimer('supprimer-facture', facture.id, 'la facture ' + facture.numero));
      const action = `<div class="actions-cellule">${actions.join('')}</div>`;
      return `
        <tr>
          <td><strong>${echapperHtml(facture.numero)}</strong></td>
          <td class="cellule-compteur"><strong>${echapperHtml(facture.referenceCompteur)}</strong><br><small>#${echapperHtml(facture.compteurId)}</small></td>
          <td>${echapperHtml(formaterDate(facture.periodeDebut))} → ${echapperHtml(formaterDate(facture.periodeFin))}</td>
          <td>${echapperHtml(formaterQuantite(facture.consommationTotale))}</td>
          <td><strong>${echapperHtml(formaterMontant(facture.montant))}</strong></td>
          <td>${badgeStatut}</td>
          <td>${action}</td>
        </tr>`;
    }).join('');
  } catch (erreur) {
    corps.innerHTML = '<tr><td colspan="7" class="vide">Factures indisponibles.</td></tr>';
    afficherErreur(erreur);
  }
}

// Actions dynamiques des tableaux : paiement, lecture et suppression (admin ou proprietaire).
// Les suppressions sont confirmees puis appelees en DELETE sur le service concerne.
const ACTIONS_SUPPRESSION = {
  'supprimer-compteur': {
    chemin: '/api/compteurs/',
    libelle: 'Ce compteur',
    message: (id) => `Compteur #${id} supprimé.`,
    recharger: () => chargerCompteurs()
  },
  'supprimer-releve': {
    chemin: '/api/releves/',
    libelle: 'Ce relevé',
    message: (id) => `Relevé #${id} supprimé.`,
    recharger: () => chargerReleves()
  },
  'supprimer-notification': {
    chemin: '/api/notifications/',
    libelle: 'Cette notification',
    message: (id) => `Notification #${id} supprimée.`,
    recharger: () => chargerNotifications()
  },
  'supprimer-facture': {
    chemin: '/api/factures/',
    libelle: 'Cette facture',
    message: (id) => `Facture #${id} supprimée.`,
    recharger: () => chargerFactures()
  }
};

async function gererClicAction(evenement) {
  const bouton = evenement.target.closest('[data-action]');
  if (!bouton) {
    return;
  }
  const action = bouton.dataset.action;
  const id = bouton.dataset.id;
  bouton.disabled = true;
  try {
    if (action === 'payer-facture') {
      const facture = await requeteApi(`/api/factures/${encodeURIComponent(id)}/payer`, { methode: 'PATCH' });
      afficherBandeau('succes', `Facture ${facture.numero} payée${facture.datePaiement ? ' le ' + formaterDate(facture.datePaiement) : ''}.`);
      await chargerFactures();
    } else if (action === 'lire-notification') {
      await requeteApi(`/api/notifications/${encodeURIComponent(id)}/lue`, { methode: 'PATCH' });
      afficherBandeau('succes', `Notification #${id} marquée comme lue.`);
      await chargerNotifications();
    } else if (ACTIONS_SUPPRESSION[action]) {
      const suppression = ACTIONS_SUPPRESSION[action];
      if (!window.confirm(`${suppression.libelle} sera définitivement supprimé. Confirmer ?`)) {
        return;
      }
      await requeteApi(suppression.chemin + encodeURIComponent(id), { methode: 'DELETE' });
      masquerBandeau();
      afficherBandeau('succes', suppression.message(id));
      await suppression.recharger();
    }
  } catch (erreur) {
    afficherErreur(erreur);
  } finally {
    bouton.disabled = false;
  }
}

/* =====================================================================
   Espace administrateur : creer un compteur, saisir un releve, facturer
   ===================================================================== */

// Creation d'un compteur : POST /api/compteurs (ROLE_ADMIN).
function soumettreCreationCompteur(evenement) {
  evenement.preventDefault();
  const formulaire = evenement.currentTarget;
  return executerActionFormulaire(formulaire, async () => {
    const corps = {
      reference: element('compteur-reference').value.trim(),
      type: element('compteur-type').value,
      seuilMensuel: Number(element('compteur-seuil').value),
      emailClient: element('compteur-email').value.trim()
    };
    const compteur = await requeteApi('/api/compteurs', { methode: 'POST', corps });
    formulaire.reset();
    masquerBandeau();
    afficherBandeau('succes', `Compteur ${compteur.reference} créé (id ${compteur.id}).`);
    await chargerTableauDeBord();
  });
}

// Saisie d'un releve : POST /api/releves (ROLE_ADMIN).
// Un compteur inconnu renvoie 404 (via OpenFeign vers meter-service).
function soumettreCreationReleve(evenement) {
  evenement.preventDefault();
  const formulaire = evenement.currentTarget;
  return executerActionFormulaire(formulaire, async () => {
    const corps = {
      compteurId: Number(element('releve-compteur-id').value),
      valeur: Number(element('releve-valeur').value)
    };
    const releve = await requeteApi('/api/releves', { methode: 'POST', corps });
    element('releve-valeur').value = '';
    masquerBandeau();
    if (releve.depassement) {
      afficherBandeau('succes', `Relevé #${releve.id} enregistré : ${formaterQuantite(releve.valeur)} > seuil ${formaterQuantite(releve.seuilApplique)} pour ${releve.referenceCompteur}. Alerte publiée (email MailHog + notification).`);
      // La notification est creee de facon asynchrone par notification-service : on recharge un peu plus tard.
      setTimeout(chargerNotifications, 2000);
    } else {
      afficherBandeau('succes', `Relevé #${releve.id} enregistré : ${formaterQuantite(releve.valeur)} ≤ seuil ${formaterQuantite(releve.seuilApplique)} pour ${releve.referenceCompteur} (sous le seuil).`);
    }
    await chargerTableauDeBord();
  });
}

// Generation d'une facture : POST /api/factures/generer (ROLE_ADMIN).
function soumettreGenerationFacture(evenement) {
  evenement.preventDefault();
  const formulaire = evenement.currentTarget;
  return executerActionFormulaire(formulaire, async () => {
    const corps = {
      compteurId: Number(element('facture-compteur-id').value),
      periodeDebut: element('facture-debut').value,
      periodeFin: element('facture-fin').value
    };
    const facture = await requeteApi('/api/factures/generer', { methode: 'POST', corps });
    masquerBandeau();
    afficherBandeau('succes', `Facture ${facture.numero} générée : ${formaterQuantite(facture.consommationTotale)} unités, montant ${formaterMontant(facture.montant)} (${facture.statut}).`);
    // Retour au tableau de bord pour voir la facture et pouvoir la payer.
    activerOnglet('tableau-de-bord');
  });
}

// Pre-remplit la periode de facture avec le mois courant (1er jour -> dernier jour).
function initialiserPeriodeFacture() {
  const aujourdHui = new Date();
  const premierJour = new Date(aujourdHui.getFullYear(), aujourdHui.getMonth(), 1);
  const dernierJour = new Date(aujourdHui.getFullYear(), aujourdHui.getMonth() + 1, 0);
  const formatDateInput = (date) => {
    const annee = date.getFullYear();
    const mois = String(date.getMonth() + 1).padStart(2, '0');
    const jour = String(date.getDate()).padStart(2, '0');
    return `${annee}-${mois}-${jour}`;
  };
  element('facture-debut').value = formatDateInput(premierJour);
  element('facture-fin').value = formatDateInput(dernierJour);
}

/* =====================================================================
   Panneau simulateur (lecture seule pour CLIENT, pilotage pour ROLE_ADMIN)
   ===================================================================== */

// Execute une action asynchrone en desactivant le bouton declencheur.
async function executerActionBouton(bouton, action) {
  if (bouton) {
    bouton.disabled = true;
  }
  try {
    await action();
  } catch (erreur) {
    afficherErreur(erreur);
  } finally {
    if (bouton) {
      bouton.disabled = false;
    }
  }
}

// Construit les parametres optionnels de /api/simulateur/demarrer.
function construireParametresSimulateur() {
  const parametres = new URLSearchParams();
  const correspondances = [
    ['sim-compteur-id', 'compteurId'],
    ['sim-intervalle', 'intervalleSecondes'],
    ['sim-pas', 'pas'],
    ['sim-valeur-initiale', 'valeurInitiale']
  ];
  correspondances.forEach(([idChamp, nomParametre]) => {
    const valeur = element(idChamp).value.trim();
    if (valeur !== '') {
      parametres.set(nomParametre, valeur);
    }
  });
  return parametres;
}

// Formate la valeur pour l'ecran LCD : 5 chiffres avant la virgule et 1 apres
// (exemple : 450 -> "00450.0").
function formaterValeurLcd(valeur) {
  const nombre = Number(valeur);
  if (!Number.isFinite(nombre)) {
    return '-----.-';
  }
  const signe = nombre < 0 ? '-' : '';
  const parties = Math.abs(nombre).toFixed(1).split('.');
  return `${signe}${parties[0].padStart(5, '0')}.${parties[1]}`;
}

// Met a jour le compteur numerique : ecran LCD, reference, voyants et jauge.
// La reference et le seuil proviennent de la liste des compteurs (GET /api/compteurs)
// car GET /api/simulateur/statut ne renvoie que l'identifiant du compteur.
function afficherCompteurNumerique(statut) {
  const compteur = compteursParId.get(String(statut.compteurId));
  const seuil = compteur && Number.isFinite(Number(compteur.seuilMensuel))
    ? Number(compteur.seuilMensuel)
    : null;
  const valeur = Number.isFinite(Number(statut.valeurCourante)) ? Number(statut.valeurCourante) : 0;

  // Ecran LCD et reference du compteur
  element('compteur-valeur').textContent = formaterValeurLcd(valeur);
  element('compteur-num-reference').textContent = compteur && compteur.reference
    ? compteur.reference
    : '—';

  // Seuil depasse si le dernier releve l'indique ou si la valeur depasse le seuil connu
  const depassement = statut.dernierDepassement === true || (seuil !== null && valeur > seuil);
  element('voyant-normal').classList.toggle('allume', !depassement);
  element('voyant-alerte').classList.toggle('allume', depassement);
  element('voyant-alerte').classList.toggle('clignote', depassement);

  // Jauge relative au seuil : 100 % = seuil atteint (plafonnee visuellement a 100 %)
  const pourcentage = seuil !== null && seuil > 0
    ? Math.min(100, Math.max(0, (valeur / seuil) * 100))
    : 0;
  const texteJauge = seuil !== null && seuil > 0
    ? `${Math.round((valeur / seuil) * 100)} % du seuil`
    : (seuil !== null ? 'Seuil nul' : 'Seuil inconnu');
  const remplissage = element('jauge-remplissage');
  remplissage.style.width = pourcentage.toFixed(1) + '%';
  remplissage.classList.toggle('depasse', depassement);
  element('compteur-jauge-seuil').textContent = seuil !== null
    ? `Seuil d'alerte : ${formaterQuantite(seuil)} kWh`
    : "Seuil d'alerte : —";
  element('compteur-jauge-texte').textContent = texteJauge;
  const jauge = element('compteur-jauge');
  jauge.setAttribute('aria-valuenow', String(Math.round(pourcentage)));
  jauge.setAttribute('aria-valuetext', seuil !== null
    ? `${formaterQuantite(valeur)} kWh sur un seuil de ${formaterQuantite(seuil)} kWh (${texteJauge})`
    : `${formaterQuantite(valeur)} kWh (${texteJauge})`);
}

// Met a jour l'affichage du statut du simulateur et du compteur numerique.
function afficherStatutSimulateur(statut) {
  if (!statut) {
    return;
  }
  dernierStatutSimulateur = statut;
  const etat = element('statut-etat');
  etat.className = statut.actif ? 'badge badge-ok' : 'badge badge-neutre';
  etat.textContent = statut.actif ? 'En marche' : 'Arrêté';
  afficherCompteurNumerique(statut);
  element('statut-compteur').textContent = statut.compteurId !== null && statut.compteurId !== undefined
    ? '#' + statut.compteurId
    : '—';
  element('statut-intervalle').textContent = statut.intervalleSecondes !== null && statut.intervalleSecondes !== undefined
    ? statut.intervalleSecondes + ' s'
    : '—';
  element('statut-pas').textContent = formaterQuantite(statut.pas);
  element('statut-nombre-releves').textContent = statut.nombreRelevesEnvoyes !== null && statut.nombreRelevesEnvoyes !== undefined
    ? String(statut.nombreRelevesEnvoyes)
    : '—';
  element('statut-dernier-releve').textContent = statut.dernierReleveId !== null && statut.dernierReleveId !== undefined
    ? '#' + statut.dernierReleveId
    : '—';
  element('statut-dernier-depassement').textContent = statut.dernierDepassement === null || statut.dernierDepassement === undefined
    ? '—'
    : (statut.dernierDepassement ? 'Oui' : 'Non');
  element('statut-date-envoi').textContent = formaterDateHeure(statut.dateDernierEnvoi);
}

// Statut courant : GET /api/simulateur/statut (admin ou client en lecture seule).
// Retourne true si le statut a ete recupere, false en cas d'erreur.
async function chargerStatutSimulateur({ silencieux = false } = {}) {
  try {
    const statut = await requeteApi('/api/simulateur/statut');
    afficherStatutSimulateur(statut);
    return true;
  } catch (erreur) {
    if (!silencieux) {
      afficherErreur(erreur);
    }
    return false;
  }
}

// Demarrage : POST /api/simulateur/demarrer?compteurId=...&intervalleSecondes=...&pas=...&valeurInitiale=...
function demarrerSimulateur(evenement) {
  evenement.preventDefault();
  const bouton = element('form-simulateur').querySelector('button[type="submit"]');
  return executerActionBouton(bouton, async () => {
    const parametres = construireParametresSimulateur();
    const requete = parametres.toString() ? '?' + parametres.toString() : '';
    const statut = await requeteApi('/api/simulateur/demarrer' + requete, { methode: 'POST' });
    afficherStatutSimulateur(statut);
    masquerBandeau();
    afficherBandeau('succes', `Simulateur démarré : compteur #${statut.compteurId}, un relevé toutes les ${statut.intervalleSecondes} s (pas ${formaterQuantite(statut.pas)}).`);
  });
}

// Arret : POST /api/simulateur/arreter.
function arreterSimulateur() {
  return executerActionBouton(element('btn-sim-arreter'), async () => {
    const statut = await requeteApi('/api/simulateur/arreter', { methode: 'POST' });
    afficherStatutSimulateur(statut);
    masquerBandeau();
    afficherBandeau('succes', `Simulateur arrêté (${statut.nombreRelevesEnvoyes} relevé(s) envoyé(s), dernière valeur ${formaterQuantite(statut.valeurCourante)}).`);
  });
}

// Releve immediat : POST /api/simulateur/releve-immediat.
function envoyerReleveImmediat() {
  return executerActionBouton(element('btn-sim-releve'), async () => {
    const statut = await requeteApi('/api/simulateur/releve-immediat', { methode: 'POST' });
    afficherStatutSimulateur(statut);
    masquerBandeau();
    const alerte = statut.dernierDepassement ? ' (seuil dépassé : alerte publiée)' : '';
    afficherBandeau('succes', `Relevé immédiat envoyé : valeur ${formaterQuantite(statut.valeurCourante)}${alerte}.`);
    await chargerTableauDeBord();
  });
}

// Forcer un depassement : POST /api/simulateur/forcer-depassement.
function forcerDepassement() {
  return executerActionBouton(element('btn-sim-forcer'), async () => {
    const statut = await requeteApi('/api/simulateur/forcer-depassement', { methode: 'POST' });
    afficherStatutSimulateur(statut);
    masquerBandeau();
    afficherBandeau('succes', `Dépassement forcé : valeur ${formaterQuantite(statut.valeurCourante)} — email MailHog et notification attendus.`);
    await chargerTableauDeBord();
    setTimeout(chargerNotifications, 2000);
  });
}

// Rafraichissement automatique du statut lorsque le panneau simulateur est ouvert
// (admin comme client en lecture seule).
function demarrerMinuterieSimulateur() {
  arreterMinuterieSimulateur();
  minuterieSimulateur = setInterval(() => {
    if (vueActive === 'simulateur') {
      chargerStatutSimulateur({ silencieux: true });
    }
  }, DELAI_POLLING_SIMULATEUR_MS);
}

function arreterMinuterieSimulateur() {
  if (minuterieSimulateur !== null) {
    clearInterval(minuterieSimulateur);
    minuterieSimulateur = null;
  }
}

/* =====================================================================
   Initialisation de la page
   ===================================================================== */

function initialiser() {
  // Authentification
  element('form-connexion').addEventListener('submit', soumettreConnexion);
  element('form-inscription').addEventListener('submit', soumettreInscription);
  element('btn-deconnexion').addEventListener('click', deconnecter);
  // Les liens entre connexion et inscription effacent un eventuel message precedent.
  element('lien-vers-inscription').addEventListener('click', masquerBandeau);
  element('lien-vers-connexion').addEventListener('click', masquerBandeau);
  // Bascule des interfaces d'authentification via le fragment d'URL
  // (clic sur les liens ou bouton Retour / Avancer du navigateur).
  window.addEventListener('hashchange', () => {
    if (!element('vue-auth').hidden) {
      afficherInterfaceAuth(nomInterfaceAuthDepuisHash());
    } else if (window.location.hash.startsWith('#/')) {
      history.replaceState(null, '', window.location.pathname + window.location.search);
    }
  });

  // Bandeau et navigation
  element('btn-fermer-bandeau').addEventListener('click', masquerBandeau);
  element('btn-actualiser').addEventListener('click', () => executerActionBouton(element('btn-actualiser'), async () => {
    // Rafraichit les quatre tableaux et le statut du simulateur (admin comme client).
    await Promise.all([
      chargerTableauDeBord(),
      chargerStatutSimulateur({ silencieux: true })
    ]);
    masquerBandeau();
    afficherBandeau('succes', 'Tableau de bord actualisé.');
  }));
  document.querySelectorAll('.onglet').forEach((bouton) => {
    bouton.addEventListener('click', () => activerOnglet(bouton.dataset.vue));
  });

  // Actions dynamiques des tableaux (payer, marquer lue)
  document.addEventListener('click', gererClicAction);

  // Formulaires de l'espace administrateur
  element('form-compteur').addEventListener('submit', soumettreCreationCompteur);
  element('form-releve').addEventListener('submit', soumettreCreationReleve);
  element('form-facture').addEventListener('submit', soumettreGenerationFacture);

  // Panneau simulateur
  element('form-simulateur').addEventListener('submit', demarrerSimulateur);
  element('btn-sim-arreter').addEventListener('click', arreterSimulateur);
  element('btn-sim-releve').addEventListener('click', envoyerReleveImmediat);
  element('btn-sim-forcer').addEventListener('click', forcerDepassement);
  element('btn-sim-rafraichir').addEventListener('click', () => executerActionBouton(element('btn-sim-rafraichir'), async () => {
    if (await chargerStatutSimulateur({ silencieux: false })) {
      masquerBandeau();
      afficherBandeau('succes', 'Statut du simulateur actualisé.');
    }
  }));

  // Periode de facture par defaut (mois courant) puis restauration de session
  initialiserPeriodeFacture();
  initialiserSession();
}

document.addEventListener('DOMContentLoaded', initialiser);
