package ca.vinaitsolution.vinafoodservice.production.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinafoodservice.production.domaine.entite.Perte;
import ca.vinaitsolution.vinafoodservice.production.domaine.evenement.PerteEnregistree;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.PerteId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.UniteId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.Valorisation;

import java.util.Objects;

/** Traduit une écriture du registre des pertes en {@link PerteEnregistree}, types du JDK seulement, et la publie. */
public record PublicationPerte(PublicateurEvenements publicateur) {

    public PublicationPerte {
        Objects.requireNonNull(publicateur, "publicateur");
    }

    public void publier(Perte perte) {
        Perte.Constat constat = perte.constat();
        publicateur.publier(new PerteEnregistree(perte.locataire(), perte.id().valeur(),
                new PerteEnregistree.Lieu(constat.site().valeur(), constat.jour()),
                new PerteEnregistree.Objet(constat.objet().nature().name(), constat.objet().id(), constat.quantite().valeur(),
                        constat.objet().unite().map(UniteId::valeur)),
                new PerteEnregistree.Classement(perte.classement().categorie().valeur(), perte.classement().cause().valeur(),
                        perte.evaluation().valorisation().map(Valorisation::montant)),
                perte.correction().map(Perte.Correction::corrigee).map(PerteId::valeur)));
    }
}
