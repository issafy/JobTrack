import { inject, Injectable, signal } from '@angular/core';
import { Observable, of } from 'rxjs';
import { DEMO_ENTRETIENS } from '../demo-data';
import { Entretien } from '../models';
import { CandidatureService } from './candidature.service';

export type EntretienSaisie = Omit<Entretien, 'id'>;

/** API : GET/POST /api/entretiens, PUT/DELETE /api/entretiens/{id} */
@Injectable({ providedIn: 'root' })
export class EntretienService {
  private readonly candidatureService = inject(CandidatureService);

  readonly entretiens = signal<Entretien[]>(structuredClone(DEMO_ENTRETIENS));
  private nextId = 100;

  deCandidature(candidatureId: number): Entretien[] {
    return this.entretiens()
      .filter((e) => e.candidatureId === candidatureId)
      .sort((a, b) => b.dateHeure.localeCompare(a.dateHeure));
  }

  /** Ajouter un entretien fait passer une candidature « envoyé » à « entretien ». */
  creer(data: EntretienSaisie): Observable<Entretien> {
    const e: Entretien = { ...data, id: this.nextId++ };
    this.entretiens.update((list) => [...list, e]);
    const c = this.candidatureService.parId(data.candidatureId);
    if (c?.statut === 'ENVOYE') {
      this.candidatureService.changerStatut(c.id, 'ENTRETIEN').subscribe();
    }
    return of(e);
  }

  modifier(id: number, data: EntretienSaisie): Observable<Entretien> {
    const e: Entretien = { ...data, id };
    this.entretiens.update((list) => list.map((x) => (x.id === id ? e : x)));
    return of(e);
  }

  supprimer(id: number): Observable<void> {
    this.entretiens.update((list) => list.filter((e) => e.id !== id));
    return of(undefined);
  }
}
