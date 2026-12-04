import { useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useCreerCycle } from "../../application/cas-utilisation/useCycles";
import type { Site } from "../../domaine/modele/Cycle";
import { PropositionCalage } from "../composant/PropositionCalage";

interface Proprietes {
  readonly sites: readonly Site[];
  readonly onFermer: () => void;
}

/**
 * Création d'un cycle (VF-07b, CA-6 à CA-8) : site, nom, premier jour et durée ; la durée proposée et son explication suivent le
 * site et le premier jour choisis. L'appliquer remonte le champ durée avec cette valeur. Se ferme une fois enregistré.
 */
export function ModaleNouveauCycle({ sites, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const creation = useCreerCycle();
  const [choix, setChoix] = useState({ siteId: "", debut: "" });
  const [duree, setDuree] = useState({ valeur: "", version: 0 });
  const options = sites.filter((site) => site.estActif).map((site) => ({ valeur: site.id, libelle: `${site.code} — ${site.nom}` }));
  const suivre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    const donnees = new FormData(evenement.currentTarget);
    setChoix({ siteId: valeurDuChamp(donnees, "siteId"), debut: valeurDuChamp(donnees, "debut") });
  };
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    creation.mutate({ siteId: valeurDuChamp(donnees, "siteId"), nom: valeurDuChamp(donnees, "nom"), debut: valeurDuChamp(donnees, "debut"),
      dureeJours: valeurDuChamp(donnees, "dureeJours") }, { onSuccess: onFermer });
  };
  return (
    <ModaleDialogue titre={t("menu.creation.titre")} onFermer={onFermer}>
      {creation.isError && <AlerteErreur erreur={creation.error} />}
      <form onSubmit={soumettre} onChange={suivre} noValidate>
        <ChampSelection libelle={t("menu.creation.site")} nom="siteId" options={options} optionVide={t("menu.creation.choisirSite")}
          erreur={creation.error} />
        <ChampFormulaire libelle={t("menu.creation.nom")} aide={t("menu.creation.aideNom")} nom="nom" erreur={creation.error} />
        <ChampFormulaire libelle={t("menu.creation.debut")} nom="debut" type="date" erreur={creation.error} />
        <PropositionCalage siteId={choix.siteId} debut={choix.debut}
          onAppliquer={(proposee) => setDuree((courante) => ({ valeur: String(proposee), version: courante.version + 1 }))} />
        <ChampFormulaire key={duree.version} libelle={t("menu.creation.duree")} aide={t("menu.creation.aideDuree")} nom="dureeJours"
          type="number" valeurInitiale={duree.valeur} erreur={creation.error} />
        <button type="submit" disabled={creation.isPending}>{t("menu.creation.enregistrer")}</button>
      </form>
    </ModaleDialogue>
  );
}
