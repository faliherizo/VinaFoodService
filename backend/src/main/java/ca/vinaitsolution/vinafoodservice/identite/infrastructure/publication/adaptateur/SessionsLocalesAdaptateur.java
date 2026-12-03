package ca.vinaitsolution.vinafoodservice.identite.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.port.SessionsLocales;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.MethodeAuthentification;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.depot.CompteAnnuaireDepot;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.depot.CompteLocalDepot;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Génération en vigueur du compte d'un sujet pour la méthode de sa session — compte local (ADR 0039) ou compte d'annuaire (ADR 0045) —,
 * lue à chaque requête d'une session de la plateforme, dans la portée du tenant. Méthode inconnue : session refusée.
 */
@Component
public class SessionsLocalesAdaptateur implements SessionsLocales {

    private final CompteLocalDepot comptes;
    private final CompteAnnuaireDepot annuaire;
    private final PorteeLocataire portee;

    public SessionsLocalesAdaptateur(CompteLocalDepot comptes, CompteAnnuaireDepot annuaire, PorteeLocataire portee) {
        this.comptes = comptes;
        this.annuaire = annuaire;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean estEnVigueur(LocataireId locataire, String sujet, String methode, int generation) {
        portee.appliquer(locataire);
        Optional<Integer> courante = MethodeAuthentification.parCode(methode).flatMap(connue -> connue == MethodeAuthentification.ANNUAIRE
                ? annuaire.generationDuSujet(locataire.valeur(), sujet) : comptes.generationDuSujet(locataire.valeur(), sujet));
        return courante.filter(valeur -> valeur == generation).isPresent();
    }
}
