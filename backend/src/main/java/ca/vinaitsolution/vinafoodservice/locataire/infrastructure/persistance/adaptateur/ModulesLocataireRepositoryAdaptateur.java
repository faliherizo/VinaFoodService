package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteePlateforme;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.ModulesLocataireLecture;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.ModulesLocataire;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.ModulesLocataireRepository;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.CodeModule;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.OffreId;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.depot.AccesFonctionnelDepot;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.enregistrement.AccesFonctionnelEnregistrement;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.mappeur.ListeModulesMappeur;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Accès fonctionnel dans le registre des tenants (colonnes {@code modules_inactifs} et {@code offre_id}), en portée plateforme
 * (ADR 0011, ADR 0019, ADR 0020).
 */
@Repository
public class ModulesLocataireRepositoryAdaptateur implements ModulesLocataireRepository, ModulesLocataireLecture {

    private final AccesFonctionnelDepot depot;
    private final PorteePlateforme portee;

    public ModulesLocataireRepositoryAdaptateur(AccesFonctionnelDepot depot, PorteePlateforme portee) {
        this.depot = depot;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ModulesLocataire> charger(LocataireId locataire) {
        portee.appliquer();
        return depot.acces(locataire.valeur()).map(ligne -> acces(locataire, ligne));
    }

    private static ModulesLocataire acces(LocataireId locataire, AccesFonctionnelEnregistrement ligne) {
        Set<CodeModule> inactifs = ListeModulesMappeur.codes(ligne.modulesInactifs()).stream().map(CodeModule::new)
                .collect(Collectors.toSet());
        return new ModulesLocataire(locataire, inactifs, Optional.ofNullable(ligne.offre()).map(OffreId::new));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Set<String>> inactifs(LocataireId locataire) {
        portee.appliquer();
        return depot.acces(locataire.valeur()).map(AccesFonctionnelEnregistrement::modulesInactifs).map(ListeModulesMappeur::codes);
    }

    @Override
    @Transactional
    public void enregistrer(ModulesLocataire modules) {
        portee.appliquer();
        depot.definir(modules.locataire().valeur(),
                ListeModulesMappeur.colonne(modules.inactifs().stream().map(CodeModule::valeur).toList()),
                modules.offre().map(OffreId::valeur).orElse(null));
    }
}
