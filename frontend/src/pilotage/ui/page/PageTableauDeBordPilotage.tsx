import { useId } from "react";
import { useTranslation } from "react-i18next";
import { useSearchParams } from "react-router";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { RangeeIndicateurs } from "../../../commun/ui/composant/Indicateurs";
import { useTableauDeBord } from "../../application/cas-utilisation/usePilotage";
import type { ChoixTableau, ProfilTableau, TableauDeBordPilotage } from "../../domaine/modele/TableauDeBord";
import { choixDemande, periodiciteDuProfil, versAdresse } from "../../domaine/regle/tableauDeBord";
import { CarteAlertes } from "../composant/CarteAlertes";
import { CarteIndicateur } from "../composant/CarteIndicateur";
import { OngletsProfils } from "../composant/OngletsProfils";
import { useFormatsRapport } from "../composant/useFormatsRapport";
import { formatsTableau, type FormatsTableau } from "../composant/useFormatsTableau";
import { VentilationSites } from "../composant/VentilationSites";

interface ProprietesPanneau {
  readonly tableau: TableauDeBordPilotage;
  readonly profil: ProfilTableau;
  readonly formats: FormatsTableau;
  readonly onSite: (siteId: string | null) => void;
}

/** Site du terrain (un à la fois) ou restriction facultative d'un profil de portée ; aucun choix pour la vue consolidée. */
function ChoixSite({ tableau, profil, formats, onSite }: ProprietesPanneau) {
  const { t } = formats.rapport;
  const id = useId();
  if (profil === "ORGANISATION" || tableau.sites.length === 0) return null;
  return (
    <div className="champ choix-site-tableau">
      <label htmlFor={id}>{t("pilotage.tableauDeBord.site")}</label>
      <select id={id} value={tableau.siteId ?? ""} onChange={(evenement) => { onSite(evenement.target.value === "" ? null : evenement.target.value); }}>
        {profil !== "TERRAIN" && <option value="">{t("pilotage.tableauDeBord.tousLesSites")}</option>}
        {tableau.sites.map((site) => <option key={site.id} value={site.id}>{site.nom}</option>)}
      </select>
    </div>
  );
}

/** Contenu du profil affiché : choix du site, cartes d'indicateurs, ventilation par site. */
function Panneau({ tableau, profil, formats, onSite }: ProprietesPanneau) {
  const { t } = formats.rapport;
  return (
    <>
      <p className="periode-tableau">
        {t("pilotage.tableauDeBord.periodeProfil", { periode: formats.rapport.periode(periodiciteDuProfil(profil), tableau.periode),
          count: tableau.siteId === null ? tableau.sites.length : 1 })}
      </p>
      <ChoixSite tableau={tableau} profil={profil} formats={formats} onSite={onSite} />
      {tableau.indicateurs.length === 0 ? <p role="status">{t("pilotage.tableauDeBord.aucunIndicateurDuSite")}</p> : (
        <RangeeIndicateurs libelle={t("application.tableau.indicateurs")}>
          {tableau.indicateurs.map((indicateur) => (
            <CarteIndicateur key={indicateur.code} indicateur={indicateur} profil={profil} formats={formats} />
          ))}
        </RangeeIndicateurs>
      )}
      <VentilationSites tableau={tableau} profil={profil} formats={formats} />
    </>
  );
}

/** Profil de composition du tenant retenu pour la personne (VF-52) ; rien sous la composition du tenant. */
function NomComposition({ tableau }: { readonly tableau: TableauDeBordPilotage | undefined }) {
  const { t } = useTranslation();
  if (tableau?.composition == null) return null;
  return <p className="composition-tableau">{t("pilotage.tableauDeBord.composition", { nom: tableau.composition })}</p>;
}

/**
 * Tableau de bord par profil (VF-25 ; EF-60, maquette 01) : profils offerts par la portée en onglets (terrain, gestionnaire,
 * direction, organisation), indicateurs retenus par l'organisation et permis à l'utilisateur, chacun avec sa période ; un
 * indicateur indisponible est annoncé sans éteindre les autres. Le profil et le site vivent dans l'adresse.
 */
export function PageTableauDeBordPilotage() {
  const rapport = useFormatsRapport();
  const { i18n } = useTranslation();
  const formats = formatsTableau(rapport, i18n.language);
  const { t } = rapport;
  const [adresse, setAdresse] = useSearchParams();
  const choix = choixDemande((nom) => adresse.get(nom));
  const tableau = useTableauDeBord(choix);
  const choisir = (suivant: ChoixTableau) => { setAdresse(new URLSearchParams(versAdresse(suivant))); };
  const donnees = tableau.data;
  const profil = donnees?.profil ?? null;
  return (
    <main aria-busy={tableau.isPending || tableau.isPlaceholderData}>
      <h1>{t("application.tableauDeBord")}</h1>
      <p>{t("pilotage.tableauDeBord.explication")}</p>
      <NomComposition tableau={donnees} />
      {tableau.isPending && <p role="status">{t("commun.chargement")}</p>}
      {tableau.isError && <AlerteErreur erreur={tableau.error} />}
      {donnees?.profil === null && <p role="status">{t("pilotage.tableauDeBord.aucunIndicateur")}</p>}
      <CarteAlertes />
      {donnees !== undefined && profil !== null && (
        <OngletsProfils profils={donnees.profils} actif={profil} formats={rapport}
          onChoisir={(suivant) => { choisir({ profil: suivant, siteId: null }); }}>
          <Panneau tableau={donnees} profil={profil} formats={formats} onSite={(siteId) => { choisir({ profil, siteId }); }} />
        </OngletsProfils>
      )}
    </main>
  );
}
