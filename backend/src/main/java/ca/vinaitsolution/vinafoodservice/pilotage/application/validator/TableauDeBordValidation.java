package ca.vinaitsolution.vinafoodservice.pilotage.application.validator;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.SitePilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.SitePilotageIntrouvable;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.PerimetreTableau;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.ProfilTableau;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Profil et site demandés d'un tableau de bord (EF-60) : un profil offert, un site lisible, aucun site pour l'organisation. */
public final class TableauDeBordValidation {

    public static final String PROFIL_INVALIDE = "pilotage.tableau.profil-invalide";
    public static final String PROFIL_NON_OFFERT = "pilotage.tableau.profil-non-offert";
    public static final String SITE_HORS_PROFIL = "pilotage.tableau.site-hors-profil";

    private TableauDeBordValidation() {
    }

    /**
     * Le profil demandé, sinon le premier offert (le plus proche du terrain).
     *
     * @throws ValidationEchouee si le profil est inconnu ou n'est pas offert à l'utilisateur
     */
    public static ProfilTableau profil(Optional<String> demande, List<ProfilTableau> offerts) {
        if (demande.isEmpty()) {
            return offerts.getFirst();
        }
        ProfilTableau profil = ProfilTableau.parNom(demande.get())
                .orElseThrow(() -> ValidationEchouee.surLeChamp("profil", PROFIL_INVALIDE));
        if (!offerts.contains(profil)) {
            throw ValidationEchouee.surLeChamp("profil", PROFIL_NON_OFFERT);
        }
        return profil;
    }

    /**
     * Le site affiché : celui demandé, ou pour le terrain le premier lisible ; aucun pour la vue consolidée de l'organisation.
     *
     * @throws ValidationEchouee        si un site est demandé pour l'organisation
     * @throws SitePilotageIntrouvable si le site demandé n'est lisible par aucun indicateur, inconnu ou d'un autre tenant
     */
    public static Optional<UUID> site(ProfilTableau profil, Optional<UUID> demande, List<SitePilotageVue> lisibles) {
        if (profil.perimetre() == PerimetreTableau.TENANT && demande.isPresent()) {
            throw ValidationEchouee.surLeChamp("siteId", SITE_HORS_PROFIL);
        }
        if (demande.isPresent() && lisibles.stream().noneMatch(site -> site.id().equals(demande.get()))) {
            throw new SitePilotageIntrouvable();
        }
        if (demande.isEmpty() && profil.perimetre() == PerimetreTableau.SITE) {
            return lisibles.stream().findFirst().map(SitePilotageVue::id);
        }
        return demande;
    }
}
