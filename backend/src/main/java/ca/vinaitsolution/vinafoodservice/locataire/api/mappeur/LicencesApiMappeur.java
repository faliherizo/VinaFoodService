package ca.vinaitsolution.vinafoodservice.locataire.api.mappeur;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.api.dto.ReleveLicencesReponse;
import ca.vinaitsolution.vinafoodservice.locataire.api.dto.RelevesLicencesDemande;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.ListerRelevesLicencesRequete;
import ca.vinaitsolution.vinafoodservice.locataire.application.vue.ReleveLicencesVue;

import java.util.Objects;
import java.util.Optional;

/** Demande et réponses de l'historique des licences (ENF-16). */
public final class LicencesApiMappeur {

    private LicencesApiMappeur() {
    }

    public static ListerRelevesLicencesRequete requete(LocataireId locataire, RelevesLicencesDemande demande) {
        return new ListerRelevesLicencesRequete(locataire, Optional.ofNullable(demande.du()), Optional.ofNullable(demande.au()),
                new Pagination(Objects.requireNonNullElse(demande.page(), 1),
                        Objects.requireNonNullElse(demande.taille(), Pagination.TAILLE_PAR_DEFAUT)));
    }

    public static PageReponse<ReleveLicencesReponse> page(Page<ReleveLicencesVue> page) {
        return new PageReponse<>(page.elements().stream().map(LicencesApiMappeur::releve).toList(), page.page(), page.taille(),
                page.total(), page.totalPages());
    }

    private static ReleveLicencesReponse releve(ReleveLicencesVue vue) {
        return new ReleveLicencesReponse(vue.jour(), vue.utilisateursActifs(), vue.sitesActifs(), vue.releveLe());
    }
}
