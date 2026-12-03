package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.port.AnnuaireAuteurs;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.depot.UtilisateurDepot;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa.UtilisateurJpa;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/** Nom affiché des comptes du tenant, publié aux autres modules pour nommer l'auteur d'une version (ADR 0040). */
@Repository
public class AnnuaireAuteursAdaptateur implements AnnuaireAuteurs {

    private final UtilisateurDepot utilisateurs;
    private final PorteeLocataire portee;

    public AnnuaireAuteursAdaptateur(UtilisateurDepot utilisateurs, PorteeLocataire portee) {
        this.utilisateurs = utilisateurs;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<String> nomAffiche(LocataireId locataire, Acteur auteur) {
        portee.appliquer(locataire);
        return utilisateurs.findByLocataireIdAndSujet(locataire.valeur(), auteur.sujet()).map(UtilisateurJpa::nomAffiche);
    }
}
