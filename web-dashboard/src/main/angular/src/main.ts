import { provideZonelessChangeDetection } from '@angular/core';
import { provideHttpClient, withXhr } from '@angular/common/http';
import { bootstrapApplication } from '@angular/platform-browser';
import { PreloadAllModules, provideRouter, withPreloading } from '@angular/router';
import { AppComponent } from './app/app.component';
import { routes } from './app/app.routes';

// Sem zone.js: todo o estado vive em signals, e o Angular só redesenha quando um signal muda ou chega um evento.
// O HttpClient fala só com o próprio backend; o suporte a JSONP (script de outra origem) fica desligado.
bootstrapApplication(AppComponent, {
  providers: [
    provideZonelessChangeDetection(),
    provideRouter(routes, withPreloading(PreloadAllModules)),
    provideHttpClient(withXhr()),
  ],
}).catch((err) => console.error(err));
