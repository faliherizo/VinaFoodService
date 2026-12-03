package ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.CodesLocataires;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.DefinirMotDePasseCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.port.GenerateurJetonReinitialisation;
import ca.vinaitsolution.vinafoodservice.identite.application.port.HachageMotDePasse;
import ca.vinaitsolution.vinafoodservice.identite.application.port.UniteDeTravail;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.CompteLocal;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.LienReinitialisation;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.ParametresConnexionLocale;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Utilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.LienReinitialisationInvalide;
import ca.vinaitsolution.vinafoodservice.identite.domaine.politique.PolitiqueMotDePasse;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.CompteLocalRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.LienReinitialisationRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.ParametresConnexionLocaleRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.UtilisateurRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.EmpreinteMotDePasse;

import java.time.Instant;

/**
 * Définit le mot de passe par le lien reçu (DV-4.6, DV-4.7). La politique est vérifiée <b>avant</b> de consommer le lien (un refus ne le
 * brûle pas) ; le lien ne sert qu'une fois ; la génération du compte avance, ce qui ferme toutes les sessions ouvertes (CA-7).
 */
public class DefinirMotDePasseGestionnaire {

    private final Donnees donnees;
    private final Services services;

    /** Ports de données du module. */
    public record Donnees(ParametresConnexionLocaleRepository parametres, UtilisateurRepository utilisateurs, CompteLocalRepository comptes,
                          LienReinitialisationRepository liens) {
    }

    /** Tenant par son code, empreinte du jeton, hachage, unité de travail et horloge. */
    public record Services(CodesLocataires codes, GenerateurJetonReinitialisation generateur, HachageMotDePasse hachage,
                           UniteDeTravail unite, Horloge horloge) {
    }

    private record Cible(Utilisateur utilisateur, ParametresConnexionLocale parametres) {
    }

    public DefinirMotDePasseGestionnaire(Donnees donnees, Services services) {
        this.donnees = donnees;
        this.services = services;
    }

    /**
     * Tenant résolu (portée plateforme) et nouvelle empreinte calculée (permis Argon2id) AVANT l'unité de travail : seuls la
     * consommation du lien et la réécriture du compte verrouillé y sont, tout ou rien, sans mise à jour perdue.
     */
    public void traiter(DefinirMotDePasseCommande commande) {
        LocataireId locataire = services.codes().actifParCode(commande.organisation().valeur())
                .orElseThrow(LienReinitialisationInvalide::new);
        Instant maintenant = services.horloge().maintenant();
        LienReinitialisation lien = donnees.liens().parEmpreinte(locataire, services.generateur().empreinte(commande.jeton()))
                .filter(trouve -> !trouve.estExpire(maintenant)).orElseThrow(LienReinitialisationInvalide::new);
        Cible cible = cible(locataire, lien);
        new PolitiqueMotDePasse(cible.parametres().longueurMinimale())
                .verifier(commande.motDePasse(), cible.utilisateur().identite().sujet());
        EmpreinteMotDePasse nouvelle = services.hachage().hacher(commande.motDePasse());
        services.unite().executer(() -> {
            redefinir(locataire, lien, nouvelle);
            return null;
        });
    }

    private void redefinir(LocataireId locataire, LienReinitialisation lien, EmpreinteMotDePasse nouvelle) {
        if (!donnees.liens().consommer(lien)) {
            throw new LienReinitialisationInvalide();
        }
        CompteLocal compte = donnees.comptes().chargerPourModification(locataire, lien.utilisateur())
                .orElseThrow(LienReinitialisationInvalide::new);
        compte.definirMotDePasse(nouvelle);
        donnees.comptes().enregistrer(compte);
    }

    private Cible cible(LocataireId locataire, LienReinitialisation lien) {
        Utilisateur utilisateur = donnees.utilisateurs().charger(locataire, lien.utilisateur()).filter(Utilisateur::estActif)
                .orElseThrow(LienReinitialisationInvalide::new);
        donnees.comptes().charger(locataire, lien.utilisateur()).orElseThrow(LienReinitialisationInvalide::new);
        ParametresConnexionLocale parametres = donnees.parametres().charger(locataire).filter(ParametresConnexionLocale::estActive)
                .orElseThrow(LienReinitialisationInvalide::new);
        return new Cible(utilisateur, parametres);
    }
}
