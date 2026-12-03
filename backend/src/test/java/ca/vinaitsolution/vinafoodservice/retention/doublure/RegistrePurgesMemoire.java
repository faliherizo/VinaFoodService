package ca.vinaitsolution.vinafoodservice.retention.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.retention.application.port.PurgeLecture;
import ca.vinaitsolution.vinafoodservice.retention.application.vue.PurgeVue;
import ca.vinaitsolution.vinafoodservice.retention.domaine.entite.Purge;
import ca.vinaitsolution.vinafoodservice.retention.domaine.port.RegistrePurgesRepository;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Registre des purges en mémoire, même contrat que l'adaptateur JPA. */
public final class RegistrePurgesMemoire implements RegistrePurgesRepository, PurgeLecture {

    private final List<Purge> purges = new ArrayList<>();

    @Override
    public void consigner(Purge purge) {
        purges.add(purge);
    }

    @Override
    public Page<PurgeVue> lister(LocataireId locataire, Pagination pagination) {
        List<PurgeVue> du = purges.stream().filter(purge -> purge.locataire().equals(locataire))
                .sorted(Comparator.comparing(Purge::executeeLe).reversed()).map(purge -> new PurgeVue(purge.id().valeur(),
                        new PurgeVue.Cible(purge.categorie().name(), purge.categorie().famille().name(), purge.origine().operation().name()),
                        purge.avant(), purge.detruites(), purge.executeeLe(), purge.origine().acteur())).toList();
        return new Page<>(du.stream().skip(pagination.decalage()).limit(pagination.taille()).toList(), pagination.page(), pagination.taille(),
                du.size());
    }
}
