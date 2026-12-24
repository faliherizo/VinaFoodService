package ca.vinaitsolution.vinafoodservice.prevision.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.Cedule;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.Contingent;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.exception.CeduleDejaDefinie;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.exception.LectureCedulesTropVaste;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.exception.NomContingentDejaUtilise;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.CeduleRepository;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.ContingentRepository;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.ContingentId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SiteId;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** Doublure des deux ports d'écriture ; mêmes garanties que les adaptateurs JPA (suite de contrat). */
public final class ContingentRepositoryMemoire implements ContingentRepository, CeduleRepository {

    private final List<Contingent> contingents = new ArrayList<>();
    private final List<Cedule> cedules = new ArrayList<>();

    @Override
    public void ajouter(Contingent contingent) {
        if (contingents.stream().anyMatch(existant -> existant.locataire().equals(contingent.locataire())
                && existant.nom().equals(contingent.nom()))) {
            throw new NomContingentDejaUtilise();
        }
        contingents.add(contingent);
    }

    @Override
    public Optional<Contingent> charger(LocataireId locataire, ContingentId contingent) {
        return contingents.stream().filter(existant -> existant.locataire().equals(locataire) && existant.id().equals(contingent))
                .findFirst();
    }

    @Override
    public List<Contingent> lister(LocataireId locataire) {
        return contingents.stream().filter(existant -> existant.locataire().equals(locataire))
                .sorted(Comparator.comparing(existant -> existant.nom().valeur())).limit(ContingentRepository.LIMITE).toList();
    }

    @Override
    public long compterContingents(LocataireId locataire) {
        return contingents.stream().filter(existant -> existant.locataire().equals(locataire)).count();
    }

    @Override
    public long compterCedules(LocataireId locataire) {
        return cedules.stream().filter(existante -> existante.locataire().equals(locataire)).count();
    }

    @Override
    public void ajouter(Cedule cedule) {
        if (cedules.stream().anyMatch(existante -> existante.locataire().equals(cedule.locataire())
                && existante.affectation().equals(cedule.affectation())
                && existante.premiereArrivee().equals(cedule.premiereArrivee()))) {
            throw new CeduleDejaDefinie();
        }
        cedules.add(cedule);
    }

    @Override
    public List<Cedule> desContingents(LocataireId locataire, Collection<ContingentId> contingents) {
        if (contingents.size() > CeduleRepository.CONTINGENTS_MAX) {
            throw new LectureCedulesTropVaste();
        }
        return trier(cedules.stream().filter(cedule -> cedule.locataire().equals(locataire)
                && contingents.contains(cedule.contingent())).toList());
    }

    @Override
    public List<Cedule> duSite(LocataireId locataire, SiteId site) {
        return trier(cedules.stream().filter(cedule -> cedule.locataire().equals(locataire) && cedule.site().equals(site)).toList());
    }

    @Override
    public List<Cedule> desSites(LocataireId locataire, Set<SiteId> sites) {
        return trier(cedules.stream().filter(cedule -> cedule.locataire().equals(locataire) && sites.contains(cedule.site())).toList());
    }

    private static List<Cedule> trier(List<Cedule> retenues) {
        return retenues.stream().sorted(Comparator.comparing(Cedule::premiereArrivee)).limit(CeduleRepository.LIMITE).toList();
    }
}
