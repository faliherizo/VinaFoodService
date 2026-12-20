import { useId, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { useEnregistrerProfil } from "../../application/cas-utilisation/useConfiguration";
import { ChoixIndicateursOrdonnes } from "../composant/ChoixIndicateursOrdonnes";
import type { ContenuProfil, ProfilComposition, TableauDeBord } from "../../domaine/modele/Session";

interface Proprietes {
  readonly tableau: TableauDeBord;
  /** Profil modifié ; nul : un nouveau profil. */
  readonly profil: ProfilComposition | null;
  readonly onFermer: () => void;
}

/** Codes d'erreur d'un groupe de cases : le groupe lui-même et chacun de ses éléments (« roles[2] »). */
function codesDuGroupe(erreur: unknown, nom: string): readonly string[] {
  if (!(erreur instanceof ErreurApi)) return [];
  return erreur.erreurs.filter((e) => e.champ === nom || e.champ.startsWith(`${nom}[`)).map((e) => e.code);
}

function contenu(donnees: FormData): ContenuProfil {
  const priorite = valeurDuChamp(donnees, "priorite").trim();
  return { nom: valeurDuChamp(donnees, "nom"), priorite: priorite === "" ? null : Number(priorite),
    roles: donnees.getAll("roles").map(String), indicateurs: donnees.getAll("indicateurs").map(String) };
}

interface ProprietesGroupe {
  readonly nom: string;
  readonly legende: string;
  readonly options: readonly { readonly valeur: string; readonly libelle: string }[];
  readonly coches: readonly string[];
  readonly erreur: unknown;
}

/** Groupe de cases à cocher ; ses erreurs sont dites sous la légende et reliées à chaque case (WCAG 3.3.1). */
function GroupeCases({ nom, legende, options, coches, erreur }: ProprietesGroupe) {
  const { t } = useTranslation();
  const id = useId();
  const codes = codesDuGroupe(erreur, nom);
  return (
    <fieldset className="champ-formulaire">
      <legend>{legende}</legend>
      {codes.map((code) => <p key={code} id={`${id}-${code}`} className="erreur-champ">{t(`commun.erreur.${code}`)}</p>)}
      {options.map((option) => (
        <label key={option.valeur} className="case">
          <input type="checkbox" name={nom} value={option.valeur} defaultChecked={coches.includes(option.valeur)}
            aria-invalid={codes.length > 0} aria-describedby={codes.length > 0 ? codes.map((code) => `${id}-${code}`).join(" ") : undefined} />
          {option.libelle}
        </label>
      ))}
    </fieldset>
  );
}

/**
 * Profil de composition (VF-52, ADR 0180) : nom, priorité (1 la plus forte, retenue quand une personne relève de plusieurs
 * profils), rôles rattachés et indicateurs dans l'ordre choisi (monter, descendre : VF-56) ; une modification porte la version lue.
 */
export function ModaleProfil({ tableau, profil, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const enregistrement = useEnregistrerProfil();
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    enregistrement.mutate({ profil: profil === null ? null : { id: profil.id, version: profil.version },
      contenu: contenu(new FormData(evenement.currentTarget)) }, { onSuccess: onFermer });
  };
  return (
    <ModaleDialogue titre={profil === null ? t("configuration.profil.nouveau") : t("configuration.profil.modifier", { nom: profil.nom })}
      onFermer={onFermer}>
      {enregistrement.isError && <AlerteErreur erreur={enregistrement.error} />}
      <form onSubmit={soumettre} noValidate>
        <ChampFormulaire libelle={t("configuration.profil.nom")} nom="nom" erreur={enregistrement.error} valeurInitiale={profil?.nom ?? ""} />
        <ChampFormulaire libelle={t("configuration.profil.priorite")} nom="priorite" type="number" erreur={enregistrement.error}
          aide={t("configuration.profil.aidePriorite")} valeurInitiale={profil === null ? "" : String(profil.priorite)} />
        <GroupeCases nom="roles" legende={t("configuration.profil.roles")} erreur={enregistrement.error} coches={profil?.roles ?? []}
          options={tableau.roles.map((role) => ({ valeur: role.id, libelle: role.nom }))} />
        <ChoixIndicateursOrdonnes nom="indicateurs" disponibles={tableau.disponibles} initiaux={profil?.indicateurs ?? []}
          codes={codesDuGroupe(enregistrement.error, "indicateurs")} />
        <button type="submit" className="principal" disabled={enregistrement.isPending}>{t("configuration.profil.enregistrer")}</button>
      </form>
    </ModaleDialogue>
  );
}
