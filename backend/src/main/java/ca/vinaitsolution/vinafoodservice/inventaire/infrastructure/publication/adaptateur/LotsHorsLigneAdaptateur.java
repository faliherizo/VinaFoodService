package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.InscrireLotCommande;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.gestionnaire.InscrireLotGestionnaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.DenreesInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.LotsHorsLigne;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.MouvementsLecture;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.DenreeInventaireVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.DenreeLotHorsLigneVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.LieuId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.QuantiteSaisie;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.UniteId;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** Denrées en stock d'un site lues par les projections du module ; l'inscription rejouée passe par la commande du module. */
@Component
public class LotsHorsLigneAdaptateur implements LotsHorsLigne {

    /** Au plus {@value} denrées téléchargées : la tablette en cuisine n'en présente pas davantage dans une liste. */
    static final int DENREES_MAX = 500;

    private final MouvementsLecture mouvements;
    private final DenreesInventaire denrees;
    private final InscrireLotGestionnaire lots;

    public LotsHorsLigneAdaptateur(MouvementsLecture mouvements, DenreesInventaire denrees, InscrireLotGestionnaire lots) {
        this.mouvements = mouvements;
        this.denrees = denrees;
        this.lots = lots;
    }

    @Override
    @Transactional(readOnly = true)
    @ReferentielBorne
    public List<DenreeLotHorsLigneVue> denrees(LocataireId locataire, String siteId) {
        Set<DenreeId> enStock = mouvements.positionsDuSite(locataire, new SiteId(UUID.fromString(siteId))).stream()
                .filter(position -> position.quantite().compareTo(BigDecimal.ZERO) > 0)
                .map(position -> new DenreeId(position.denreeId())).collect(Collectors.toSet());
        return denrees.denrees(locataire, enStock).values().stream().filter(DenreeInventaireVue::estActive)
                .map(denree -> new DenreeLotHorsLigneVue(denree.id(), denree.nom(), denree.conversions().unitePrincipale().valeur()))
                .sorted(Comparator.comparing(DenreeLotHorsLigneVue::nom)).limit(DENREES_MAX).toList();
    }

    @Override
    @Transactional
    public void inscrire(LocataireId locataire, Lot lot, Acteur auteur) {
        Caracteristiques caracteristiques = lot.caracteristiques();
        lots.traiter(new InscrireLotCommande(locataire, new SiteId(lot.siteId()), new InscrireLotCommande.Saisie(
                Optional.of(new DenreeId(lot.denreeId())), new QuantiteSaisie(lot.quantite().valeur(),
                lot.quantite().uniteId().map(UniteId::new)), caracteristiques.peremption(), caracteristiques.numero(),
                caracteristiques.lieuId().map(LieuId::new)), auteur));
    }
}
