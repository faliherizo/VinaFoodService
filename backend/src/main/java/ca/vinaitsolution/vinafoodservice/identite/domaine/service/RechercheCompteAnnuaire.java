package ca.vinaitsolution.vinafoodservice.identite.domaine.service;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.CompteAnnuaire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Utilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.CompteAnnuaireRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.ParametresAnnuaireRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.UtilisateurRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SujetUtilisateur;

import java.util.Objects;
import java.util.Optional;

/** Compte d'annuaire encore valable d'un sujet : annuaire actif dans le tenant, utilisateur actif, compte ouvert (ADR 0045). */
public final class RechercheCompteAnnuaire {

    private final ParametresAnnuaireRepository parametres;
    private final UtilisateurRepository utilisateurs;
    private final CompteAnnuaireRepository comptes;

    public RechercheCompteAnnuaire(ParametresAnnuaireRepository parametres, UtilisateurRepository utilisateurs,
                                   CompteAnnuaireRepository comptes) {
        this.parametres = Objects.requireNonNull(parametres, "parametres");
        this.utilisateurs = Objects.requireNonNull(utilisateurs, "utilisateurs");
        this.comptes = Objects.requireNonNull(comptes, "comptes");
    }

    public Optional<CompteAnnuaire> rechercher(LocataireId locataire, SujetUtilisateur sujet) {
        return parametres.charger(locataire).active()
                .flatMap(configuration -> utilisateurs.parSujet(locataire, sujet).filter(Utilisateur::estActif))
                .flatMap(utilisateur -> comptes.charger(locataire, utilisateur.id()));
    }
}
