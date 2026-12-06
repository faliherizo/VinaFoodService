package ca.vinaitsolution.vinafoodservice.approvisionnement.doublure;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.CommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ArticleId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Besoin;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Conditionnement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.LigneCommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.NumeroCommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.PeriodeBesoins;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.QuantiteCommandee;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.UniteId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Commandes d'essai : deux lignes (poulet 1 caisse de 18 kg à 89,50 $, lait 1 caisse de 16 l à 21,40 $), un site et un fournisseur
 * donnés, un numéro unique par fabrique.
 */
public final class CommandeFabrique {

    public static final Acteur CHEF = new Acteur("chef-essai");
    public static final Acteur CONSEILLER = new Acteur("conseiller-essai");
    public static final Instant PREPAREE = Instant.parse("2026-12-05T14:00:00Z");
    public static final LocalDate LUNDI = LocalDate.of(2026, 12, 7);
    public static final DenreeId POULET = new DenreeId(new UUID(0, 1));
    public static final DenreeId LAIT = new DenreeId(new UUID(0, 2));

    private final AtomicInteger rang = new AtomicInteger();

    /** Commande d'un tenant, d'un site et d'un fournisseur, préparée à l'instant donné. */
    public CommandeFournisseur commande(LocataireId locataire, SiteId site, FournisseurId fournisseur, Instant le) {
        CommandeFournisseur.Entete entete = new CommandeFournisseur.Entete(NumeroCommandeFournisseur.de(2026, rang.incrementAndGet()), site,
                fournisseur, new CommandeFournisseur.Livraison(new PeriodeBesoins(LUNDI, LUNDI.plusDays(2)), LUNDI));
        return CommandeFournisseur.preparer(new CommandeId(UUID.randomUUID()), locataire, entete, new CommandeFournisseur.Preparation(
                new Acte(CHEF, le), List.of(ligne(LAIT, "Lait 2 %", "16", "21.40"), ligne(POULET, "Poitrine de poulet", "18", "89.50"))));
    }

    public CommandeFournisseur commande(LocataireId locataire) {
        return commande(locataire, new SiteId(UUID.randomUUID()), new FournisseurId(UUID.randomUUID()), PREPAREE);
    }

    private static LigneCommandeFournisseur ligne(DenreeId denree, String nom, String facteur, String prix) {
        return new LigneCommandeFournisseur(new LigneCommandeFournisseur.Article(denree, nom, new UniteId(new UUID(1, 1)),
                new ArticleId(new UUID(2, denree.valeur().getLeastSignificantBits())),
                new Conditionnement("N-" + facteur, "Caisse de " + facteur, new BigDecimal(facteur))),
                new Besoin.Quantites(new BigDecimal("9"), BigDecimal.ONE, BigDecimal.ZERO), BigDecimal.ONE, new QuantiteCommandee(BigDecimal.ONE),
                new BigDecimal(prix));
    }
}
