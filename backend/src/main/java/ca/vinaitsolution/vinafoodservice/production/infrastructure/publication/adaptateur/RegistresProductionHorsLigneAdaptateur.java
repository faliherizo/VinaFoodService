package ca.vinaitsolution.vinafoodservice.production.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.production.application.commande.EnregistrerProductionCommande;
import ca.vinaitsolution.vinafoodservice.production.application.commande.EnregistrerSurplusCommande;
import ca.vinaitsolution.vinafoodservice.production.application.commande.gestionnaire.EnregistrerProductionGestionnaire;
import ca.vinaitsolution.vinafoodservice.production.application.commande.gestionnaire.EnregistrerSurplusGestionnaire;
import ca.vinaitsolution.vinafoodservice.production.application.port.JourneeLecture;
import ca.vinaitsolution.vinafoodservice.production.application.port.ParametresProductionLecture;
import ca.vinaitsolution.vinafoodservice.production.application.port.ReferencesProduction;
import ca.vinaitsolution.vinafoodservice.production.application.port.RegistresProductionHorsLigne;
import ca.vinaitsolution.vinafoodservice.production.application.vue.JourneeHorsLigneVue;
import ca.vinaitsolution.vinafoodservice.production.application.vue.ParametresProductionVue;
import ca.vinaitsolution.vinafoodservice.production.application.vue.ProductionVue;
import ca.vinaitsolution.vinafoodservice.production.application.vue.ReferenceProductionVue;
import ca.vinaitsolution.vinafoodservice.production.domaine.entite.ParametresProduction;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.SiteId;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Journée d'un site lue par les projections du module ; chaque saisie rejouée passe par la commande du module. Avant d'enregistrer des
 * portions, la production du mets est relue : saisie par une autre personne après la lecture de la tablette, elle est rendue en
 * conflit (ADR 0168), jamais écrasée.
 */
public class RegistresProductionHorsLigneAdaptateur implements RegistresProductionHorsLigne {

    private final Lectures lectures;
    private final Commandes commandes;

    /** Projections lues : journée, référentiels et paramètres du tenant. */
    public record Lectures(JourneeLecture journee, ReferencesProduction references, ParametresProductionLecture parametres) {

        public Lectures {
            Objects.requireNonNull(journee, "journee");
            Objects.requireNonNull(references, "references");
            Objects.requireNonNull(parametres, "parametres");
        }
    }

    /** Commandes du module auxquelles les saisies sont déléguées. */
    public record Commandes(EnregistrerProductionGestionnaire productions, EnregistrerSurplusGestionnaire surplus) {

        public Commandes {
            Objects.requireNonNull(productions, "productions");
            Objects.requireNonNull(surplus, "surplus");
        }
    }

    public RegistresProductionHorsLigneAdaptateur(Lectures lectures, Commandes commandes) {
        this.lectures = lectures;
        this.commandes = commandes;
    }

    @Override
    @Transactional(readOnly = true)
    @LectureComposeeBornee(borne = "un site, un jour : ≤ 1 000 productions ; types de repas du catalogue désigné")
    public JourneeHorsLigneVue journee(LocataireId locataire, String siteId, LocalDate jour) {
        List<JourneeHorsLigneVue.ProductionDuJour> productions = identifiant(siteId)
                .map(site -> lectures.journee().productions(locataire, new SiteId(site), jour)).orElse(List.of()).stream()
                .map(RegistresProductionHorsLigneAdaptateur::production).toList();
        List<JourneeHorsLigneVue.TypeRepas> types = lectures.references().valeurs(locataire, ReferencesProduction.ROLE_REPAS)
                .orElse(List.of()).stream().filter(ReferenceProductionVue::estEnVigueur)
                .map(type -> new JourneeHorsLigneVue.TypeRepas(type.id(), type.code(), type.libelles())).toList();
        int seuil = lectures.parametres().parametres(locataire).map(ParametresProductionVue::seuilEcartPourcentage)
                .orElseGet(() -> ParametresProduction.parDefaut(locataire).reglage().seuil().pourcentage());
        return new JourneeHorsLigneVue(jour, types, productions, seuil);
    }

    @Override
    @Transactional
    public void enregistrerProduction(LocataireId locataire, Production production, Acteur auteur) {
        Repas repas = production.repas();
        lectures.journee().productions(locataire, new SiteId(repas.siteId()), repas.jour()).stream()
                .filter(lue -> lue.typeRepasId().equals(repas.typeRepasId()) && lue.recetteId().equals(production.recetteId()))
                .filter(lue -> !auteur.sujet().equals(lue.saisiePar()))
                .filter(lue -> production.luLe().map(lue.saisieLe()::isAfter).orElse(true))
                .findFirst().ifPresent(lue -> {
                    throw new ModificationConcurrente(Optional.of(lue.saisiePar()), lue.saisieLe());
                });
        Portions portions = production.portions();
        commandes.productions().traiter(new EnregistrerProductionCommande(locataire, repasSaisi(repas), List.of(
                new EnregistrerProductionCommande.Ligne(Optional.of(production.recetteId()), portions.planifiee(),
                        portions.produite().orElse(null), portions.servie().orElse(null), portions.motifEcart().orElse(null))), auteur));
    }

    @Override
    @Transactional
    public void enregistrerSurplus(LocataireId locataire, Surplus surplus, Acteur auteur) {
        Repas repas = surplus.repas();
        commandes.surplus().traiter(new EnregistrerSurplusCommande(locataire, new EnregistrerSurplusCommande.Mets(Optional.of(repas.siteId()),
                Optional.of(repas.jour()), Optional.of(repas.typeRepasId()), Optional.of(surplus.recetteId()), surplus.portions()),
                new EnregistrerSurplusCommande.Conservation(surplus.conservation().lieuId(), surplus.conservation().utiliserAuPlusTard()),
                auteur));
    }

    private static EnregistrerProductionCommande.Repas repasSaisi(Repas repas) {
        return new EnregistrerProductionCommande.Repas(Optional.of(repas.siteId()), Optional.of(repas.jour()),
                Optional.of(repas.typeRepasId()));
    }

    private static JourneeHorsLigneVue.ProductionDuJour production(ProductionVue vue) {
        return new JourneeHorsLigneVue.ProductionDuJour(vue.typeRepasId(), vue.recetteId(), vue.nomMets(),
                new JourneeHorsLigneVue.Portions(vue.quantites().planifiee(), vue.quantites().produite(), vue.quantites().servie()),
                vue.saisieLe());
    }

    private static Optional<UUID> identifiant(String texte) {
        try {
            return Optional.of(UUID.fromString(texte));
        } catch (IllegalArgumentException mauvais) {
            return Optional.empty();
        }
    }
}
