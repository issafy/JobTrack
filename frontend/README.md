# JobTrack — frontend Angular

The screens from the mockup: landing page, login / sign-up, dashboard, applications (list and detail page), companies, CVs and letters, interview calendar.

The interface is in French. Data comes from a demo set held in memory: **no backend is needed** to try the app.

## Getting started

```bash
npm install
npm start          # http://localhost:4200
```

Any email and password will log you in (demo account).

## Structure

```
src/
  styles.scss                 colours, fonts, buttons, forms, tables (shared)
  app/
    app.routes.ts             public routes + logged-in routes (Shell)
    core/
      models.ts               the 6 entities from the spec + Role
      regles.ts               status labels, allowed transitions, 10-day follow-up, 5 MB limit
      demo-data.ts            demo data (delete once the API is connected)
      guards.ts               authGuard, roleGuard
      services/               one service per API resource (see services/README.md)
    layout/
      shell/                  logged-in layout: side menu + content
      sidebar/                side menu (filtered by role)
    shared/
      icon.ts                 inline SVG icons
      status-chip.ts          status chip
      logo.ts
    pages/
      accueil/                public landing page
      connexion/              login / sign-up tabs (?mode=inscription)
      tableau-de-bord/
      candidatures/           candidature-liste + candidature-fiche (new and edit)
      entreprises/
      documents/
      calendrier/
```

## Role-based display

- **Menu**: add `roles: ['RECRUTEUR']` to an entry in `NAV` (`layout/sidebar/sidebar.ts`).
- **Route**: `canActivate: [roleGuard], data: { roles: ['RECRUTEUR'] }`.
- **In a template**: `@if (auth.aLeRole(['ADMIN'])) { … }` after injecting `AuthService`.

This only affects what is shown on screen. Spring must check the role on every endpoint.

## Connecting the API

1. `provideHttpClient(withInterceptors([authInterceptor]))` in `app.config.ts`. The interceptor adds `Authorization: Bearer <jwt>`.
2. `AuthService`: call `POST /api/auth/login` and `/register`, then store the token and the user (including their role).
3. In each service, replace the `of(...)` with the matching `HttpClient` call (example in `core/services/README.md`).
4. `proxy.conf.json` pointing `/api` to Spring (port 8080), to avoid CORS during development.
5. Check that the status names (`ENVOYE`, `ENTRETIEN`…) and field names match the DTOs.

## Differences from the spec

- **Charts** (dashboard) and **calendar** are hand-built to match the mockup. The spec names Chart.js and FullCalendar; each component has a comment explaining where to swap them in.
- **Angular Material** isn't used: the mockup's visual style is handled in `styles.scss`.
- **CSV export** (a bonus) is done in the frontend, on the filtered list.
