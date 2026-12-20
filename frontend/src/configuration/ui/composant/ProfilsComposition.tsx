import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useRetirerProfil } from "../../application/cas-utilisation/useConfiguration";
import type { ProfilComposition, TableauDeBord } from "../../domaine/modele/Session";

interface Proprietes {
  readonly tableau: TableauDeBord;
  /** Ouvre l'édition d'un profil ; nul : un nouveau profil. */
  readonly onEditer: (profil: ProfilComposition | null) => void;
}

/**
 * Profils de composition du tenant (VF-52, ADR 0180), par priorité : chacun nomme ses rôles et ses indicateurs. Une personne sans
 * profil garde la composition ci-dessus.
 */
export function ProfilsComposition({ tableau, onEditer }: Proprietes) {
  const { t } = useTranslation();
  const retrait = useRetirerProfil();
  const nomDuRole = (id: string) => tableau.roles.find((role) => role.id === id)?.nom ?? t("configuration.profil.roleInconnu");
  return (
    <section aria-labelledby="titre-profils">
      <h2 id="titre-profils">{t("configuration.profil.titre")}</h2>
      <p>{t("configuration.profil.explication")}</p>
      {retrait.isError && <AlerteErreur erreur={retrait.error} />}
      {tableau.profils.length === 0 ? <p>{t("configuration.profil.aucun")}</p> : (
        <ul className="liste-profils">
          {tableau.profils.map((profil) => (
            <li key={profil.id}>
              <h3>{t("configuration.profil.entete", { nom: profil.nom, priorite: profil.priorite })}</h3>
              <p>{t("configuration.profil.rolesRattaches", { roles: profil.roles.length === 0 ? t("configuration.profil.aucunRole")
                : profil.roles.map(nomDuRole).join(", ") })}</p>
              <p>{t("configuration.profil.indicateursRetenus", {
                indicateurs: profil.indicateurs.map((code) => t(`configuration.indicateur.${code}`)).join(", ") })}</p>
              <div className="actions">
                <button type="button" onClick={() => { onEditer(profil); }}>
                  {t("configuration.profil.modifier", { nom: profil.nom })}
                </button>
                <button type="button" disabled={retrait.isPending} onClick={() => { retrait.mutate(profil.id); }}>
                  {t("configuration.profil.retirer", { nom: profil.nom })}
                </button>
              </div>
            </li>
          ))}
        </ul>
      )}
      <button type="button" className="principal" onClick={() => { onEditer(null); }}>{t("configuration.profil.nouveau")}</button>
    </section>
  );
}
