import { useEffect, useRef, useState, type ReactNode, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useSites } from "../../application/cas-utilisation/useContingents";
import { useParametresPopularite, usePopularite } from "../../application/cas-utilisation/usePopularite";
import { useTypesPrevision } from "../../application/cas-utilisation/usePrevisionPresences";
import type { Site } from "../../domaine/modele/Contingent";
import type { DemandePopularite, PopulariteSite } from "../../domaine/modele/Popularite";
import type { TypePrevision } from "../../domaine/modele/Prevision";
import { cleConfiguration, libelleConfiguration } from "../../domaine/regle/popularite";
import { jourCivil, libelleType } from "../../domaine/regle/prevision";
import { CartePopularite } from "../composant/CartePopularite";
import { ModaleParametresPopularite } from "../modale/ModaleParametresPopularite";

interface Droits {
  /** `prevision.parametrer` : remplacement des paramètres de la popularité proposé (le serveur refuse de toute façon). */
  readonly peutParametrer: boolean;
  /** Propositions de changement des cycles (VF-19), offertes par le module menu et composées par l'application ; absentes sans `menu.lire`. */
  readonly propositions?: ReactNode;
  /** Simulation de scénarios (VF-20), offerte par le module menu et composée par l'application ; absente sans `menu.lire`. */
  readonly simulation?: ReactNode;
}

function ModaleParametresCourante({ onFermer }: { readonly onFermer: () => void }) {
  const { t } = useTranslation();
  const parametres = useParametresPopularite();
  if (parametres.isSuccess) return <ModaleParametresPopularite parametres={parametres.data} onFermer={onFermer} />;
  return (
    <ModaleDialogue titre={t("recommandations.parametres.titre")} onFermer={onFermer}>
      {parametres.isError ? <AlerteErreur erreur={parametres.error} /> : <p role="status">{t("commun.chargement")}</p>}
    </ModaleDialogue>
  );
}

interface ProprietesFiltres {
  readonly demande: DemandePopularite;
  readonly sites: readonly Site[];
  readonly repas: readonly TypePrevision[];
  readonly reponse: PopulariteSite | undefined;
  readonly onAfficher: (demande: DemandePopularite) => void;
}

/**
 * Site, repas, jour de référence et choix offerts ensemble (configurations observées du repas affiché) ; changer de site ou de
 * repas revient à la configuration la plus observée.
 */
function FiltresPopularite({ demande, sites, repas, reponse, onAfficher }: ProprietesFiltres) {
  const { t, i18n } = useTranslation();
  const afficher = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    const siteId = valeurDuChamp(donnees, "siteId");
    const typeRepasId = valeurDuChamp(donnees, "typeRepasId");
    const configuration = valeurDuChamp(donnees, "configuration");
    const memeRepas = siteId === demande.siteId && typeRepasId === demande.typeRepasId;
    onAfficher({ siteId, typeRepasId, jour: valeurDuChamp(donnees, "jour"),
      typesPlat: memeRepas && configuration !== "" ? configuration.split(",") : [] });
  };
  const optionsSites = sites.filter((site) => site.estActif).map((site) => ({ valeur: site.id, libelle: `${site.code} — ${site.nom}` }));
  const optionsRepas = repas.filter((type) => type.estEnVigueur)
    .map((type) => ({ valeur: type.id, libelle: libelleType(repas, type.id, i18n.language) }));
  const typesPlat = reponse?.typesPlat ?? [];
  const configurations = (reponse?.configurations ?? []).map((configuration) => ({ valeur: cleConfiguration(configuration.typesPlat),
    libelle: t("recommandations.configurationOption", { types: libelleConfiguration(configuration.typesPlat, typesPlat, i18n.language),
      count: configuration.observations }) }));
  return (
    <form onSubmit={afficher} noValidate aria-label={t("recommandations.filtres")} className="filtres">
      <ChampSelection key={`site-${String(optionsSites.length)}`} libelle={t("recommandations.site")} nom="siteId" options={optionsSites}
        optionVide={t("recommandations.choisirSite")} valeurInitiale={demande.siteId} erreur={null} />
      <ChampSelection key={`repas-${String(optionsRepas.length)}`} libelle={t("recommandations.repas")} nom="typeRepasId"
        options={optionsRepas} optionVide={t("recommandations.choisirRepas")} valeurInitiale={demande.typeRepasId} erreur={null} />
      <ChampFormulaire libelle={t("recommandations.jour")} aide={t("recommandations.aideJour")} nom="jour" type="date"
        valeurInitiale={demande.jour} erreur={null} />
      <ChampSelection key={`configuration-${configurations.map((option) => option.valeur).join("|")}`}
        libelle={t("recommandations.configuration")} aide={t("recommandations.aideConfiguration")} nom="configuration"
        options={configurations} optionVide={t("recommandations.configurationLaPlusObservee")}
        valeurInitiale={cleConfiguration(demande.typesPlat)} erreur={null} />
      <button type="submit">{t("recommandations.afficher")}</button>
    </form>
  );
}

