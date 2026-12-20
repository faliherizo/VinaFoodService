import { useTranslation } from "react-i18next";
import { formaterDateCivile, formaterNombre } from "../../../commun/domaine/regle/formatsLocaux";
import type { AvisReception } from "../../domaine/modele/Reception";
import { annoncesNonCommandees, ecartsAvis } from "../../domaine/regle/receptions";

/**
 * Avis de livraison du fournisseur (VF-53, EF-41) : numéro, réception, conformité ou nombre d'écarts à la commande, et lignes
 * annoncées sans être commandées. Les propositions se lisent ensuite article par article.
 */
export function ResumeAvisLivraison({ avis }: { readonly avis: AvisReception }) {
  const { t, i18n } = useTranslation();
  const jour = formaterDateCivile(avis.recuLe.slice(0, 10), i18n.language);
  const ecarts = ecartsAvis(avis);
  const nonCommandees = annoncesNonCommandees(avis);
  return (
    <section className="avis-livraison" aria-labelledby="titre-avis-livraison">
      <h2 id="titre-avis-livraison">{t("approvisionnement.reception.avis.titre")}</h2>
      <p>{avis.livraisonPrevue === null ? t("approvisionnement.reception.avis.recuSansDate", { numero: avis.numero, jour })
        : t("approvisionnement.reception.avis.recu", { numero: avis.numero, jour,
          livraison: formaterDateCivile(avis.livraisonPrevue, i18n.language) })}</p>
      <p>{ecarts === 0 ? t("approvisionnement.reception.avis.conforme") : t("approvisionnement.reception.avis.ecarts", { count: ecarts })}</p>
      {nonCommandees.length > 0 && <>
        <h3>{t("approvisionnement.reception.avis.nonCommandes")}</h3>
        <ul>
          {nonCommandees.map((constat) => constat.annoncee !== null && <li key={constat.annoncee.codeProduit}>
            {t("approvisionnement.reception.avis.nonCommande", { code: constat.annoncee.codeProduit,
              quantite: formaterNombre(constat.annoncee.quantite, i18n.language) })}</li>)}
        </ul>
      </>}
      <p>{t("approvisionnement.reception.avis.aide")}</p>
    </section>
  );
}
