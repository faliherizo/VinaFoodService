package ca.vinaitsolution.vinafoodservice.organisation.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.Installation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.LieuStockage;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.Region;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.exception.CodeDejaUtilise;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.InstallationRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.LieuStockageRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.RegionRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.InstallationId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.RegionId;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Doublure des trois ports d'écriture ; mêmes garanties que l'adaptateur JDBC (suite de contrat). */
public final class InstallationRepositoryMemoire implements InstallationRepository, LieuStockageRepository, RegionRepository {

    private final Map<List<Object>, Installation> installations = new HashMap<>();
    private final List<LieuStockage> lieux = new ArrayList<>();
    private final List<Region> regions = new ArrayList<>();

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
    public void ajouter(LieuStockage lieu) {
        if (lieux.stream().anyMatch(existant -> existant.installation().equals(lieu.installation())
                && existant.description().code().equals(lieu.description().code()))) {
            throw new CodeDejaUtilise(CodeDejaUtilise.LIEU_STOCKAGE);
        }
        lieux.add(lieu);
    }

    @Override
    public void ajouter(Region region) {
        if (regions.stream().anyMatch(existante -> existante.locataire().equals(region.locataire())
                && existante.description().code().equals(region.description().code()))) {
            throw new CodeDejaUtilise(CodeDejaUtilise.REGION);
        }
        regions.add(region);
    }

    @Override
    public boolean existe(LocataireId locataire, RegionId region) {
        return regions.stream().anyMatch(existante -> existante.locataire().equals(locataire) && existante.id().equals(region));
    }

    public List<LieuStockage> lieux() {
        return List.copyOf(lieux);
    }

    public List<Region> regions() {
        return List.copyOf(regions);
    }

    private static Installation copie(Installation installation) {
        Installation copie = new Installation(installation.id(), installation.locataire(), installation.description(),
                installation.implantation());
        installation.type().ifPresent(copie::classer);
        return copie;
    }
}
