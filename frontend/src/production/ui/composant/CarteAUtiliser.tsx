import { useTranslation } from "react-i18next";
import { formaterDateCivile, formaterNombre } from "../../../commun/domaine/regle/formatsLocaux";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useSurplus } from "../../application/cas-utilisation/useProduction";

interface Proprietes {
  readonly siteId: string;
  readonly jour: string;
}

/**
 * « À utiliser en priorité » : surplus du site encore utilisables, les plus pressés d'abord (EF-45). Les dates limites des lots
 * et les alertes viendront de l'inventaire et des alertes (VF-11, VF-14).
 */
export function CarteAUtiliser({ siteId, jour }: Proprietes) {
  const { t, i18n } = useTranslation();
  const surplus = useSurplus(siteId, jour, 1);
  return (
    <section aria-labelledby="titre-a-utiliser" className="carte-a-utiliser">
      <h2 id="titre-a-utiliser">{t("production.journee.aUtiliser")}</h2>
      {surplus.isPending && <p role="status">{t("commun.chargement")}</p>}
      {surplus.isError && <AlerteErreur erreur={surplus.error} />}
      {surplus.data?.elements.length === 0 && <p>{t("production.surplus.aucun")}</p>}
      {surplus.data !== undefined && surplus.data.elements.length > 0 && (
        <ul className="liste-a-utiliser">
          {surplus.data.elements.map((element) => (
            <li key={element.id}>
              {t("production.journee.surplusAUtiliser", { mets: element.nomMets,
                quantite: formaterNombre(element.portions, i18n.language),
                limite: formaterDateCivile(element.utiliserAuPlusTard, i18n.language) })}
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}
