package ca.vinaitsolution.vinafoodservice.organisation.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.Installation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.Unite;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.exception.CodeDejaUtilise;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.InstallationRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.UniteRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.InstallationId;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Doublure des deux ports d'écriture ; mêmes garanties que l'adaptateur JDBC (suite de contrat). */
public final class InstallationRepositoryMemoire implements InstallationRepository, UniteRepository {

    private final Map<List<Object>, Installation> installations = new HashMap<>();
    private final List<Unite> unites = new ArrayList<>();

    @Override
    public void ajouter(Installation installation) {
        if (installations.values().stream().anyMatch(existante -> existante.locataire().equals(installation.locataire())
                && existante.description().code().equals(installation.description().code()))) {
            throw new CodeDejaUtilise(CodeDejaUtilise.INSTALLATION);
        }
        installations.put(List.of(installation.locataire(), installation.id()), copie(installation));
    }

    @Override
    public void mettreAJour(Installation installation) {
        installations.replace(List.of(installation.locataire(), installation.id()), copie(installation));
    }

    @Override
    public Optional<Installation> charger(LocataireId locataire, InstallationId id) {
        return Optional.ofNullable(installations.get(List.of(locataire, id))).map(InstallationRepositoryMemoire::copie);
    }

    @Override
    public void ajouter(Unite unite) {
        if (unites.stream().anyMatch(existante -> existante.installation().equals(unite.installation())
                && existante.description().code().equals(unite.description().code()))) {
            throw new CodeDejaUtilise(CodeDejaUtilise.UNITE);
        }
        unites.add(unite);
    }

    public List<Unite> unites() {
        return List.copyOf(unites);
    }

    private static Installation copie(Installation installation) {
        Installation copie = new Installation(installation.id(), installation.locataire(), installation.description(),
                installation.periode());
        installation.type().ifPresent(copie::classer);
        return copie;
    }
}
