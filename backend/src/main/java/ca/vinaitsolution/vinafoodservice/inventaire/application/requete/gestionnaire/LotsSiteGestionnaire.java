package ca.vinaitsolution.vinafoodservice.inventaire.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.critere.CriteresLots;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.DenreesInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.requete.LotsSiteRequete;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.ContexteInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.LecturesInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.LecturesLots;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.DenreeInventaireVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.LotLuVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.LotVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.SiteInventaireIntrouvable;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.CaracteristiquesLot;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DelaiEcheance;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.PermissionInventaire;

import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Lots d'un site (VF-12, EF-34) par péremption croissante, nommés, avec leur échéance vue d'aujourd'hui selon le délai du tenant ;
 * {@code aEcheance} restreint aux lots dont la péremption tombe au plus tard aujourd'hui plus ce délai (lecture offerte aux alertes,
 * VF-14).
 */
public class LotsSiteGestionnaire {

    private final ContexteInventaire contexte;
    private final LecturesLots lots;
    private final LecturesInventaire lectures;
    private final DenreesInventaire denrees;

    public LotsSiteGestionnaire(ContexteInventaire contexte, LecturesLots lots, LecturesInventaire lectures, DenreesInventaire denrees) {
        this.contexte = contexte;
        this.lots = lots;
        this.lectures = lectures;
        this.denrees = denrees;
    }

    /**
     * Numéro cherché, espaces de bord retirés ; vide s'il est blanc.
     *
     * @throws ValidationEchouee sur {@code numero} au-delà de 40 caractères (la longueur d'un numéro de lot)
     */
    private static Optional<String> numeroCherche(LotsSiteRequete.Filtre filtre) {
        Optional<String> numero = filtre.numero().map(String::strip).filter(texte -> !texte.isEmpty());
        if (numero.map(String::length).orElse(0) > CaracteristiquesLot.NUMERO_MAX) {
            throw ValidationEchouee.surLeChamp("numero", CaracteristiquesLot.NUMERO_TROP_LONG);
        }
        return numero;
    }

    /** @throws SiteInventaireIntrouvable si le site est hors de la portée de {@code inventaire.lire}, inconnu ou d'un autre tenant */
    public Page<LotVue> traiter(LotsSiteRequete requete) {
        LocataireId locataire = requete.locataire();
        contexte.exigerSite(locataire, requete.site(), PermissionInventaire.LIRE);
        LocalDate aujourdhui = lots.horloge().aujourdhui();
        DelaiEcheance delai = new DelaiEcheance(lectures.parametresCourants(locataire).delaiEcheanceJours());
        CriteresLots criteres = new CriteresLots(requete.filtre().denree(),
                Optional.of(delai.horizon(aujourdhui)).filter(horizon -> requete.filtre().aEcheance()), numeroCherche(requete.filtre()));
        Page<LotLuVue> page = lots.lots().lots(locataire, requete.site(), criteres, requete.pagination());
        Map<DenreeId, DenreeInventaireVue> connues = denrees.denrees(locataire, page.elements().stream()
                .map(lot -> new DenreeId(lot.denreeId())).collect(Collectors.toSet()));
        Map<UUID, String> lieux = lots.nomsDesLieux(locataire, requete.site());
        return page.convertir(lot -> {
            Optional<DenreeInventaireVue> denree = Optional.ofNullable(connues.get(new DenreeId(lot.denreeId())));
            return new LotVue(lot, denree.map(DenreeInventaireVue::code).orElse(""), denree.map(DenreeInventaireVue::nom).orElse(""),
                    lot.lieuId().map(lieux::get), delai.echeance(lot.peremption(), aujourdhui));
        });
    }
}
