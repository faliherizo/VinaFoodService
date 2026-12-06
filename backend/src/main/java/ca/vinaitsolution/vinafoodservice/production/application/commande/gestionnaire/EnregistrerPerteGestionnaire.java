package ca.vinaitsolution.vinafoodservice.production.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.production.application.commande.EnregistrerPerteCommande;
import ca.vinaitsolution.vinafoodservice.production.application.port.DenreesProduction;
import ca.vinaitsolution.vinafoodservice.production.application.port.LieuxProduction;
import ca.vinaitsolution.vinafoodservice.production.application.port.MetsProduction;
import ca.vinaitsolution.vinafoodservice.production.application.port.ReferencesProduction;
import ca.vinaitsolution.vinafoodservice.production.application.service.EnvironnementProduction;
import ca.vinaitsolution.vinafoodservice.production.application.service.EvaluationPerte;
import ca.vinaitsolution.vinafoodservice.production.application.service.PublicationPerte;
import ca.vinaitsolution.vinafoodservice.production.application.service.VerificationsProduction;
import ca.vinaitsolution.vinafoodservice.production.domaine.entite.Perte;
import ca.vinaitsolution.vinafoodservice.production.domaine.port.PerteRepository;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.CategoriePerteId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.CausePerteId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.Commentaire;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.LieuId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.NatureObjetPerte;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.ObjetPerte;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.PerteId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.Quantite;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.TypeRepasId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.UniteId;

import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Inscrit une perte au registre (EF-46, EF-50) : toutes les erreurs par champ ; catégorie et cause sont des valeurs en vigueur des
 * catalogues du tenant ; une perte de mets supérieure à la production enregistrée se confirme (EF-63) ; le mets perdu est valorisé
 * au coût de revient. {@code PerteEnregistree} est publié pour l'inventaire (mouvement {@code PERTE}, à venir).
 */
public class EnregistrerPerteGestionnaire {

    static final String PREFIXE = "production.perte";
    static final String SITE_INCONNU = PREFIXE + ".site-inconnu";
    static final String TYPE_INCONNU = PREFIXE + ".type-repas-inconnu";
    static final String OBJET_INCONNU = PREFIXE + ".objet-inconnu";
    static final String QUANTITE_INVALIDE = PREFIXE + ".quantite-invalide";
    static final String CATEGORIE_INCONNUE = PREFIXE + ".categorie-inconnue";
    static final String CAUSE_INCONNUE = PREFIXE + ".cause-inconnue";
    static final String LIEU_INCONNU = PREFIXE + ".lieu-inconnu";
    static final int JOURS_EN_ARRIERE = 90;

    private final PerteRepository pertes;
    private final VerificationsProduction verifications;
    private final Sources sources;
    private final Services services;

    /** Mets, denrées et lieux de stockage. */
    public record Sources(MetsProduction mets, DenreesProduction denrees, LieuxProduction lieux) {

        public Sources {
            Objects.requireNonNull(mets, "mets");
            Objects.requireNonNull(denrees, "denrees");
            Objects.requireNonNull(lieux, "lieux");
        }
    }

    /** Évaluation, publication et environnement des écritures. */
    public record Services(EvaluationPerte evaluation, PublicationPerte publication, EnvironnementProduction environnement) {

        public Services {
            Objects.requireNonNull(evaluation, "evaluation");
            Objects.requireNonNull(publication, "publication");
            Objects.requireNonNull(environnement, "environnement");
        }
    }

    public EnregistrerPerteGestionnaire(PerteRepository pertes, VerificationsProduction verifications, Sources sources,
                                        Services services) {
        this.pertes = pertes;
        this.verifications = verifications;
        this.sources = sources;
        this.services = services;
    }

