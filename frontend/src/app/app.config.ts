import { registerLocaleData } from '@angular/common';
import localeFr from '@angular/common/locales/fr';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { ApplicationConfig, inject, LOCALE_ID, provideAppInitializer, provideBrowserGlobalErrorListeners } from '@angular/core';
import { provideRouter, withComponentInputBinding, withInMemoryScrolling } from '@angular/router';
import { routes } from './app.routes';
import { authInterceptor } from './core/auth.interceptor';
import { AuthService } from './core/services/auth.service';

// Dates et nombres au format français (DatePipe, DecimalPipe, PercentPipe…)
registerLocaleData(localeFr);

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideRouter(
      routes,
      // Les paramètres de route (ex. :id) arrivent directement dans les input() des pages
      withComponentInputBinding(),
      // Les liens d'ancre de la page d'accueil (#fonctionnalites…) font défiler la page
      withInMemoryScrolling({ anchorScrolling: 'enabled', scrollPositionRestoration: 'enabled' }),
    ),
    { provide: LOCALE_ID, useValue: 'fr' },
    // Appels à l'API (adresse dans config.js : /api avec ng serve, http://localhost:8080/api en Docker) avec le jeton
    provideHttpClient(withInterceptors([authInterceptor])),
    // Après un rechargement de page : retrouver la session avant d'activer les routes protégées
    provideAppInitializer(() => inject(AuthService).restaurer()),
  ],
};
