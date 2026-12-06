package ca.vinaitsolution.vinafoodservice.inventaire.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.MouvementInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.PriseInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Comptage;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DemandeMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Ecriture;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Motif;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.MotifId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.MouvementId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.NatureMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.OrigineMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.PeriodiciteId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.PriseId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.TypeOrigine;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.UniteId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Valorisation;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

/** Fabrique des objets de l'inventaire pour les tests (identifiants aléatoires : les tests seuls en tirent). */
public final class InventaireFabrique {

    public static final Instant LE = Instant.parse("2026-12-01T14:00:00Z");
    public static final Acteur CHEF = new Acteur("chef-demo");

    private InventaireFabrique() {
    }

    public static LocataireId locataire() {
        return new LocataireId(UUID.randomUUID());
    }

    public static SiteId site() {
        return new SiteId(UUID.randomUUID());
    }

    public static DenreeId denree() {
        return new DenreeId(UUID.randomUUID());
    }

    public static UniteId unite() {
        return new UniteId(UUID.randomUUID());
    }

    public static BigDecimal q(String valeur) {
        return new BigDecimal(valeur);
    }

    public static DemandeMouvement entree(DenreeId denree, String quantite, String cout) {
        return new DemandeMouvement(denree, NatureMouvement.ENTREE, q(quantite), unite(), Optional.of(q(cout)),
                DemandeMouvement.Justification.parOrigine(new OrigineMouvement(
                        TypeOrigine.RECEPTION, UUID.randomUUID())));
    }

    public static DemandeMouvement ajustement(DenreeId denree, String quantite) {
        return new DemandeMouvement(denree, NatureMouvement.AJUSTEMENT, q(quantite), unite(), Optional.empty(),
                DemandeMouvement.Justification.parMotif(new Motif(new MotifId(UUID.randomUUID()), Optional.of("Bris constaté"))));
    }

    public static DemandeMouvement sortie(DenreeId denree, NatureMouvement nature, String quantite) {
        return new DemandeMouvement(denree, nature, q(quantite), unite(), Optional.empty(),
                new DemandeMouvement.Justification(Optional.empty(), Optional.empty()));
    }

    public static MouvementInventaire mouvement(LocataireId locataire, SiteId site, DemandeMouvement demande, Valorisation valorisation) {
        return mouvement(new Ecriture(locataire, site, CHEF, LE), demande, valorisation);
    }

    public static MouvementInventaire mouvement(Ecriture ecriture, DemandeMouvement demande, Valorisation valorisation) {
        return new MouvementInventaire(new MouvementId(UUID.randomUUID()), ecriture, demande, valorisation);
    }

    public static PriseInventaire prise(LocataireId locataire, SiteId site, Collection<DenreeId> aCompter) {
        return PriseInventaire.commencer(locataire, new PriseId(UUID.randomUUID()),
                new PriseInventaire.Entete(site, new PeriodiciteId(UUID.randomUUID()), CHEF, LE), aCompter);
    }

    public static Comptage comptage(String quantite, boolean estConfirme) {
        return new Comptage(q(quantite), estConfirme, CHEF, LE);
    }
}
