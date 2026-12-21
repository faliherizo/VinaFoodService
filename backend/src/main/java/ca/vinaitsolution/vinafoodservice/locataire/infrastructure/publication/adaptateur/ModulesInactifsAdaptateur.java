package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ModulesInactifs;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.depot.AccesFonctionnelDepot;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.enregistrement.AccesFonctionnelEnregistrement;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.mappeur.ListeModulesMappeur;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

/**
 * Modules désactivés du tenant, lus à chaque requête dans la portée du tenant lui-même (la RLS ne lui montre que sa ligne), comme
 * son statut actif (ADR 0019). Tenant inconnu : aucun module désactivé (son jeton est déjà refusé par le contrôle du tenant actif).
 */
@Component
public class ModulesInactifsAdaptateur implements ModulesInactifs {

    private final AccesFonctionnelDepot depot;
    private final PorteeLocataire portee;

    public ModulesInactifsAdaptateur(AccesFonctionnelDepot depot, PorteeLocataire portee) {
        this.depot = depot;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Set<String> modulesInactifs(LocataireId locataire) {
        portee.appliquer(locataire);
        return depot.acces(locataire.valeur()).map(AccesFonctionnelEnregistrement::modulesInactifs).map(ListeModulesMappeur::codes)
                .orElse(Set.of());
    }
}
