package ca.vinaitsolution.vinafoodservice.prevision.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.PortionsServies;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.PortionServieVue;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SiteId;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Doublure en mémoire des portions servies (VF-17) : seuls des services saisis y sont ajoutés, rendus par jour puis par repas. */
public final class PortionsServiesMemoire implements PortionsServies {

    private final List<Servie> servies = new ArrayList<>();

    /** Portion servie d'un mets, rattachée à son tenant et à son site. */
    private record Servie(LocataireId locataire, SiteId site, PortionServieVue portion) {
    }

    public PortionsServiesMemoire ajouter(LocataireId locataire, SiteId site, PortionServieVue portion) {
        servies.add(new Servie(locataire, site, portion));
        return this;
    }

    @Override
    public List<PortionServieVue> servies(LocataireId locataire, Demande demande) {
        return servies.stream().filter(servie -> servie.locataire().equals(locataire) && servie.site().equals(demande.site()))
                .map(Servie::portion)
                .filter(portion -> !portion.jour().isBefore(demande.du()) && !portion.jour().isAfter(demande.au()))
                .filter(portion -> demande.typesRepas().isEmpty() || demande.typesRepas().contains(portion.typeRepas()))
                .sorted(Comparator.comparing(PortionServieVue::jour)).toList();
    }
}
