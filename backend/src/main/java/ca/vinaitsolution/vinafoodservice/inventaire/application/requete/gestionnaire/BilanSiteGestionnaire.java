package ca.vinaitsolution.vinafoodservice.inventaire.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.DenreesInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.MouvementsLecture;
import ca.vinaitsolution.vinafoodservice.inventaire.application.requete.BilanSiteRequete;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.ContexteInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.PaginationMemoire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.PeriodeLecture;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.BilanDenreeVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.BilanLuVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.DenreeInventaireVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.SiteInventaireVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.SiteInventaireIntrouvable;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.FamilleMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.PermissionInventaire;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Bilan d'un site sur une période (EF-35) : par denrée, les quantités entrées, utilisées et corrigées, appariées avec leur valeur.
 * Par défaut, les 30 jours qui finissent aujourd'hui au fuseau du site.
 */
public class BilanSiteGestionnaire {

    static final int JOURS_PAR_DEFAUT = 30;

    private final ContexteInventaire contexte;
    private final MouvementsLecture mouvements;
    private final DenreesInventaire denrees;
    private final Horloge horloge;

    public BilanSiteGestionnaire(ContexteInventaire contexte, MouvementsLecture mouvements, DenreesInventaire denrees, Horloge horloge) {
        this.contexte = contexte;
        this.mouvements = mouvements;
        this.denrees = denrees;
        this.horloge = horloge;
    }

    /**
     * @throws SiteInventaireIntrouvable si le site est hors de la portée de {@code inventaire.lire}, inconnu ou d'un autre tenant
     * @throws ValidationEchouee         sur {@code du} : période inversée ou de plus de 366 jours
     */
    public Page<BilanDenreeVue> traiter(BilanSiteRequete requete) {
        LocataireId locataire = requete.locataire();
        SiteInventaireVue site = contexte.exigerSite(locataire, requete.site(), PermissionInventaire.LIRE);
        ZoneId fuseau = ZoneId.of(site.fuseau());
        LocalDate au = requete.au().orElseGet(() -> horloge.maintenant().atZone(fuseau).toLocalDate());
        LocalDate du = requete.du().orElse(au.minusDays(JOURS_PAR_DEFAUT - 1L));
        Map<UUID, Map<FamilleMouvement, BilanDenreeVue.Totaux>> totaux = new LinkedHashMap<>();
        mouvements.bilan(locataire, requete.site(), PeriodeLecture.criteres(Optional.empty(), Optional.of(du), Optional.of(au), fuseau))
                .forEach(ligne -> cumuler(totaux, ligne));
        Map<DenreeId, DenreeInventaireVue> connues = denrees.denrees(locataire, totaux.keySet().stream().map(DenreeId::new)
                .collect(java.util.stream.Collectors.toSet()));
        List<BilanDenreeVue> vues = totaux.entrySet().stream().filter(entree -> connues.containsKey(new DenreeId(entree.getKey())))
                .map(entree -> vue(connues.get(new DenreeId(entree.getKey())), entree.getValue()))
                .sorted(Comparator.comparing(BilanDenreeVue::nom).thenComparing(BilanDenreeVue::code)).toList();
        return PaginationMemoire.page(vues, requete.pagination());
    }

    private static void cumuler(Map<UUID, Map<FamilleMouvement, BilanDenreeVue.Totaux>> totaux, BilanLuVue ligne) {
        FamilleMouvement famille = ligne.nature().famille(BigDecimal.valueOf(ligne.signe()));
        totaux.computeIfAbsent(ligne.denreeId(), denree -> new EnumMap<>(FamilleMouvement.class))
                .merge(famille, new BilanDenreeVue.Totaux(ligne.quantite(), ligne.valeur()),
                        (avant, ajout) -> avant.plus(ajout.quantite(), ajout.valeur()));
    }

    private static BilanDenreeVue vue(DenreeInventaireVue denree, Map<FamilleMouvement, BilanDenreeVue.Totaux> totaux) {
        return new BilanDenreeVue(denree.id(), denree.code(), denree.nom(), denree.conversions().unitePrincipale().valeur(),
                totaux.getOrDefault(FamilleMouvement.ENTREE, BilanDenreeVue.Totaux.NULS),
                totaux.getOrDefault(FamilleMouvement.UTILISATION, BilanDenreeVue.Totaux.NULS),
                totaux.getOrDefault(FamilleMouvement.CORRECTION, BilanDenreeVue.Totaux.NULS));
    }
}
