package ca.vinaitsolution.vinafoodservice.inventaire.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.critere.CriteresMouvements;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.DenreesInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.requete.MouvementsSiteRequete;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.ContexteInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.LecturesInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.PeriodeLecture;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.DenreeInventaireVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.MouvementLuVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.MouvementSiteVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.SiteInventaireVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.SiteInventaireIntrouvable;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.PermissionInventaire;

import java.time.ZoneId;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/** Mouvements d'un site, du plus récent au plus ancien, avec le nom de la denrée et le nom affiché de l'auteur. */
public class MouvementsSiteGestionnaire {

    private final ContexteInventaire contexte;
    private final LecturesInventaire lectures;
    private final DenreesInventaire denrees;

    public MouvementsSiteGestionnaire(ContexteInventaire contexte, LecturesInventaire lectures, DenreesInventaire denrees) {
        this.contexte = contexte;
        this.lectures = lectures;
        this.denrees = denrees;
    }

    /**
     * @throws SiteInventaireIntrouvable si le site est hors de la portée de {@code inventaire.lire}, inconnu ou d'un autre tenant
     * @throws ValidationEchouee         sur {@code du} : période inversée ou de plus de 366 jours
     */
    public Page<MouvementSiteVue> traiter(MouvementsSiteRequete requete) {
        LocataireId locataire = requete.locataire();
        SiteInventaireVue site = contexte.exigerSite(locataire, requete.site(), PermissionInventaire.LIRE);
        MouvementsSiteRequete.Filtre filtre = requete.filtre();
        CriteresMouvements criteres = PeriodeLecture.criteres(filtre.denree(), filtre.du(), filtre.au(), ZoneId.of(site.fuseau()));
        Page<MouvementLuVue> page = lectures.mouvements().mouvements(locataire, requete.site(), criteres, requete.pagination());
        Map<DenreeId, DenreeInventaireVue> connues = denrees.denrees(locataire, page.elements().stream()
                .map(mouvement -> new DenreeId(mouvement.denreeId())).collect(Collectors.toSet()));
        Map<String, Optional<String>> auteurs = new HashMap<>();
        return page.convertir(mouvement -> new MouvementSiteVue(mouvement,
                Optional.ofNullable(connues.get(new DenreeId(mouvement.denreeId()))).map(DenreeInventaireVue::nom),
                auteurs.computeIfAbsent(mouvement.auteur(), sujet -> lectures.nom(locataire, sujet))));
    }
}
