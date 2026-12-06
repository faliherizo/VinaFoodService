import { useState } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useSitesSynchronisation, useTelechargerSite } from "../../application/cas-utilisation/useSynchronisation";
import type { PaquetSite, SiteSynchronisable } from "../../domaine/modele/Synchronisation";
import { formaterInstant } from "../../domaine/regle/synchronisation";

function Validite({ paquet }: { readonly paquet: PaquetSite }) {
  const { t, i18n } = useTranslation();
  return (
    <dl className="fiche-generale">
      <dt>{t("synchronisation.donnees.site")}</dt><dd>{paquet.site.nom}</dd>
      <dt>{t("synchronisation.donnees.telechargeLe")}</dt><dd>{formaterInstant(paquet.validite.telechargeLe, i18n.language)}</dd>
      <dt>{t("synchronisation.donnees.valideJusquau")}</dt>
      <dd>{t("synchronisation.donnees.validite", { instant: formaterInstant(paquet.validite.valideJusquau, i18n.language),
        count: paquet.validite.dureeHeures })}</dd>
      <dt>{t("synchronisation.donnees.protection")}</dt><dd>{t("synchronisation.donnees.chiffrement")}</dd>
    </dl>
  );
}

function premierSite(sites: readonly SiteSynchronisable[] | undefined): string {
  return sites?.[0]?.id ?? "";
}

function FormulaireTelechargement({ siteCourant, estEnLigne, aDesDonnees }: { readonly siteCourant: string | null;
  readonly estEnLigne: boolean; readonly aDesDonnees: boolean }) {
  const { t } = useTranslation();
  const sites = useSitesSynchronisation();
  const telechargement = useTelechargerSite();
  const [choisi, setChoisi] = useState<string | null>(null);
  const siteId = choisi ?? siteCourant ?? premierSite(sites.data);
  const estBloque = !estEnLigne || siteId === "" || telechargement.isPending;
  return (
    <form className="formulaire-telechargement" onSubmit={(evenement) => { evenement.preventDefault(); telechargement.mutate(siteId); }}>
      {telechargement.error !== null && <AlerteErreur erreur={telechargement.error} />}
      <label htmlFor="site-synchronisation">{t("synchronisation.donnees.choixSite")}</label>
      <select id="site-synchronisation" value={siteId} disabled={!estEnLigne} onChange={(evenement) => { setChoisi(evenement.target.value); }}>
        {(sites.data ?? []).map((site) => <option key={site.id} value={site.id}>{site.nom}</option>)}
      </select>
      <div className="actions">
        <button type="submit" disabled={estBloque}>
          {t(aDesDonnees ? "synchronisation.donnees.telechargerDeNouveau" : "synchronisation.donnees.telecharger")}</button>
      </div>
      {!estEnLigne && <p>{t("synchronisation.donnees.requiertReseau")}</p>}
    </form>
  );
}

/**
 * Données du site (maquette 16) : site choisi parmi ceux que la personne peut synchroniser, date de téléchargement, validité
 * (paramètre du tenant), chiffrement local et effacement à la déconnexion ; « Télécharger à nouveau les données du site ».
 */
export function DonneesSite({ paquet, estEnLigne }: { readonly paquet: PaquetSite | null; readonly estEnLigne: boolean }) {
  const { t } = useTranslation();
  return (
    <>
      {paquet === null ? <p>{t("synchronisation.donnees.aucune")}</p> : <Validite paquet={paquet} />}
      <FormulaireTelechargement siteCourant={paquet?.site.id ?? null} estEnLigne={estEnLigne} aDesDonnees={paquet !== null} />
    </>
  );
}