interface ProprietesResultat {
  readonly demande: DemandePopularite;
  readonly repas: readonly TypePrevision[];
  readonly resultat: ReturnType<typeof usePopularite>;
}

/** États : rien de choisi, chargement, erreur annoncée (site introuvable compris), carte de la popularité. */
function ResultatPopularite({ demande, repas, resultat }: ProprietesResultat) {
  const { t, i18n } = useTranslation();
  if (demande.siteId === "" || demande.typeRepasId === "") return <p>{t("recommandations.choisir")}</p>;
  if (resultat.isPending) return <p role="status">{t("commun.chargement")}</p>;
  if (resultat.isError) return <AlerteErreur erreur={resultat.error} />;
  return <CartePopularite reponse={resultat.data} titreRepas={libelleType(repas, demande.typeRepasId, i18n.language)} />;
}

/** Ramène le focus sur la commande qui a ouvert la modale, une fois celle-ci fermée (WCAG 2.4.3). */
function useRetourFocus(ouverte: boolean): (commande: HTMLElement) => void {
  const origine = useRef<HTMLElement | null>(null);
  useEffect(() => {
    if (!ouverte) origine.current?.focus();
  }, [ouverte]);
  return (commande) => {
    origine.current = commande;
  };
}

/**
 * Recommandations (maquette 10) : les propositions de changement des cycles (VF-19), la simulation de scénarios (VF-20, EF-28), puis
 * la carte « Popularité relative » (VF-17, EF-23, ADR 0104).
 */
export function PageRecommandations(droits: Droits) {
  const { t } = useTranslation();
  const [demande, setDemande] = useState<DemandePopularite>(() => ({ siteId: "", typeRepasId: "", jour: jourCivil(new Date()),
    typesPlat: [] }));
  const [parametres, setParametres] = useState(false);
  const retenirOrigine = useRetourFocus(parametres);
  const sites = useSites().data ?? [];
  const repas = useTypesPrevision().data?.repas ?? [];
  const resultat = usePopularite(demande);
  return (
    <main>
      <h1>{t("recommandations.titre")}</h1>
      <p>{t("recommandations.explication")}</p>
      {droits.propositions}
      {droits.simulation}
      <FiltresPopularite demande={demande} sites={sites} repas={repas} reponse={resultat.data} onAfficher={setDemande} />
      {droits.peutParametrer && (
        <div className="actions">
          <button type="button" onClick={(evenement) => { retenirOrigine(evenement.currentTarget); setParametres(true); }}>{t("recommandations.parametresCommande")}</button>
        </div>
      )}
      <ResultatPopularite demande={demande} repas={repas} resultat={resultat} />
      {parametres && <ModaleParametresCourante onFermer={() => setParametres(false)} />}
    </main>
  );
}
