package ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.entite.LignePrix;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.entite.ListePrix;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ArticleId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ArticleRetenu;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ErreurLigne;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.Examen;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ListePrixId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.Montant;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.MotifRejet;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.SourcePrix;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.StatutLigne;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.Variation;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.jpa.ErreurLignePrixJpa;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.jpa.LignePrixJpa;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.jpa.ListePrixJpa;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.jpa.PrixJpa;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;

/** Entités JPA ⇄ agrégat {@link ListePrix} et ses lignes ; les prix appliqués sont dérivés des lignes. */
public final class ListePrixPersistanceMappeur {

    private ListePrixPersistanceMappeur() {
    }

    public static ListePrixJpa enregistrement(ListePrix liste) {
        ListePrix.Entete entete = liste.entete();
        ListePrix.Provenance provenance = entete.provenance();
        ListePrixJpa.Suivi chargement = new ListePrixJpa.Suivi(0, entete.chargement().auteur().sujet(), entete.chargement().le());
        return new ListePrixJpa(new ListePrixJpa.Cle(entete.locataire().valeur(), entete.id().valeur()),
                new ListePrixJpa.Provenance(provenance.fournisseur().valeur(), provenance.enVigueurLe(), provenance.source().name(),
                        chargement), etat(liste), suivi(liste));
    }

    public static ListePrixJpa.Etat etat(ListePrix liste) {
        return new ListePrixJpa.Etat(liste.etat().name(), liste.nombreLignes(), liste.enQuarantaine(), liste.enErreur());
    }

    public static ListePrixJpa.Suivi suivi(ListePrix liste) {
        Revision revision = liste.revision();
        return new ListePrixJpa.Suivi(revision.version().numero(),
                revision.auteur().orElse(liste.entete().chargement().auteur()).sujet(), revision.le());
    }

    public static LignePrixJpa ligne(ListePrix liste, LignePrix ligne) {
        LignePrixJpa.Cle cle = new LignePrixJpa.Cle(liste.entete().locataire().valeur(), liste.entete().id().valeur(), ligne.numero());
        return new LignePrixJpa(cle, new LignePrixJpa.Saisie(ligne.saisie().codeProduit(), ligne.saisie().prix()),
                ligne.controle().map(ListePrixPersistanceMappeur::reconnaissance), ligne.statut().name());
    }

    private static LignePrixJpa.Reconnaissance reconnaissance(LignePrix.Controle controle) {
        ArticleRetenu article = controle.article();
        return new LignePrixJpa.Reconnaissance(article.article().valeur(), article.denree().valeur(), article.designation(),
                article.format(), controle.prix().valeur(), controle.ancien().map(Montant::valeur).orElse(null),
                controle.variation().map(Variation::pourcentage).orElse(null));
    }

    public static List<ErreurLignePrixJpa> erreurs(ListePrix liste, LignePrix ligne) {
        UUID locataire = liste.entete().locataire().valeur();
        UUID id = liste.entete().id().valeur();
        return IntStream.range(0, ligne.erreurs().size()).mapToObj(rang -> new ErreurLignePrixJpa(
                new ErreurLignePrixJpa.Cle(locataire, id, ligne.numero(), rang + 1), ligne.erreurs().get(rang).colonne(),
                ligne.erreurs().get(rang).code())).toList();
    }

    /** Le décompte d'un examen : la décision et son auteur ; vide pour une ligne jamais examinée. */
    public static Optional<LignePrixJpa.Examen> examen(LignePrix ligne) {
        return ligne.examen().map(examen -> new LignePrixJpa.Examen(examen.motif().map(MotifRejet::valeur).orElse(null),
                examen.auteur().sujet(), examen.le()));
    }

    /** Prix ajouté par une ligne appliquée ou acceptée, par l'auteur et à l'instant donnés (ajout seul, ADR 0112). */
    public static PrixJpa prix(ListePrix liste, LignePrix ligne, UUID id, PrixJpa.Origine origine) {
        LignePrix.Controle controle = ligne.controle().orElseThrow();
        ListePrix.Provenance provenance = liste.entete().provenance();
        return new PrixJpa(new PrixJpa.Cle(liste.entete().locataire().valeur(), id),
                new PrixJpa.Article(controle.article().article().valeur(), provenance.fournisseur().valeur(),
                        controle.article().denree().valeur()),
                new PrixJpa.Valeur(controle.prix().valeur(), provenance.enVigueurLe(), provenance.source().name()), origine);
    }

    public static ListePrix liste(ListePrixJpa liste, List<LignePrixJpa> lignes, Map<Integer, List<ErreurLignePrixJpa>> erreurs) {
        ListePrixJpa.Provenance provenance = liste.provenance();
        ListePrix.Entete entete = new ListePrix.Entete(new ListePrixId(liste.id()), new LocataireId(liste.locataireId()),
                new ListePrix.Provenance(new FournisseurId(provenance.fournisseurId()), provenance.enVigueurLe(),
                        SourcePrix.valueOf(provenance.source())),
                new ListePrix.Chargement(new Acteur(provenance.chargement().par()), provenance.chargement().le()));
        ListePrixJpa.Suivi suivi = liste.suivi();
        return new ListePrix(entete, liste.etat().nombreLignes(),
                lignes.stream().map(ligne -> lignePrix(ligne, erreurs.getOrDefault(ligne.numero(), List.of()))).toList(),
                new Revision(new VersionAgregat(suivi.version()), Optional.of(new Acteur(suivi.par())), suivi.le()));
    }

    /** Le code produit d'une ligne reconnue est celui de l'article retenu : la saisie l'a désigné. */
    static LignePrix lignePrix(LignePrixJpa ligne, List<ErreurLignePrixJpa> erreurs) {
        String code = ligne.saisie().codeProduit();
        return new LignePrix(ligne.numero(), new LignePrix.Saisie(code, ligne.saisie().prixSaisi()),
                ligne.reconnaissance().map(reconnue -> controle(reconnue, code)), StatutLigne.valueOf(ligne.statut()),
                erreurs.stream().map(erreur -> new ErreurLigne(erreur.colonne(), erreur.code())).toList(),
                ligne.examen().map(examen -> new Examen(new Acteur(examen.par()), examen.le(),
                        Optional.ofNullable(examen.motif()).map(MotifRejet::new))));
    }

    private static LignePrix.Controle controle(LignePrixJpa.Reconnaissance reconnue, String code) {
        return new LignePrix.Controle(new ArticleRetenu(new ArticleId(reconnue.articleId()), new DenreeId(reconnue.denreeId()),
                code, reconnue.designation(), reconnue.format()), new Montant(reconnue.prix()),
                Optional.ofNullable(reconnue.ancienPrix()).map(Montant::new),
                Optional.ofNullable(reconnue.variation()).map(Variation::new));
    }
}
