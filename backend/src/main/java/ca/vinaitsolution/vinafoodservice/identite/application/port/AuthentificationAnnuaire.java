package ca.vinaitsolution.vinafoodservice.identite.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.PersonneAnnuaireVue;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.ParametresAnnuaire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.MotDePasse;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SujetUtilisateur;

import java.util.Optional;

/**
 * Liaison LDAPS à l'annuaire de l'organisme (DV-4.3, ADR 0045) : recherche de la personne par le compte de service, liaison avec ses
 * propres identifiants, lecture de ses groupes. Liaisons simultanées bornées.
 */
public interface AuthentificationAnnuaire {

    /**
     * La personne et ses groupes si l'annuaire accepte ce mot de passe ; rien s'il le refuse, si l'identifiant est inconnu ou ambigu.
     *
     * @throws ca.vinaitsolution.vinafoodservice.identite.domaine.exception.AnnuaireIndisponible annuaire injoignable, certificat refusé,
     *                                                                                     secret absent ou compte de service refusé
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.CapaciteDepassee       liaisons simultanées épuisées
     */
    Optional<PersonneAnnuaireVue> authentifier(LocataireId locataire, ParametresAnnuaire.Configuration configuration,
                                               SujetUtilisateur identifiant, MotDePasse motDePasse);

    /**
     * L'annuaire répond-il au compte de service ? Sonde sans la personne (aucune liaison à son nom, donc aucun verrouillage AD), sous
     * les mêmes permis que {@link #authentifier} : la panne se décide ainsi AVANT de savoir si l'identifiant désigne un utilisateur,
     * et un identifiant inconnu reçoit la même réponse qu'un inscrit (ADR 0045, anti-énumération).
     *
     * @throws ca.vinaitsolution.vinafoodservice.identite.domaine.exception.AnnuaireIndisponible mêmes causes que {@link #authentifier}
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.CapaciteDepassee       liaisons simultanées épuisées
     */
    void verifierDisponibilite(LocataireId locataire, ParametresAnnuaire.Configuration configuration);
}
