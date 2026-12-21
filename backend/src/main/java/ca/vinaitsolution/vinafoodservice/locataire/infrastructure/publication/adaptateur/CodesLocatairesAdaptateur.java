package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.port.CodesLocataires;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteePlateforme;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.depot.LocataireDepot;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Code public d'un tenant (connexion locale, VM-02). Le code désigne le tenant avant que celui-ci soit connu : lecture en portée
 * plateforme, limitée à l'identifiant d'un tenant actif ; la lecture inverse se fait dans la portée du tenant lui-même.
 */
@Component
public class CodesLocatairesAdaptateur implements CodesLocataires {

    private final LocataireDepot depot;
    private final PorteePlateforme plateforme;
    private final PorteeLocataire locataire;

    public CodesLocatairesAdaptateur(LocataireDepot depot, PorteePlateforme plateforme, PorteeLocataire locataire) {
        this.depot = depot;
        this.plateforme = plateforme;
        this.locataire = locataire;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<LocataireId> actifParCode(String code) {
        plateforme.appliquer();
        return depot.actifParCode(code).map(LocataireId::new);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<String> codeDe(LocataireId tenant) {
        locataire.appliquer(tenant);
        return depot.code(tenant.valeur());
    }
}
