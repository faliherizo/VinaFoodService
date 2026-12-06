import { useId } from "react";
import { useTranslation } from "react-i18next";
import type { ValeurSite } from "../../domaine/modele/Inventaire";

interface Proprietes {
  readonly sites: readonly ValeurSite[];
  readonly siteId: string;
  readonly onChoisir: (siteId: string) => void;
}

/** Site de la portée dont on consulte l'inventaire ; le choix est gardé dans l'adresse (retour depuis une prise). */
export function ChoixSite({ sites, siteId, onChoisir }: Proprietes) {
  const { t } = useTranslation();
  const id = useId();
  return (
    <div className="champ choix-site">
      <label htmlFor={id}>{t("inventaire.site")}</label>
      <select id={id} value={siteId} onChange={(evenement) => onChoisir(evenement.currentTarget.value)}>
        <option value="">{t("inventaire.choisirSite")}</option>
        {sites.map((site) => <option key={site.siteId} value={site.siteId}>{`${site.code} — ${site.nom}`}</option>)}
      </select>
    </div>
  );
}
