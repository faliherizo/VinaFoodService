package ca.vinaitsolution.vinafoodservice.finance.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.port.ImputationsEnEchecLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ImputationEnEchecVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.ImputationEnEchec;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.ImputationsEnEchecRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.EtatReprise;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FaitBudgetaire;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.ImputationEnEchecId;

import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** File de reprise des imputations en mémoire, aux mêmes règles que l'adaptateur SQL (contrat {@link ImputationsEnEchecContrat}). */
public final class ImputationsEnEchecMemoire implements ImputationsEnEchecRepository, ImputationsEnEchecLecture {

    private final Map<ImputationEnEchecId, ImputationEnEchec> imputations = new LinkedHashMap<>();

    @Override
    public void consigner(ImputationEnEchec imputation) {
        Optional<ImputationEnEchec> existante = imputations.values().stream().filter(deja -> deja.locataire().equals(imputation.locataire())
                && deja.fait().source() == imputation.fait().source() && deja.fait().fait().equals(imputation.fait().fait())).findFirst();
        if (existante.isEmpty()) {
            imputations.put(imputation.id(), copie(imputation, imputation.id()));
            return;
        }
        if (existante.get().suivi().etat() != EtatReprise.EN_ATTENTE) {
            imputations.put(existante.get().id(), ImputationEnEchec.reconstituer(existante.get().id(), existante.get().locataire(),
                    new ImputationEnEchec.Consignation(existante.get().fait(), existante.get().consigneeLe()), imputation.suivi()));
        }
    }

    @Override
    public Optional<ImputationEnEchec> charger(LocataireId locataire, ImputationEnEchecId id) {
        return Optional.ofNullable(imputations.get(id)).filter(imputation -> imputation.locataire().equals(locataire))
                .map(imputation -> copie(imputation, id));
    }

    @Override
    public void enregistrer(ImputationEnEchec imputation) {
        if (charger(imputation.locataire(), imputation.id()).isPresent()) {
            imputations.put(imputation.id(), copie(imputation, imputation.id()));
        }
    }

    @Override
    public List<ImputationEnEchec> reserverDues(LocataireId locataire, Instant maintenant, Duration bail, int limite) {
        List<ImputationEnEchec> dues = imputations.values().stream().filter(imputation -> imputation.locataire().equals(locataire)
                        && imputation.suivi().prochainEssai().filter(prochain -> !prochain.isAfter(maintenant)).isPresent())
                .sorted(Comparator.comparing((ImputationEnEchec imputation) -> imputation.suivi().prochainEssai().orElseThrow())
                        .thenComparing(imputation -> imputation.id().valeur())).limit(limite).toList();
        dues.forEach(due -> imputations.put(due.id(), ImputationEnEchec.reconstituer(due.id(), due.locataire(),
                new ImputationEnEchec.Consignation(due.fait(), due.consigneeLe()), new ImputationEnEchec.Suivi(EtatReprise.EN_ATTENTE, due.suivi().essais(),
                        Optional.of(maintenant.plus(bail)), due.suivi().dernierCode(), Optional.empty()))));
        return dues.stream().map(due -> copie(imputations.get(due.id()), due.id()))
                .sorted(Comparator.comparing(ImputationEnEchec::consigneeLe)).toList();
    }

    @Override
    public Page<ImputationEnEchecVue> imputations(LocataireId locataire, Optional<EtatReprise> etat, Pagination pagination) {
        List<ImputationEnEchecVue> retenues = imputations.values().stream().filter(imputation -> imputation.locataire().equals(locataire)
                        && etat.map(imputation.suivi().etat()::equals).orElse(true))
                .sorted(Comparator.comparing(ImputationEnEchec::consigneeLe).reversed()
                        .thenComparing(imputation -> imputation.id().valeur()))
                .map(ImputationsEnEchecMemoire::vue).toList();
        return new Page<>(retenues.stream().skip(pagination.decalage()).limit(pagination.taille()).toList(), pagination.page(),
                pagination.taille(), retenues.size());
    }

    private static ImputationEnEchec copie(ImputationEnEchec imputation, ImputationEnEchecId id) {
        return ImputationEnEchec.reconstituer(id, imputation.locataire(),
                new ImputationEnEchec.Consignation(imputation.fait(), imputation.consigneeLe()), imputation.suivi());
    }

    private static ImputationEnEchecVue vue(ImputationEnEchec imputation) {
        Optional<String> reference = switch (imputation.fait()) {
            case FaitBudgetaire.Achat achat -> achat.piece().map(FaitBudgetaire.Piece::numero);
            case FaitBudgetaire.Ecritures ecritures -> Optional.of(ecritures.reference().libelle());
        };
        ImputationEnEchec.Suivi suivi = imputation.suivi();
        return new ImputationEnEchecVue(imputation.id().valeur(), new ImputationEnEchecVue.Fait(
                imputation.fait() instanceof FaitBudgetaire.Achat ? "ACHAT" : "ECRITURES", imputation.fait().source().name(),
                imputation.fait().fait(), reference), new ImputationEnEchecVue.Suivi(suivi.etat().name(), suivi.essais(),
                suivi.prochainEssai(), suivi.dernierCode(), imputation.consigneeLe(), suivi.repriseLe()));
    }
}
