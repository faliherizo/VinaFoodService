import { useState } from "react";
import { useSearchParams } from "react-router";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useAccuserAlerte, useAlertes } from "../../application/cas-utilisation/useAlertes";
import type { Alerte, FiltresAlertes as Filtres } from "../../domaine/modele/Alerte";
import { ALERTES_PAR_PAGE, filtresDemandes, versAdresseAlertes } from "../../domaine/regle/alertes";
import { FiltresAlertes } from "../composant/FiltresAlertes";
import { TableauAlertes } from "../composant/TableauAlertes";
import { useFormatsAlertes, type FormatsAlertes } from "../composant/useFormatsAlertes";
import { SectionMesAvis } from "../composant/SectionMesAvis";
import { SectionCanalAvis } from "../composant/SectionCanalAvis";
import { ModaleAbonnementAlertes } from "../modale/ModaleAbonnementAlertes";
import { ModaleTraiterAlerte } from "../modale/ModaleTraiterAlerte";

/** Sources en échec : annoncées, les alertes des autres sources restent affichées. */
function Indisponibles({ sources, formats }: { readonly sources: readonly string[]; readonly formats: FormatsAlertes }) {
  if (sources.length === 0) return null;
  return <p role="status" className="precision">{formats.t("pilotage.alertes.indisponibles", { count: sources.length })}</p>;
}

/**
 * Alertes métier (VF-14 ; EF-47, maquette 01) : liste paginée de la plus grave à la moins grave, filtres par site, genre, gravité
 * et état (dans l'adresse), facteurs de chaque alerte, lien vers l'écran où agir, accusé « vue » ou traitement motivé ; abonnement et
 * avis des alertes nouvelles (VF-50) ; canal courriel de mes avis, sur consentement (VF-59).
 */
export function PageAlertes() {
  const formats = useFormatsAlertes();
  const { t } = formats;
  const [adresse, setAdresse] = useSearchParams();
  const { filtres, page } = filtresDemandes((nom) => adresse.get(nom));
  const alertes = useAlertes(filtres, page, ALERTES_PAR_PAGE);
  const accuse = useAccuserAlerte();
  const [aTraiter, setATraiter] = useState<Alerte | null>(null);
  const naviguer = (suivants: Filtres, suivante: number) => { setAdresse(new URLSearchParams(versAdresseAlertes(suivants, suivante))); };
  const donnees = alertes.data;
  return (
    <main aria-busy={alertes.isPending || alertes.isPlaceholderData}>
      <h1>{t("pilotage.alertes.titre")}</h1>
      <p>{t("pilotage.alertes.explication")}</p>
      <ModaleAbonnementAlertes formats={formats} />
      <SectionMesAvis formats={formats} />
      <SectionCanalAvis formats={formats} />
      <FiltresAlertes filtres={filtres} sites={donnees?.sites ?? []} formats={formats} onChanger={(suivants) => { naviguer(suivants, 1); }} />
      {alertes.isPending && <p role="status">{t("commun.chargement")}</p>}
      {alertes.isError && <AlerteErreur erreur={alertes.error} />}
      {accuse.isError && <AlerteErreur erreur={accuse.error} />}
      {donnees !== undefined && (
        <>
          <Indisponibles sources={donnees.indisponibles} formats={formats} />
          <p role="status" aria-live="polite">{t("pilotage.alertes.total", { count: donnees.total })}</p>
          {donnees.alertes.length > 0 && (
            <>
              <TableauAlertes alertes={donnees.alertes} formats={formats} enCours={accuse.isPending}
                onVue={(alerte) => { accuse.mutate({ cle: alerte.cle, siteId: alerte.siteId, etat: "VUE", motif: "" }); }}
                onTraiter={setATraiter} />
              <Pagination page={donnees.page} totalPages={donnees.totalPages} onChanger={(suivante) => { naviguer(filtres, suivante); }} />
            </>
          )}
        </>
      )}
      {aTraiter !== null && <ModaleTraiterAlerte alerte={aTraiter} formats={formats} onFermer={() => { setATraiter(null); }} />}
    </main>
  );
}
