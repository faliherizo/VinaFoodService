package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.StocksDisponibles;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.doublure.StocksDisponiblesContrat;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.doublure.CoutJeuEssai;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.EnregistrerMouvementCommande;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.gestionnaire.EnregistrerMouvementGestionnaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.NatureMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.OrigineMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.QuantiteSaisie;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.TypeOrigine;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.UniteId;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/** Contrat du stock disponible contre l'inventaire théorique réel, alimenté par le point d'entrée des mouvements (VF-10, ADR 0130). */
class StocksDisponiblesAdaptateurTest extends IntegrationPostgres implements StocksDisponiblesContrat {

    @Autowired
    private StocksDisponibles stocks;

    @Autowired
    private EnregistrerMouvementGestionnaire mouvements;

    private CoutJeuEssai jeu;

    @BeforeEach
    void preparerLeTenant() {
        jeu = new CoutJeuEssai(proprietaire()).preparer();
    }

    @Override
    public StocksDisponibles stocks() {
        return stocks;
    }

    @Override
    public LocataireId locataire() {
        return new LocataireId(jeu.locataire);
    }

    @Override
    public SiteId site() {
        return new SiteId(jeu.site);
    }

    @Override
    public DenreeId poulet() {
        return new DenreeId(jeu.poulet);
    }

    @Override
    public DenreeId lait() {
        return new DenreeId(jeu.lait);
    }

    @Override
    public void mouvoir(SiteId site, DenreeId denree, String quantite) {
        UUID unite = denree.valeur().equals(jeu.poulet) ? jeu.kg : jeu.litre;
        BigDecimal valeur = new BigDecimal(quantite);
        mouvements.traiter(new EnregistrerMouvementCommande(locataire(), new ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId(
                site.valeur()), new EnregistrerMouvementCommande.Mouvement(new ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId(
                denree.valeur()), valeur.signum() > 0 ? NatureMouvement.ENTREE : NatureMouvement.SORTIE_PRODUCTION, new QuantiteSaisie(
                Optional.of(valeur), Optional.of(new UniteId(unite))), Optional.of(BigDecimal.ONE)),
                new EnregistrerMouvementCommande.Provenance(new OrigineMouvement(TypeOrigine.PRODUCTION, UUID.randomUUID()),
                        new Acteur("essai"), Instant.parse("2026-12-07T09:00:00Z"))));
    }
}
