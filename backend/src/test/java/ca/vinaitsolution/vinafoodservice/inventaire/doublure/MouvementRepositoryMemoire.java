package ca.vinaitsolution.vinafoodservice.inventaire.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.MouvementInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.port.MouvementRepository;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Ecriture;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.OrigineMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Position;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.TypeOrigine;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Journal en mémoire, en ajout seul comme la table : aucune méthode ne modifie ni ne retire un mouvement. */
public class MouvementRepositoryMemoire implements MouvementRepository {

    private final List<MouvementInventaire> journal = new ArrayList<>();

    @Override
    public synchronized void ajouter(MouvementInventaire mouvement) {
        journal.add(mouvement);
    }

    @Override
    public synchronized boolean existe(LocataireId locataire, SiteId site, OrigineMouvement origine, DenreeId denree) {
        return journal.stream().anyMatch(mouvement -> mouvement.ecriture().locataire().equals(locataire)
                && mouvement.ecriture().site().equals(site)
                && mouvement.demande().denree().equals(denree) && mouvement.demande().justification().origine().equals(Optional.of(origine)));
    }

    @Override
    public synchronized Optional<Instant> premierMouvement(LocataireId locataire, SiteId site) {
        return journal.stream().map(MouvementInventaire::ecriture).filter(ecriture -> ecriture.locataire().equals(locataire)
                && ecriture.site().equals(site)).map(Ecriture::le).min(Comparator.naturalOrder());
    }

    @Override
    public synchronized boolean aUnMouvementHors(LocataireId locataire, SiteId site, TypeOrigine origine) {
        return journal.stream().anyMatch(mouvement -> mouvement.ecriture().locataire().equals(locataire)
                && mouvement.ecriture().site().equals(site)
                && mouvement.demande().justification().origine().map(OrigineMouvement::type).filter(origine::equals).isEmpty());
    }

    @Override
    public synchronized Position position(LocataireId locataire, SiteId site, DenreeId denree) {
        return positions(locataire, site).getOrDefault(denree, Position.VIDE);
    }

    @Override
    public synchronized Map<DenreeId, Position> positions(LocataireId locataire, SiteId site) {
        Map<DenreeId, Position> positions = new LinkedHashMap<>();
        journal.stream().filter(mouvement -> mouvement.ecriture().locataire().equals(locataire) && mouvement.ecriture().site().equals(site))
                .sorted(Comparator.comparing(mouvement -> mouvement.ecriture().le()))
                .forEach(mouvement -> positions.merge(mouvement.demande().denree(), position(mouvement), MouvementRepositoryMemoire::cumuler));
        return positions;
    }

    public synchronized List<MouvementInventaire> journal() {
        return List.copyOf(journal);
    }

    private static Position position(MouvementInventaire mouvement) {
        BigDecimal quantite = mouvement.demande().quantite();
        Optional<BigDecimal> cout = Optional.of(mouvement.valorisation().coutUnitaire())
                .filter(ignore -> mouvement.demande().nature().porteUnCoutEntrant(quantite));
        return new Position(quantite, mouvement.valorisation().valeur(), cout);
    }

    private static Position cumuler(Position avant, Position mouvement) {
        return new Position(avant.quantite().add(mouvement.quantite()), avant.valeur().add(mouvement.valeur()),
                mouvement.dernierCoutEntrant().or(avant::dernierCoutEntrant));
    }
}
