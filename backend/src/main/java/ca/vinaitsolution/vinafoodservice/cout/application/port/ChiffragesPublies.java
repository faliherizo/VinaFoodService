package ca.vinaitsolution.vinafoodservice.cout.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.ChiffragePublieVue;

import java.util.List;

/**
 * Port publié par le coût de revient (VF-20, ADR 0152) : le chiffrage détaillé de chaque recette active demandée, au site et à la
 * date des prix — portions de base, et pour chaque ingrédient sa denrée, sa quantité dans l'unité principale et le coût unitaire
 * de l'offre retenue —, calculé à la lecture comme l'écran du coût (ADR 0116). Une simulation y lit les quantités des denrées et
 * fait varier un prix sans rien écrire. Aucune portée d'utilisateur n'est appliquée : le lecteur exige
 * {@link CoutsPublies#PERMISSION_LECTURE} sur le site avant d'exposer un montant. Une recette sans version active n'est pas rendue.
 */
public interface ChiffragesPublies {

    /** @throws ca.vinaitsolution.vinafoodservice.cout.domaine.exception.DemandeDeCoutTropVaste par la demande, au-delà de 500 recettes */
    @LectureComposeeBornee(borne = "au plus 500 recettes (CoutsPublies.RECETTES_MAX), leurs ingrédients")
    List<ChiffragePublieVue> chiffrages(LocataireId locataire, CoutsPublies.Demande demande);
}
