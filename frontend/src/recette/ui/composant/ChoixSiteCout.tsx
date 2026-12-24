import { useId } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useSitesCoutRecette } from "../../application/cas-utilisation/useCoutRecette";

interface Proprietes {
  readonly siteId: string;
  readonly onChoisir: (siteId: string) => void;
}

/** « Site des coûts » : les fournisseurs du site fixent le prix des ingrédients (EF-10) ; seuls les sites de la portée sont offerts. */
export function ChoixSiteCout({ siteId, onChoisir }: Proprietes) {
  const { t } = useTranslation();
  const id = useId();
  const sites = useSitesCoutRecette();
  return (
    <div className="champ champ-site-cout">
      <label htmlFor={id}>{t("recette.cout.site")}</label>
      <p id={`${id}-aide`}>{t("recette.cout.aideSite")}</p>
      <select id={id} value={siteId} aria-describedby={`${id}-aide`} onChange={(evenement) => { onChoisir(evenement.currentTarget.value); }}>
        <option value="">{t("recette.cout.aucunSite")}</option>
        {(sites.data ?? []).map((site) => <option key={site.id} value={site.id}>{`${site.code} — ${site.nom}`}</option>)}
      </select>
      {sites.isError && <AlerteErreur erreur={sites.error} />}
    </div>
  );
}