    public PerteId traiter(EnregistrerPerteCommande commande) {
        LocataireId locataire = commande.locataire();
        EnregistrerPerteCommande.Constat saisi = commande.constat();
        ErreursValidation erreurs = new ErreursValidation();
        Optional<SiteId> site = verifications.siteAccessible(locataire, saisi.siteId());
        if (site.isEmpty()) {
            erreurs.ajouter("siteId", SITE_INCONNU);
        }
        services.environnement().erreurJour(saisi.jour(), JOURS_EN_ARRIERE, 0, PREFIXE).ifPresent(code -> erreurs.ajouter("jour", code));
        if (saisi.typeRepasId().isPresent()
                && !verifications.estEnVigueur(locataire, ReferencesProduction.ROLE_REPAS, saisi.typeRepasId())) {
            erreurs.ajouter("typeRepasId", TYPE_INCONNU);
        }
        Optional<ObjetPerte> objet = objet(locataire, saisi.objet(), erreurs);
        Optional<Quantite> quantite = erreurs.champ(() -> Quantite.lire(saisi.quantite(), true, "quantite", QUANTITE_INVALIDE));
        Optional<Perte.Classement> classement = classement(locataire, site, commande.classement(), erreurs);
        erreurs.verifier();
        Perte.Constat constat = new Perte.Constat(site.orElseThrow(), saisi.jour().orElseThrow(), saisi.typeRepasId().map(TypeRepasId::new),
                objet.orElseThrow(), quantite.orElseThrow());
        Perte perte = new Perte(new PerteId(services.environnement().generateur().nouveau()), locataire, constat,
                classement.orElseThrow(), services.evaluation().evaluer(locataire, constat, commande.confirmerDepassement()),
                Optional.empty(), services.environnement().saisie(commande.auteur()));
        pertes.ajouter(perte);
        services.publication().publier(perte);
        return perte.id();
    }

    private Optional<ObjetPerte> objet(LocataireId locataire, EnregistrerPerteCommande.Objet saisi, ErreursValidation erreurs) {
        Optional<NatureObjetPerte> nature = erreurs.champ(() -> NatureObjetPerte.depuis(saisi.nature()));
        if (nature.isEmpty()) {
            return Optional.empty();
        }
        Optional<ObjetPerte> objet = saisi.id().flatMap(id -> nature.get() == NatureObjetPerte.METS ? mets(locataire, id)
                : denree(locataire, id));
        if (objet.isEmpty()) {
            erreurs.ajouter("objet.id", OBJET_INCONNU);
        }
        return objet;
    }

    private Optional<ObjetPerte> mets(LocataireId locataire, UUID id) {
        RecetteId recette = new RecetteId(id);
        return Optional.ofNullable(sources.mets().parIdentifiants(locataire, Set.of(recette)).get(recette))
                .map(mets -> ObjetPerte.mets(recette, mets.nom()));
    }

    private Optional<ObjetPerte> denree(LocataireId locataire, UUID id) {
        return sources.denrees().denree(locataire, new DenreeId(id))
                .map(denree -> ObjetPerte.denree(denree.id(), denree.nom(), new UniteId(denree.unitePrincipaleId())));
    }

    private Optional<Perte.Classement> classement(LocataireId locataire, Optional<SiteId> site,
                                                  EnregistrerPerteCommande.Classement saisi, ErreursValidation erreurs) {
        boolean categorie = verifications.estEnVigueur(locataire, ReferencesProduction.ROLE_CATEGORIES, saisi.categorieId());
        if (!categorie) {
            erreurs.ajouter("categorieId", CATEGORIE_INCONNUE);
        }
        boolean cause = verifications.estEnVigueur(locataire, ReferencesProduction.ROLE_CAUSES, saisi.causeId());
        if (!cause) {
            erreurs.ajouter("causeId", CAUSE_INCONNUE);
        }
        boolean lieu = saisi.lieuId().isEmpty() || site.map(connu -> sources.lieux().lieux(locataire, connu).stream()
                .anyMatch(candidat -> candidat.id().equals(saisi.lieuId().get()))).orElse(true);
        if (!lieu) {
            erreurs.ajouter("lieuId", LIEU_INCONNU);
        }
        Optional<Optional<Commentaire>> commentaire = erreurs.champ(() -> Commentaire.lire(saisi.commentaire()));
        if (!categorie || !cause || !lieu || commentaire.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new Perte.Classement(new CategoriePerteId(saisi.categorieId().orElseThrow()),
                new CausePerteId(saisi.causeId().orElseThrow()), saisi.lieuId().map(LieuId::new), commentaire.get()));
    }
}
