package ca.vinaitsolution.vinafoodservice.finance.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.port.TauxChangeLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.TauxChangeVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.TauxChange;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.TauxChangeRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Devise;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Doublure en mémoire du référentiel des taux de change (VF-44) : même contrat que l'adaptateur PostgreSQL. */
public final class TauxChangeMemoire implements TauxChangeRepository, TauxChangeLecture {

    private final List<TauxChange> taux = new ArrayList<>();

    @Override
    public void ajouter(TauxChange ajoute) {
        taux.add(ajoute);
    }

    @Override
    public List<TauxChange> candidats(LocataireId locataire, Devise devise, LocalDate jour) {
        List<TauxChange> anterieurs = taux.stream().filter(un -> un.locataire().equals(locataire) && un.devise().equals(devise)
                && !un.dateEffet().isAfter(jour)).toList();
        Optional<LocalDate> plusRecente = anterieurs.stream().map(TauxChange::dateEffet).max(Comparator.naturalOrder());
        return anterieurs.stream().filter(un -> plusRecente.filter(un.dateEffet()::equals).isPresent()).toList();
    }

    @Override
    public Page<TauxChangeVue> taux(LocataireId locataire, Optional<Devise> devise, Pagination pagination) {
        List<TauxChangeVue> retenus = taux.stream().filter(un -> un.locataire().equals(locataire))
                .filter(un -> devise.map(un.devise()::equals).orElse(true))
                .sorted(Comparator.comparing(TauxChange::dateEffet).thenComparing(un -> un.origine().ajout().le()).reversed())
                .map(un -> new TauxChangeVue(un.id().valeur(), un.devise().code(), un.dateEffet(), un.taux(), un.origine().source().name(),
                        un.origine().ajout().par().sujet(), un.origine().ajout().le()))
                .toList();
        return new Page<>(retenus.stream().skip(pagination.decalage()).limit(pagination.taille()).toList(), pagination.page(),
                pagination.taille(), retenus.size());
    }
}
