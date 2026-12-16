import { ChangeDetectionStrategy, Component } from '@angular/core';
import { RouterLink } from '@angular/router';
import { API } from '../../core/api';
import { Icon, IconName } from '../../shared/icon';
import { Logo } from '../../shared/logo';
import { StatusChip } from '../../shared/status-chip';

interface Fonctionnalite {
  titre: string;
  texte: string;
  icon: IconName;
  ton: 'bleu' | 'ambre' | 'vert';
}

/** Page publique de présentation (visiteurs non connectés). */
@Component({
  selector: 'app-accueil',
  imports: [RouterLink, Icon, Logo, StatusChip],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './accueil.html',
  styleUrl: './accueil.scss',
})
export class Accueil {
  /** Connexion / inscription : navigation complète vers l'API, qui redirige vers Keycloak. */
  readonly api = API;

  readonly problemes = [
    { titre: '« J\'ai oublié de relancer. »', texte: 'JobTrack signale chaque candidature restée « envoyée » sans réponse depuis 10 jours.' },
    { titre: '« Quel CV j\'ai envoyé déjà ? »', texte: 'Chaque candidature garde le lien vers la version exacte du CV et de la lettre utilisés.' },
    { titre: '« Où j\'en suis, au juste ? »', texte: 'Le tableau de bord montre vos envois, vos entretiens et vos taux de réussite d\'un coup d\'œil.' },
  ];

  readonly fonctionnalites: Fonctionnalite[] = [
    { titre: 'Candidatures', icon: 'send', ton: 'bleu', texte: 'Enregistrez chaque envoi, stage ou emploi, et filtrez par statut ou par entreprise.' },
    { titre: 'Entreprises et contacts', icon: 'building', ton: 'bleu', texte: 'Gardez le secteur, la ville, le site et le contact (nom, e-mail, téléphone) de chaque entreprise.' },
    { titre: 'CV et lettres', icon: 'file', ton: 'bleu', texte: 'Importez vos PDF, nommez chaque version et liez-la aux candidatures où vous l\'avez utilisée.' },
    { titre: 'Entretiens et calendrier', icon: 'calendar', ton: 'ambre', texte: 'Notez la date, l\'heure, le lieu ou le lien de visio, et retrouvez tout sur un calendrier mensuel.' },
    { titre: 'Relances', icon: 'clock', ton: 'ambre', texte: 'Les candidatures sans réponse depuis 10 jours remontent d\'elles-mêmes sur votre tableau de bord.' },
    { titre: 'Statistiques', icon: 'chart', ton: 'vert', texte: 'Total, répartition par statut, taux d\'entretien, taux d\'acceptation et envois par mois.' },
  ];

  readonly etapes = [
    { titre: 'Créez votre compte', texte: 'Un e-mail et un mot de passe suffisent.' },
    { titre: 'Ajoutez entreprises et CV', texte: 'Enregistrez les entreprises visées et importez vos CV et lettres en PDF.' },
    { titre: 'Notez chaque envoi', texte: 'Créez la candidature et liez-y le CV et la lettre envoyés.' },
    { titre: 'Suivez et ajustez', texte: 'Planifiez vos entretiens, relancez à temps et suivez vos résultats.' },
  ];

  readonly annee = new Date().getFullYear();
}
