package ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ArticleLigneVue;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ContratVue;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ErreurLigneVue;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.LignePrixVue;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ListePrixVue;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.PrixConvenuVue;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.EtatListe;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.PeriodeContrat;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.jpa.ContratJpa;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.jpa.ErreurLignePrixJpa;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.jpa.LignePrixJpa;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.jpa.ListePrixJpa;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.jpa.PrixConvenuJpa;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Entités JPA ⇒ vues de lecture de la tarification. */
public final class TarificationVueMappeur {

    private TarificationVueMappeur() {
    }

    /**
     * Une liste non rejetée est en vigueur jusqu'à la veille de la liste suivante du même fournisseur ({@code suivante}) ; une liste
     * rejetée n'a jamais été en vigueur.
     */
    public static ListePrixVue liste(ListePrixJpa liste, Optional<LocalDate> suivante) {
        ListePrixJpa.Provenance provenance = liste.provenance();
        ListePrixJpa.Etat etat = liste.etat();
        Optional<LocalDate> fin = EtatListe.REJETEE.name().equals(etat.etat()) ? Optional.empty()
                : suivante.map(jour -> jour.minusDays(1));
        return new ListePrixVue(liste.id(), provenance.fournisseurId(), provenance.enVigueurLe(), fin, provenance.source(),
                etat.etat(), etat.nombreLignes(), etat.enQuarantaine(), etat.enErreur(), provenance.chargement().le(),
                liste.suivi().version());
    }

    public static LignePrixVue ligne(LignePrixJpa ligne, List<ErreurLignePrixJpa> erreurs) {
        Optional<LignePrixJpa.Reconnaissance> reconnue = ligne.reconnaissance();
        return new LignePrixVue(ligne.numero(), ligne.saisie().codeProduit(), ligne.saisie().prixSaisi(),
                reconnue.map(r -> new ArticleLigneVue(r.articleId(), r.denreeId(), r.designation(), r.format())),
                reconnue.map(LignePrixJpa.Reconnaissance::ancienPrix), reconnue.map(LignePrixJpa.Reconnaissance::prix),
                reconnue.map(LignePrixJpa.Reconnaissance::variation), ligne.statut(),
                erreurs.stream().map(erreur -> new ErreurLigneVue(erreur.colonne(), erreur.code())).toList(),
                ligne.examen().map(LignePrixJpa.Examen::motif));
    }

    public static ContratVue contrat(ContratJpa contrat, List<UUID> sites, int nombrePrixConvenus, LocalDate aujourdhui) {
        ContratJpa.Conditions conditions = contrat.conditions();
        return new ContratVue(contrat.id(), conditions.fournisseurId(), conditions.numero(), conditions.debut(), conditions.fin(),
                sites, nombrePrixConvenus, new PeriodeContrat(conditions.debut(), conditions.fin()).etat(aujourdhui).name(),
                contrat.suivi().version());
    }

    public static PrixConvenuVue prixConvenu(PrixConvenuJpa prix) {
        PrixConvenuJpa.Article article = prix.article();
        return new PrixConvenuVue(prix.articleId(), article.codeProduit(), article.designation(), article.format(),
                prix.conditions().prix(), prix.conditions().tolerance());
    }
}
