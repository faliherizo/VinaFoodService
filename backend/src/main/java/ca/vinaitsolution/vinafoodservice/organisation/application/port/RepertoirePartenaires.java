package ca.vinaitsolution.vinafoodservice.organisation.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.PartenaireVue;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Port publié aux autres modules : les organisations partenaires du tenant et les sites qu'elles desservent aujourd'hui (ADR 0101). */
public interface RepertoirePartenaires {

    /** Vide si l'identifiant (UUID textuel) ne désigne aucun partenaire du tenant. */
    Optional<PartenaireVue> partenaire(LocataireId locataire, String partenaireId);

    /** Sites où le partenaire a une affectation en cours au jour de l'horloge ; vide pour un partenaire inconnu, un identifiant mal formé
     * ou un fournisseur. */
    @ReferentielBorne
    Set<UUID> sitesDesservis(LocataireId locataire, String partenaireId);
}
