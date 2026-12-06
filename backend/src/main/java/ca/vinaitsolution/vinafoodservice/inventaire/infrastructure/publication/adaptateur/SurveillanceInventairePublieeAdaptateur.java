package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.critere.CriteresLots;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.DenreesInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.SurveillanceInventairePubliee;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.AnalysePositions;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.LecturesInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.LecturesLots;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.CongelationEcheancePublieVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.DenreeInventaireVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.LotEcheancePublieVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.LotLuVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.PositionDenreeVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.PositionSurveilleeVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.PositionVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SeuilEcart;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Ce que l'inventaire d'un site donne à surveiller (VF-14), lu par les ports de lecture du module : lots à échéance et registre de
 * congélation (une page, les premiers à échéance), positions rapprochées du dernier compte par la même analyse que la synthèse.
 */
@Component
public class SurveillanceInventairePublieeAdaptateur implements SurveillanceInventairePubliee {

    private static final Pagination PREMIERS = new Pagination(1, ECHEANCES_MAX);

    private final LecturesLots lots;
    private final LecturesInventaire lectures;
    private final DenreesInventaire denrees;

    public SurveillanceInventairePublieeAdaptateur(LecturesLots lots, LecturesInventaire lectures, DenreesInventaire denrees) {
        this.lots = lots;
        this.lectures = lectures;
        this.denrees = denrees;
    }

    @Override
    @LectureComposeeBornee(borne = "≤ 100 lots d'un site, les premiers périmés")
    public List<LotEcheancePublieVue> lotsAEcheance(LocataireId locataire, String siteId, LocalDate auPlusTard) {
        List<LotLuVue> aEcheance = lots.lots().lots(locataire, site(siteId), new CriteresLots(Optional.empty(), Optional.of(auPlusTard)),
                PREMIERS).elements().stream().filter(lot -> lot.peremption().isPresent()).toList();
        Map<DenreeId, DenreeInventaireVue> connues = noms(locataire, aEcheance.stream().map(LotLuVue::denreeId).toList());
        return aEcheance.stream().map(lot -> new LotEcheancePublieVue(lot.id(), lot.denreeId(), nom(connues, lot.denreeId()),
                lot.numero(), lot.peremption().orElseThrow(), new LotEcheancePublieVue.Quantite(lot.restant(), lot.uniteId()))).toList();
    }

    @Override
    @LectureComposeeBornee(borne = "≤ 100 inscriptions du registre d'un site, les premières à échéance")
    public List<CongelationEcheancePublieVue> congelationsAEcheance(LocataireId locataire, String siteId, LocalDate auPlusTard) {
        return lots.congelations().congelations(locataire, site(siteId), true, PREMIERS).elements().stream()
                .filter(inscription -> !inscription.conservation().utiliserAuPlusTard().isAfter(auPlusTard))
                .map(inscription -> new CongelationEcheancePublieVue(inscription.id(), inscription.produit().nom(),
                        inscription.conservation().utiliserAuPlusTard(), inscription.quantites().restante(),
                        inscription.quantites().uniteId())).toList();
    }

    @Override
    @LectureComposeeBornee(borne = "≤ 6 000 positions et derniers comptes d'un site")
    public List<PositionSurveilleeVue> positions(LocataireId locataire, String siteId, Selection selection) {
        SiteId site = site(siteId);
        AnalysePositions analyse = AnalysePositions.de(lectures.mouvements().positionsDuSite(locataire, site),
                lectures.prises().derniersComptages(locataire, site), SeuilEcart.PAR_DEFAUT);
        List<PositionVue> retenues = analyse.positions().stream().filter(position -> selection.denrees().contains(position.denreeId())
                || ecartAtteint(analyse.constate(position.denreeId()), selection)).toList();
        Map<DenreeId, DenreeInventaireVue> connues = noms(locataire, retenues.stream().map(PositionVue::denreeId).toList());
        return retenues.stream().filter(position -> connues.containsKey(new DenreeId(position.denreeId())))
                .map(position -> vue(position, connues.get(new DenreeId(position.denreeId())), analyse)).toList();
    }

    private static boolean ecartAtteint(Optional<PositionDenreeVue.ComptageConstate> constate, Selection selection) {
        return selection.ecartMinimumPourcentage().flatMap(minimum -> constate.flatMap(PositionDenreeVue.ComptageConstate::ecartPourcentage)
                .filter(pourcentage -> pourcentage.abs().compareTo(minimum) >= 0)).isPresent();
    }

    private static PositionSurveilleeVue vue(PositionVue position, DenreeInventaireVue denree, AnalysePositions analyse) {
        return new PositionSurveilleeVue(position.denreeId(), denree.nom(), denree.conversions().unitePrincipale().valeur(),
                position.quantite(), analyse.constate(position.denreeId()).map(constate -> new PositionSurveilleeVue.Compte(
                        constate.quantite(), constate.le(), constate.ecart(), constate.ecartPourcentage())));
    }

    private Map<DenreeId, DenreeInventaireVue> noms(LocataireId locataire, List<UUID> identifiants) {
        return denrees.denrees(locataire, identifiants.stream().map(DenreeId::new).collect(Collectors.toSet()));
    }

    private static String nom(Map<DenreeId, DenreeInventaireVue> connues, UUID denree) {
        return Optional.ofNullable(connues.get(new DenreeId(denree))).map(DenreeInventaireVue::nom).orElse("");
    }

    private static SiteId site(String siteId) {
        return new SiteId(UUID.fromString(siteId));
    }
}
