package ca.vinaitsolution.vinafoodservice.traiteur.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.entite.DemandeTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.ArticlePropose;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.Besoin;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.CoutEstime;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.DemandeId;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.Moment;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.NatureArticle;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.Proposition;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.TexteBorne;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.TypeTraiteurId;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Objets du module traiteur prêts à l'emploi pour les tests (données fictives). */
public final class TraiteurFabrique {

    public static final Acteur RESIDENT = new Acteur("resident-fictif");
    public static final Acteur CHEF = new Acteur("chef-fictif");
    public static final Instant MAINTENANT = Instant.parse("2027-03-01T12:00:00Z");
    public static final LocalDate JOUR = LocalDate.of(2027, 3, 10);
    public static final LocalTime MIDI = LocalTime.NOON;

    private TraiteurFabrique() {
    }

    public static Besoin besoin(TypeTraiteurId type) {
        return new Besoin(type, new Moment(JOUR, MIDI), 12, new TexteBorne("Salle commune"), Optional.empty(), Optional.empty());
    }

    public static Besoin besoin() {
        return besoin(new TypeTraiteurId(UUID.randomUUID()));
    }

    public static DemandeTraiteur.Identite identite(LocataireId locataire, SiteId site) {
        return new DemandeTraiteur.Identite(new DemandeId(UUID.randomUUID()), locataire, site, RESIDENT);
    }

    public static DemandeTraiteur demande(LocataireId locataire, SiteId site) {
        return DemandeTraiteur.deposer(identite(locataire, site), besoin(), MAINTENANT);
    }

    public static DemandeTraiteur demande() {
        return demande(new LocataireId(UUID.randomUUID()), new SiteId(UUID.randomUUID()));
    }

    public static ArticlePropose mets(UUID recette, String portions) {
        return new ArticlePropose(NatureArticle.METS, recette, "Pouding", new BigDecimal(portions), Optional.empty());
    }

    public static ArticlePropose denree(UUID denree, String quantite, UUID unite) {
        return new ArticlePropose(NatureArticle.DENREE, denree, "Lait", new BigDecimal(quantite), Optional.of(unite));
    }

    public static DemandeTraiteur.Acceptation acceptation(ArticlePropose... articles) {
        return new DemandeTraiteur.Acceptation(new Proposition(List.of(articles)), new CoutEstime(new BigDecimal("21.6"), false));
    }

    public static DemandeTraiteur.Acceptation acceptation() {
        return acceptation(mets(UUID.randomUUID(), "12"));
    }

    public static TexteBorne texte(String valeur) {
        return new TexteBorne(valeur);
    }
}
