package ca.vinaitsolution.vinafoodservice.locataire.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.RegistrePlateforme;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.application.vue.LocataireVue;

import java.util.Optional;

/** Lecture du registre par la console plateforme (ADR 0011) : couvre tous les tenants par nature. */
@RegistrePlateforme
public interface LocataireLecture {

    Page<LocataireVue> lister(Pagination pagination);

    Optional<LocataireVue> parIdentifiant(LocataireId id);
}
