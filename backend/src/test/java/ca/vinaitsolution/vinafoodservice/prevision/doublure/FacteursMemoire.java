package ca.vinaitsolution.vinafoodservice.prevision.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.FacteurPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.FacteurRepository;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.FacteurId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SiteId;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** Doublure en mémoire des facteurs de prévision (VF-16). */
public final class FacteursMemoire implements FacteurRepository {

    private final List<FacteurPrevision> facteurs = new ArrayList<>();

    @Override
    public void ajouter(FacteurPrevision facteur) {
        facteurs.add(facteur);
    }

    @Override
    public Optional<FacteurPrevision> charger(LocataireId locataire, FacteurId id) {
        return facteurs.stream().filter(facteur -> facteur.locataire().equals(locataire) && facteur.id().equals(id)).findFirst();
    }

    @Override
    public void retirer(LocataireId locataire, FacteurId id) {
        facteurs.removeIf(facteur -> facteur.locataire().equals(locataire) && facteur.id().equals(id));
    }

    @Override
    public List<FacteurPrevision> duSite(LocataireId locataire, SiteId site, LocalDate du, LocalDate au) {
        return facteurs.stream().filter(facteur -> facteur.locataire().equals(locataire) && facteur.site().equals(site)
                        && !facteur.portee().periode().du().isAfter(au) && !facteur.portee().periode().au().isBefore(du))
                .sorted(Comparator.comparing(facteur -> facteur.portee().periode().du())).toList();
    }

    @Override
    public List<FacteurPrevision> desSites(LocataireId locataire, Set<SiteId> sites, LocalDate du, LocalDate au) {
        return sites.stream().flatMap(site -> duSite(locataire, site, du, au).stream()).limit(LIMITE).toList();
    }

    @Override
    public long compter(LocataireId locataire) {
        return facteurs.stream().filter(facteur -> facteur.locataire().equals(locataire)).count();
    }
}
