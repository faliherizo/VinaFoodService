import { useId } from "react";
import { useTranslation } from "react-i18next";
import type { Fournisseur, Site } from "../../domaine/modele/Commande";
import type { FiltresReceptions as Filtres } from "../../domaine/modele/Reception";

interface Proprietes {
  readonly filtres: Filtres;
  readonly sites: readonly Site[];
  readonly fournisseurs: readonly Fournisseur[];
  readonly onChanger: (filtres: Filtres) => void;
}

/** Site et fournisseur (ceux du site choisi) ; une valeur vide ne filtre pas. */
export function FiltresReceptions({ filtres, sites, fournisseurs, onChanger }: Proprietes) {
  const { t } = useTranslation();
  const id = useId();
  return (
    <div className="filtres">
      <div className="champ">
        <label htmlFor={`${id}-site`}>{t("approvisionnement.filtre.site")}</label>
        <select id={`${id}-site`} value={filtres.siteId}
          onChange={(evenement) => onChanger({ siteId: evenement.currentTarget.value, fournisseurId: "" })}>
          <option value="">{t("approvisionnement.filtre.tousLesSites")}</option>
          {sites.map((site) => <option key={site.id} value={site.id}>{`${site.code} — ${site.nom}`}</option>)}
        </select>
      </div>
      <div className="champ">
        <label htmlFor={`${id}-fournisseur`}>{t("approvisionnement.filtre.fournisseur")}</label>
        <select id={`${id}-fournisseur`} value={filtres.fournisseurId} disabled={filtres.siteId === ""}
          aria-describedby={`${id}-aide`} onChange={(evenement) => onChanger({ ...filtres, fournisseurId: evenement.currentTarget.value })}>
          <option value="">{t("approvisionnement.filtre.tousLesFournisseurs")}</option>
          {fournisseurs.map((fournisseur) => <option key={fournisseur.id} value={fournisseur.id}>{fournisseur.nom}</option>)}
        </select>
        <p id={`${id}-aide`}>{t("approvisionnement.filtre.aideFournisseur")}</p>
      </div>
    </div>
  );
}
