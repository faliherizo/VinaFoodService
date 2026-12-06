package ca.vinaitsolution.vinafoodservice.prevision.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.SurplusUtilisables;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.TypeRepasId;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Doublure en mémoire des surplus (VF-18) : utilisables à un repas s'ils sont inscrits au plus tard ce jour, que leur limite n'est pas
 * passée et qu'ils ne viennent pas de ce repas ; additionnés par mets.
 */
public final class SurplusUtilisablesMemoire implements SurplusUtilisables {

    private final List<Inscrit> inscrits = new ArrayList<>();

    /** Un surplus inscrit : tenant, site, repas qui l'a laissé, mets, portions et date limite. */
    public record Inscrit(LocataireId locataire, SiteId site, Laisse laisse, RecetteId recette, BigDecimal portions,
                          LocalDate utiliserAuPlusTard) {
    }

    /** Jour et type du repas qui a laissé le surplus. */
    public record Laisse(LocalDate jour, TypeRepasId repas) {
    }

    public SurplusUtilisablesMemoire inscrire(Inscrit inscrit) {
        inscrits.add(inscrit);
        return this;
    }

    @Override
    public Map<RecetteId, BigDecimal> portions(LocataireId locataire, Demande demande) {
        return inscrits.stream().filter(inscrit -> inscrit.locataire().equals(locataire) && inscrit.site().equals(demande.site()))
                .filter(inscrit -> demande.recettes().contains(inscrit.recette()))
                .filter(inscrit -> !inscrit.laisse().jour().isAfter(demande.jour())
                        && !inscrit.utiliserAuPlusTard().isBefore(demande.jour()))
                .filter(inscrit -> !inscrit.laisse().equals(new Laisse(demande.jour(), demande.repas())))
                .collect(Collectors.toUnmodifiableMap(Inscrit::recette, Inscrit::portions, BigDecimal::add));
    }
}
