package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.port.RegistreLocataires;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.depot.LocataireDepot;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Contrôle du tenant actif à chaque requête (ADR 0011) : lu dans la portée du tenant lui-même, la RLS ne lui montre que sa
 * ligne. Inconnu = refusé (échec fermé).
 */
@Component
public class RegistreLocatairesAdaptateur implements RegistreLocataires {

    private final LocataireDepot depot;
    private final PorteeLocataire portee;

    public RegistreLocatairesAdaptateur(LocataireDepot depot, PorteeLocataire portee) {
        this.depot = depot;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean estActif(LocataireId locataire) {
        portee.appliquer(locataire);
        return depot.existsByIdAndMotifSuspensionIsNull(locataire.valeur());
    }

    @Override
    @Transactional(readOnly = true)
    public boolean estAdministrateurInitial(LocataireId locataire, String sujet) {
        portee.appliquer(locataire);
        return depot.existsByIdAndAdministrateurInitial(locataire.valeur(), sujet);
    }
}
