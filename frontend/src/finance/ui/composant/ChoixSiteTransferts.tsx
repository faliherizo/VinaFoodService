import { useId } from "react";
import { useTranslation } from "react-i18next";
import type { SiteTransfert } from "../../domaine/modele/Finance";

interface Proprietes {
  readonly sites: readonly SiteTransfert[];
  readonly siteId: string;
  readonly onChoisir: (siteId: string) => void;
}

/** Site de travail parmi les sites lisibles de la portée ; le choix est gardé dans l'adresse. */
export function ChoixSiteTransferts({ sites, siteId, onChoisir }: Proprietes) {
  const { t } = useTranslation();
  const id = useId();
  return (
    <div className="champ choix-site">
      <label htmlFor={id}>{t("finance.site")}</label>
      <select id={id} value={siteId} onChange={(evenement) => onChoisir(evenement.currentTarget.value)}>
        <option value="">{t("finance.choisirSite")}</option>
        {sites.filter((site) => site.lisible).map((site) => <option key={site.id} value={site.id}>{`${site.code} — ${site.nom}`}</option>)}
      </select>
    </div>
  );
}
