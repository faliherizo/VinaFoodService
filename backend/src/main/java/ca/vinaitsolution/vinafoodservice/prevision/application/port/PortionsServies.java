package ca.vinaitsolution.vinafoodservice.prevision.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.PortionServieVue;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.TypeRepasId;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Portions servies par mets (couche anticorruption vers la production, VF-17) : l'observation de la popularité. Seuls les mets dont
 * le service est saisi sont rendus ; une lecture qui dépasserait la borne de la production est refusée, jamais tronquée.
 */
public interface PortionsServies {

    List<PortionServieVue> servies(LocataireId locataire, Demande demande);

    /** Site, période (du premier au dernier jour inclus) et types de repas lus (vide : tous). */
    record Demande(SiteId site, LocalDate du, LocalDate au, Set<TypeRepasId> typesRepas) {

        public Demande {
            Objects.requireNonNull(site, "site");
            Objects.requireNonNull(du, "du");
            Objects.requireNonNull(au, "au");
            typesRepas = Set.copyOf(typesRepas);
        }
    }
}
