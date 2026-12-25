package ca.vinaitsolution.vinafoodservice.approvisionnement.doublure;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.CommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.Reception;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.BonLivraison;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ConstatArticle;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.MotifRetourId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.NumeroLotFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.QuantiteRecue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ReceptionId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Retour;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Substitution;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

/**
 * Réceptions d'essai : la commande de {@link CommandeFabrique} (lait 1 caisse de 16 l à 21,40 $, poulet 1 caisse de 18 kg à 89,50 $)
 * soumise par le chef et envoyée par le conseiller, puis réceptionnée par le chef avec le bon « BL-1 ».
 */
public final class ReceptionFabrique {

    public static final Instant ENVOYEE = Instant.parse("2026-12-05T16:00:00Z");
    public static final Instant RECUE = Instant.parse("2026-12-07T09:00:00Z");
    public static final LocalDate LIVRAISON = LocalDate.of(2026, 12, 7);
    public static final MotifRetourId QUALITE = new MotifRetourId(new UUID(7, 1));
    public static final NumeroLotFournisseur LOT = new NumeroLotFournisseur("LOT-2611");

    private final CommandeFabrique commandes = new CommandeFabrique();

    /** Commande envoyée d'un tenant (deux lignes commandées). */
    public CommandeFournisseur envoyee(LocataireId locataire) {
        return envoyer(commandes.commande(locataire));
    }

    /** Envoie une commande en brouillon (version 0) : version 2. */
    public static CommandeFournisseur envoyer(CommandeFournisseur brouillon) {
        brouillon.soumettre(new Modification(VersionAgregat.INITIALE, CommandeFabrique.CHEF, ENVOYEE));
        brouillon.valider(new Modification(new VersionAgregat(1), CommandeFabrique.CONSEILLER, ENVOYEE));
        return brouillon;
    }

    public Reception commencer(CommandeFournisseur envoyee) {
        return Reception.commencer(new ReceptionId(UUID.randomUUID()), envoyee, new Reception.Bon(new BonLivraison("BL-1"), LIVRAISON),
                new Acte(CommandeFabrique.CHEF, RECUE));
    }

    public static Modification par(long versionLue) {
        return new Modification(new VersionAgregat(versionLue), CommandeFabrique.CHEF, RECUE);
    }

    public static ConstatArticle conforme(String livree) {
        return new ConstatArticle(new QuantiteRecue(new BigDecimal(livree)), Optional.empty(), Optional.empty(),
                Optional.of(LIVRAISON.plusDays(5)), Optional.of(LOT), Optional.empty());
    }

    public static ConstatArticle nonConforme(String livree, String retournee) {
        return new ConstatArticle(new QuantiteRecue(new BigDecimal(livree)), Optional.of(new Retour(QUALITE,
                new QuantiteRecue(new BigDecimal(retournee)))), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty());
    }

    public static ConstatArticle substitue(String livree, String prix) {
        return new ConstatArticle(new QuantiteRecue(new BigDecimal(livree)), Optional.empty(),
                Optional.of(new Substitution("Lait 1 %", Optional.of(new BigDecimal(prix)), true)), Optional.empty(), Optional.empty(),
                Optional.empty());
    }
}
