package ca.vinaitsolution.vinafoodservice.locataire.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.ReleveLicencesLecture;
import ca.vinaitsolution.vinafoodservice.locataire.application.vue.ReleveLicencesVue;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.ReleveLicences;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.ReleveLicencesRepository;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.IntervalleReleves;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Doublure des relevés des licences : ajout seul par (tenant, jour), lecture filtrée et paginée comme l'adaptateur. */
public class RelevesLicencesMemoire implements ReleveLicencesRepository, ReleveLicencesLecture {

    private final Map<List<Object>, ReleveLicences> releves = new LinkedHashMap<>();

    @Override
    public boolean ajouter(ReleveLicences releve) {
        return releves.putIfAbsent(List.of(releve.locataire(), releve.moment().jour()), releve) == null;
    }

    @Override
    public Page<ReleveLicencesVue> releves(LocataireId locataire, IntervalleReleves intervalle, Pagination pagination) {
        List<ReleveLicencesVue> retenus = releves.values().stream().filter(releve -> releve.locataire().equals(locataire))
                .filter(releve -> dans(releve.moment().jour(), intervalle)).sorted(Comparator.comparing(
                        (ReleveLicences releve) -> releve.moment().jour()).reversed()).map(RelevesLicencesMemoire::vue).toList();
        return new Page<>(retenus.stream().skip(pagination.decalage()).limit(pagination.taille()).toList(), pagination.page(),
                pagination.taille(), retenus.size());
    }

    private static boolean dans(LocalDate jour, IntervalleReleves intervalle) {
        return intervalle.du().map(du -> !jour.isBefore(du)).orElse(true) && intervalle.au().map(au -> !jour.isAfter(au)).orElse(true);
    }

    private static ReleveLicencesVue vue(ReleveLicences releve) {
        return new ReleveLicencesVue(releve.moment().jour(), releve.utilisateursActifs().valeur(), releve.sitesActifs().valeur(),
                releve.moment().releveLe());
    }
}
