package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.MouvementsLecture;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.StocksTheoriques;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.StockTheoriqueVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** Stock théorique publié aux autres modules (VF-11, CA-13), lu du journal par le port de lecture du module. */
@Component
public class StocksTheoriquesAdaptateur implements StocksTheoriques {

    private final MouvementsLecture mouvements;

    public StocksTheoriquesAdaptateur(MouvementsLecture mouvements) {
        this.mouvements = mouvements;
    }

    @Override
    @ReferentielBorne
    public List<StockTheoriqueVue> stocks(LocataireId locataire, String siteId, Set<UUID> denrees) {
        if (denrees.size() > DENREES_MAX) {
            throw new IllegalArgumentException("au plus " + DENREES_MAX + " denrées par lecture du stock théorique");
        }
        return mouvements.positionsDesDenrees(locataire, new SiteId(UUID.fromString(siteId)),
                        denrees.stream().map(DenreeId::new).collect(Collectors.toSet())).stream()
                .map(position -> new StockTheoriqueVue(position.denreeId(), position.quantite())).toList();
    }
}
