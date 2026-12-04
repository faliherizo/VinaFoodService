package ca.vinaitsolution.vinafoodservice.prevision.domaine.service;

import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.Cedule;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.ContingentId;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.BinaryOperator;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Présences des contingents sur un site (VF-07a, CA-4), calculées sur les cédules de ce site : pour chaque contingent, la cédule
 * en vigueur un jour est celle dont la première arrivée est la plus récente sans dépasser ce jour.
 */
public final class PresencesSite {

    private static final BinaryOperator<Cedule> LA_PLUS_RECENTE =
            (une, autre) -> une.premiereArrivee().isAfter(autre.premiereArrivee()) ? une : autre;

    private final List<Cedule> cedules;

    public PresencesSite(List<Cedule> cedules) {
        this.cedules = List.copyOf(cedules);
    }

    /** Cédules en vigueur ce jour, une par contingent, ordonnées par identifiant de contingent (ordre stable). */
    public List<Cedule> enVigueur(LocalDate jour) {
        Map<ContingentId, Cedule> parContingent = cedules.stream().filter(cedule -> cedule.estCommenceeLe(jour))
                .collect(Collectors.toMap(Cedule::contingent, Function.identity(), LA_PLUS_RECENTE));
        return parContingent.values().stream()
                .sorted(Comparator.comparing(cedule -> cedule.contingent().valeur())).toList();
    }

    /** Cédules en vigueur ce jour dont le contingent est présent. */
    public List<Cedule> presentes(LocalDate jour) {
        return enVigueur(jour).stream().filter(cedule -> cedule.estPresentLe(jour)).toList();
    }
}
