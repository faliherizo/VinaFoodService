import { useId, useState } from "react";
import { useDenreesAlertes } from "../../application/cas-utilisation/useAlertes";
import type { DenreeAlerte } from "../../domaine/modele/Alerte";
import type { SitePilotage } from "../../domaine/modele/Rapport";
import { ChampAlerte } from "./ChampAlerte";
import type { FormatsAlertes } from "./useFormatsAlertes";

/** Niveau critique en saisie : la denrée nommée, le site (vide : tous) et la quantité telle que tapée. */
export interface NiveauSaisi {
  readonly denreeId: string;
  readonly nom: string;
  readonly siteId: string;
  readonly quantite: string;
}

interface Proprietes {
  readonly niveaux: readonly NiveauSaisi[];
  readonly sites: readonly SitePilotage[];
  readonly erreur: unknown;
  readonly formats: FormatsAlertes;
  readonly onChanger: (niveaux: readonly NiveauSaisi[]) => void;
}

function Recherche({ formats, onAjouter }: { readonly formats: FormatsAlertes; readonly onAjouter: (denree: DenreeAlerte) => void }) {
  const { t } = formats;
  const id = useId();
  const [texte, setTexte] = useState("");
  const proposees = useDenreesAlertes(texte);
  return (
    <div className="champ">
      <label htmlFor={id}>{t("pilotage.alertes.parametres.rechercher")}</label>
      <p id={`${id}-aide`}>{t("pilotage.alertes.parametres.aideRecherche")}</p>
      <input id={id} type="search" value={texte} aria-describedby={`${id}-aide`} onChange={(evenement) => { setTexte(evenement.currentTarget.value); }} />
      <p role="status" aria-live="polite">
        {proposees.isSuccess ? t("pilotage.alertes.parametres.proposees", { count: proposees.data.length }) : ""}
      </p>
      {proposees.isSuccess && proposees.data.length > 0 && (
        <ul className="actions">
          {proposees.data.map((denree) => (
            <li key={denree.id}>
              <button type="button" onClick={() => { onAjouter(denree); setTexte(""); }}>
                {t("pilotage.alertes.parametres.ajouter", { nom: denree.nom })}
              </button>
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}

function ChoixSite({ niveau, rang, sites, formats, onChoisir }: { readonly niveau: NiveauSaisi; readonly rang: number;
  readonly sites: readonly SitePilotage[]; readonly formats: FormatsAlertes; readonly onChoisir: (siteId: string) => void }) {
  const id = useId();
  return (
    <div className="champ">
      <label htmlFor={id}>{formats.t("pilotage.alertes.parametres.site")}</label>
      <select id={id} name={`niveaux[${String(rang)}].siteId`} value={niveau.siteId} onChange={(evenement) => { onChoisir(evenement.currentTarget.value); }}>
        <option value="">{formats.t("pilotage.alertes.parametres.tousLesSites")}</option>
        {sites.map((site) => <option key={site.id} value={site.id}>{site.nom}</option>)}
      </select>
    </div>
  );
}

/** Niveaux critiques par denrée (inventaire critique) : quantité sous laquelle le stock est critique, pour un site ou pour tous. */
export function NiveauxCritiques({ niveaux, sites, erreur, formats, onChanger }: Proprietes) {
  const { t } = formats;
  const remplacer = (rang: number, niveau: NiveauSaisi) => { onChanger(niveaux.map((courant, indice) => (indice === rang ? niveau : courant))); };
  return (
    <section aria-labelledby="titre-niveaux-critiques">
      <h2 id="titre-niveaux-critiques">{t("pilotage.alertes.parametres.niveaux")}</h2>
      <p>{t("pilotage.alertes.parametres.explicationNiveaux")}</p>
      {niveaux.length === 0 ? <p>{t("pilotage.alertes.parametres.aucunNiveau")}</p> : (
        <ul className="niveaux-critiques">
          {niveaux.map((niveau, rang) => (
            <li key={`${niveau.denreeId}|${String(rang)}`}>
              <p><strong>{niveau.nom === "" ? t("pilotage.alertes.parametres.denreeRetiree") : niveau.nom}</strong></p>
              <ChoixSite niveau={niveau} rang={rang} sites={sites} formats={formats} onChoisir={(siteId) => { remplacer(rang, { ...niveau, siteId }); }} />
              <ChampAlerte libelle={t("pilotage.alertes.parametres.quantite")} nom={`niveaux[${String(rang)}].quantite`} valeur={niveau.quantite}
                erreur={erreur} formats={formats} onChanger={(quantite) => { remplacer(rang, { ...niveau, quantite }); }} />
              <div className="actions">
                <button type="button" onClick={() => { onChanger(niveaux.filter((_, indice) => indice !== rang)); }}>
                  {t("pilotage.alertes.parametres.retirer")}{" "}<span className="visuellement-masque">{niveau.nom}</span>
                </button>
              </div>
            </li>
          ))}
        </ul>
      )}
      <Recherche formats={formats} onAjouter={(denree) => { onChanger([...niveaux, { denreeId: denree.id, nom: denree.nom, siteId: "", quantite: "" }]); }} />
    </section>
  );
}
