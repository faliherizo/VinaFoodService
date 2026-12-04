import { useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useDefinirConversions } from "../../application/cas-utilisation/useCatalogue";
import type { Denree, References } from "../../domaine/modele/Denree";
import { libelleReference } from "../../domaine/regle/references";
import { AlerteEcriture } from "../composant/AlerteEcriture";
import { ErreurDeGroupe } from "../composant/ErreurDeGroupe";
import { LigneConversion } from "../composant/LigneConversion";

interface Proprietes {
  readonly denree: Denree;
  readonly references: References;
  readonly onFermer: () => void;
}

interface Ligne {
  readonly cle: number;
  readonly uniteId: string;
  readonly facteur: string;
}

/**
 * Conversions d'unités d'une denrée (VF-02, ADR 0103) : « 1 unité = facteur × unité principale ». La liste saisie remplace la
 * liste enregistrée, sur la version lue ; une ligne s'ajoute ou se retire avant l'enregistrement.
 */
export function ModaleConversions({ denree, references, onFermer }: Proprietes) {
  const { t, i18n } = useTranslation();
  const definition = useDefinirConversions(denree.id);
  const [lignes, setLignes] = useState<readonly Ligne[]>(denree.conversions
    .map((conversion, rang) => ({ cle: rang, uniteId: conversion.uniteId, facteur: String(conversion.facteur) })));
  const [prochaine, setProchaine] = useState(denree.conversions.length);
  const principale = libelleReference(references.unites, denree.unitePrincipaleId, i18n.language);
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    definition.mutate({ version: denree.version, saisie: lignes.map((ligne) => ({ uniteId: valeurDuChamp(donnees, `uniteId:${String(ligne.cle)}`),
      facteur: valeurDuChamp(donnees, `facteur:${String(ligne.cle)}`) })) }, { onSuccess: onFermer });
  };
  const ajouter = () => {
    setLignes([...lignes, { cle: prochaine, uniteId: "", facteur: "" }]);
    setProchaine(prochaine + 1);
  };
  return (
    <ModaleDialogue titre={t("catalogue.conversions.modifier", { nom: denree.nom })} onFermer={onFermer}>
      {definition.isError && <AlerteEcriture erreur={definition.error} denreeId={denree.id} onRechargee={definition.reset} />}
      <p>{t("catalogue.conversions.explication", { principale })}</p>
      <form onSubmit={soumettre} noValidate>
        <ErreurDeGroupe erreur={definition.error} champ="conversions" />
        {lignes.length === 0 && <p>{t("catalogue.conversions.aucune")}</p>}
        {lignes.map((ligne, rang) => (
          <LigneConversion key={ligne.cle} rang={rang + 1} cle={ligne.cle} saisie={ligne} unites={references.unites} principale={principale}
            onRetirer={() => setLignes(lignes.filter((autre) => autre.cle !== ligne.cle))} />
        ))}
        <div className="actions">
          <button type="button" onClick={ajouter}>{t("catalogue.conversions.ajouter")}</button>
          <button type="submit" disabled={definition.isPending}>{t("catalogue.conversions.enregistrer")}</button>
        </div>
      </form>
    </ModaleDialogue>
  );
}
