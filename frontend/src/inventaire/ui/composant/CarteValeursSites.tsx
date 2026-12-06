import { useId } from "react";
import { useTranslation } from "react-i18next";
import { formaterNombre } from "../../../commun/domaine/regle/formatsLocaux";
import type { ValeurSite } from "../../domaine/modele/Inventaire";
import { useFormatMontant } from "./useFormatMontant";

/** Valeur de l'inventaire complet de chaque site de la portée (EF-31). */
export function CarteValeursSites({ valeurs }: { readonly valeurs: readonly ValeurSite[] }) {
  const { t, i18n } = useTranslation();
  const id = useId();
  const montant = useFormatMontant();
  return (
    <section aria-labelledby={id}>
      <h2 id={id}>{t("inventaire.valeurs.titre")}</h2>
      {valeurs.length === 0 ? <p>{t("inventaire.valeurs.aucun")}</p> : (
        <table className="tableau-empile tableau-inventaire">
          <caption>{t("inventaire.valeurs.legende")}</caption>
          <thead>
            <tr>
              <th scope="col">{t("inventaire.valeurs.site")}</th>
              <th scope="col" className="nombre">{t("inventaire.valeurs.denrees")}</th>
              <th scope="col" className="nombre">{t("inventaire.valeurs.valeur")}</th>
            </tr>
          </thead>
          <tbody>
            {valeurs.map((site) => (
              <tr key={site.siteId}>
                <th scope="row">{`${site.code} — ${site.nom}`}</th>
                <td className="nombre" data-libelle={t("inventaire.valeurs.denrees")}>{formaterNombre(site.nombreDenrees, i18n.language)}</td>
                <td className="nombre" data-libelle={t("inventaire.valeurs.valeur")}>{montant(site.valeur)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </section>
  );
}
