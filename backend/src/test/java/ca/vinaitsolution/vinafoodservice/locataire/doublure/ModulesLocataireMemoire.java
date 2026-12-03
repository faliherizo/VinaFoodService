package ca.vinaitsolution.vinafoodservice.locataire.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.ModulesLocataireLecture;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.ModulesLocataire;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.ModulesLocataireRepository;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.CodeModule;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.OffreId;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/** Doublure de l'accès fonctionnel : un tenant n'existe qu'une fois inscrit (comme une ligne du registre), avec les modules
 * inactifs par défaut du registre (microbiologie, VM-05 : à activer par la console). */
public class ModulesLocataireMemoire implements ModulesLocataireRepository, ModulesLocataireLecture {

    private final Map<LocataireId, ModulesLocataire> registre = new HashMap<>();

    public void inscrire(LocataireId locataire) {
        registre.put(locataire, new ModulesLocataire(locataire, Set.of(new CodeModule("microbiologie"))));
    }

    /** Vrai si un tenant inscrit a cette offre. */
    public boolean aUnTenant(OffreId offre) {
        return registre.values().stream().anyMatch(modules -> modules.offre().filter(offre::equals).isPresent());
    }

    /** Offre du tenant, s'il en a une. */
    public Optional<OffreId> offreDe(LocataireId locataire) {
        return Optional.ofNullable(registre.get(locataire)).flatMap(ModulesLocataire::offre);
    }

    @Override
    public Optional<ModulesLocataire> charger(LocataireId locataire) {
        return Optional.ofNullable(registre.get(locataire));
    }

    @Override
    public void enregistrer(ModulesLocataire modules) {
        registre.computeIfPresent(modules.locataire(), (locataire, avant) -> modules);
    }

    @Override
    public Optional<Set<String>> inactifs(LocataireId locataire) {
        return Optional.ofNullable(registre.get(locataire))
                .map(modules -> modules.inactifs().stream().map(CodeModule::valeur).collect(Collectors.toSet()));
    }
}
