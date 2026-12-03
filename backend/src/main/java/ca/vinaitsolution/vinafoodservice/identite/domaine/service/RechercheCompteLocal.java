package ca.vinaitsolution.vinafoodservice.identite.domaine.service;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.CompteLocal;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.ParametresConnexionLocale;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Utilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.CompteLocalRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.ParametresConnexionLocaleRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.UtilisateurRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SujetUtilisateur;

import java.util.Objects;
import java.util.Optional;

/**
 * Compte local auquel une personne non connectée peut prétendre : connexion locale active dans le tenant, utilisateur actif de cet
 * identifiant, compte local ouvert. Toute autre situation rend « rien », sans distinction (anti-énumération, VM-02 CA-2 et CA-5).
 */
public final class RechercheCompteLocal {

    private final ParametresConnexionLocaleRepository parametres;
    private final UtilisateurRepository utilisateurs;
    private final CompteLocalRepository comptes;

    /** Compte trouvé, avec les paramètres du tenant et l'utilisateur auxquels il se rapporte. */
    public record CompteTrouve(ParametresConnexionLocale parametres, Utilisateur utilisateur, CompteLocal compte) {

        public CompteTrouve {
            Objects.requireNonNull(parametres, "parametres");
            Objects.requireNonNull(utilisateur, "utilisateur");
            Objects.requireNonNull(compte, "compte");
        }
    }

    public RechercheCompteLocal(ParametresConnexionLocaleRepository parametres, UtilisateurRepository utilisateurs,
                                CompteLocalRepository comptes) {
        this.parametres = Objects.requireNonNull(parametres, "parametres");
        this.utilisateurs = Objects.requireNonNull(utilisateurs, "utilisateurs");
        this.comptes = Objects.requireNonNull(comptes, "comptes");
    }

    public Optional<CompteTrouve> rechercher(LocataireId locataire, SujetUtilisateur identifiant) {
        return parametres.charger(locataire).filter(ParametresConnexionLocale::estActive)
                .flatMap(actifs -> utilisateurs.parSujet(locataire, identifiant).filter(Utilisateur::estActif)
                        .flatMap(utilisateur -> comptes.charger(locataire, utilisateur.id())
                                .map(compte -> new CompteTrouve(actifs, utilisateur, compte))));
    }
}
