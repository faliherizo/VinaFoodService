package ca.vinaitsolution.vinafoodservice.inventaire.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.Congelation;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.Lot;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.CaracteristiquesLot;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.CongelationId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DureeConservation;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DureeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Ecriture;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Emplacement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.LieuId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.LotId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.ProduitCongele;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SurplusId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.UniteId;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Period;
import java.util.Optional;
import java.util.UUID;

/** Fabrique des lots et des congélations pour les tests (VF-12 ; identifiants aléatoires : les tests seuls en tirent). */
public final class LotsFabrique {

    public static final LocalDate JOUR = LocalDate.of(2026, 12, 1);

    private LotsFabrique() {
    }

    public static LotId lotId() {
        return new LotId(UUID.randomUUID());
    }

    public static LieuId lieu() {
        return new LieuId(UUID.randomUUID());
    }

    public static Ecriture ecriture(LocataireId locataire, SiteId site) {
        return new Ecriture(locataire, site, InventaireFabrique.CHEF, InventaireFabrique.LE);
    }

    public static CaracteristiquesLot perimeLe(LocalDate peremption) {
        return new CaracteristiquesLot(Optional.of(peremption), Optional.of("L-2026-12"), Optional.empty());
    }

    public static Lot lot(Ecriture ecriture, DenreeId denree, UniteId unite, LocalDate peremption) {
        return new Lot(lotId(), ecriture, denree, unite, perimeLe(peremption), Optional.empty(), Optional.empty());
    }

    public static Congelation.Conservation troisMois(LocalDate congeleLe) {
        return new Congelation.Conservation(congeleLe, new DureeId(UUID.randomUUID()), new DureeConservation(Period.ofMonths(3)));
    }

    public static Congelation surplus(Ecriture ecriture, SurplusId surplus, String portions) {
        return new Congelation(new CongelationId(UUID.randomUUID()), ecriture, ProduitCongele.surplus(surplus, "Pâté chinois"),
                new Congelation.Quantite(new BigDecimal(portions), Optional.empty()), troisMois(JOUR),
                new Emplacement(lieu(), "Congélateur 1", Optional.of("Tablette 3")));
    }

    public static Congelation denree(Ecriture ecriture, Lot lot, String quantite) {
        return new Congelation(new CongelationId(UUID.randomUUID()), ecriture, ProduitCongele.denree(lot.denree(), lot.id(), "Bœuf haché"),
                new Congelation.Quantite(new BigDecimal(quantite), Optional.of(lot.unite())), troisMois(JOUR),
                new Emplacement(lieu(), "Congélateur 1", Optional.empty()));
    }
}
