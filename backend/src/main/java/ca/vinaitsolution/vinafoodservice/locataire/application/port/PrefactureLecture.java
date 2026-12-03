package ca.vinaitsolution.vinafoodservice.locataire.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.RegistrePlateforme;
import ca.vinaitsolution.vinafoodservice.locataire.application.vue.PrefactureVue;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.Periode;

import java.util.List;

/** Préfactures d'une période, tous tenants confondus (ADR 0021), en portée plateforme. */
@RegistrePlateforme
public interface PrefactureLecture {

    /** Préfactures triées par code de tenant, au plus {@link ReferentielBorne#MAXIMUM}. */
    @ReferentielBorne
    List<PrefactureVue> parPeriode(Periode periode);
}
