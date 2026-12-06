import type { Alerte } from "../../domaine/modele/Alerte";
import type { FormatsAlertes } from "./useFormatsAlertes";

/** Facteurs publiés de l'alerte (ADR 0104), repliés : échéance, quantité, seuil appliqué… */
export function FacteursAlerte({ alerte, formats }: { readonly alerte: Alerte; readonly formats: FormatsAlertes }) {
  const { t } = formats;
  if (alerte.facteurs.length === 0) return null;
  return (
    <details className="facteurs-alerte">
      <summary>{t("pilotage.alertes.pourquoi")}{" "}<span className="visuellement-masque">{alerte.nomObjet}</span></summary>
      <dl className="facteurs-indicateur">
        {alerte.facteurs.map((facteur) => (
          <div key={facteur.code}>
            <dt>{t(`pilotage.alertes.facteur.${facteur.code}`, { defaultValue: facteur.code })}</dt>
            <dd>{formats.facteur(facteur)}</dd>
          </div>
        ))}
      </dl>
    </details>
  );
}
