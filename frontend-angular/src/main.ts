import { bootstrapApplication } from '@angular/platform-browser';
import { provideHttpClient, HttpClient, HttpHeaders } from '@angular/common/http';
import { Component, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { CommonModule } from '@angular/common';
import Keycloak from 'keycloak-js';
import { firstValueFrom } from 'rxjs';

const keycloak = new Keycloak({
  url: 'http://localhost:8080',
  realm: 'ebank',
  clientId: 'ebank-angular'
});
const API = 'http://localhost:8880';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <main class="shell">
      <header class="topbar">
        <div><span class="eyebrow">E-BANK · SPRING CLOUD · KAFKA · MCP</span><h1>Gestion des crédits</h1>
          <p>Portail sécurisé des clients et des conseillers.</p></div>
        @if (authenticated) {
          <div class="profile"><span>{{username}}</span><button class="secondary" (click)="logout()">Déconnexion</button></div>
        } @else { <button (click)="login()">Se connecter</button> }
      </header>

      @if (authenticated) {
        @if (isClient) {
          <section class="panel">
            <div class="section-title"><h2>Associer Telegram</h2><button class="secondary" (click)="generateTelegramCode()">Générer un code</button></div>
            @if (telegramCode) { <p class="success">Dans Telegram, envoyez <strong>/link {{telegramCode}}</strong> au bot dans les 10 minutes.</p> }
            <p class="muted">Le code est à usage unique et lie votre compte Telegram à votre identité E-Bank.</p>
          </section>
          <section class="panel">
            <h2>Nouvelle demande de crédit</h2>
            <form (ngSubmit)="submitCredit()">
              <label>Montant (MAD)<input type="number" name="amount" [(ngModel)]="amount" min="100" step="0.01" required></label>
              <label>Durée (mois)<input type="number" name="duration" [(ngModel)]="duration" min="1" max="360" required></label>
              <button type="submit" [disabled]="busy">Confirmer le dépôt</button>
            </form>
            @if (createdReference) { <p class="success">Demande enregistrée : <strong>{{createdReference}}</strong></p> }
          </section>
          <section class="panel">
            <div class="section-title"><h2>Mes demandes</h2><button class="secondary" (click)="loadMine()">Actualiser</button></div>
            @for (item of credits; track item.reference) {
              <article class="credit">
                <div><strong>{{item.reference}}</strong><span>{{item.amount}} MAD · {{item.durationMonths}} mois</span></div>
                <span class="status" [class.accepted]="item.status==='ACCEPTED'" [class.rejected]="item.status==='REJECTED'">{{item.status}}</span>
                @if (item.decisionReason) { <p>Motif : {{item.decisionReason}}</p> }
              </article>
            } @empty { <p class="muted">Aucune demande pour le moment.</p> }
          </section>
          <section class="panel">
            <div class="section-title"><h2>Notifications</h2><button class="secondary" (click)="loadNotifications()">Actualiser</button></div>
            @for (n of notifications; track n.eventId) { <article class="notice">{{n.message}} <small>{{n.createdAt}}</small></article> }
            @empty { <p class="muted">Aucune notification reçue.</p> }
          </section>
        }

        @if (isAdvisor) {
          <section class="panel">
            <h2>Tableau de bord conseiller</h2>
            <div class="stats">
              <div><strong>{{dashboard.pending}}</strong><span>En attente</span></div>
              <div><strong>{{dashboard.accepted}}</strong><span>Acceptées</span></div>
              <div><strong>{{dashboard.rejected}}</strong><span>Refusées</span></div>
              <div><strong>{{dashboard.averageDecisionHours | number:'1.1-2'}} h</strong><span>Délai moyen</span></div>
            </div>
            <div class="filters">
              <label>Du<input type="datetime-local" [(ngModel)]="from"></label>
              <label>Au<input type="datetime-local" [(ngModel)]="to"></label>
              <button (click)="loadAdvisor()">Filtrer</button>
            </div>
          </section>
          <section class="panel">
            <div class="section-title"><h2>Demandes à traiter</h2><button class="secondary" (click)="loadAdvisor()">Actualiser</button></div>
            @for (item of credits; track item.reference) {
              <article class="credit advisor">
                <div><strong>{{item.reference}}</strong><span>{{item.ownerSubject}}</span><span>{{item.amount}} MAD · {{item.durationMonths}} mois · {{item.channel}}</span></div>
                <span class="status">{{item.status}}</span>
                @if (item.status === 'PENDING') {
                  <div class="decision">
                    <input [(ngModel)]="reasons[item.reference]" [name]="'reason-'+item.reference" placeholder="Motif obligatoire">
                    <button (click)="decide(item.reference,'ACCEPT')">Accepter</button>
                    <button class="danger" (click)="decide(item.reference,'REJECT')">Refuser</button>
                  </div>
                } @else { <p>Motif : {{item.decisionReason}}</p> }
              </article>
            } @empty { <p class="muted">Aucune demande sur cette période.</p> }
          </section>
        }
      } @else {
        <section class="welcome"><h2>Bienvenue sur E-Bank</h2><p>Connectez-vous avec Keycloak pour déposer ou traiter des demandes de crédit.</p><button (click)="login()">Connexion sécurisée</button></section>
      }
      @if (error) { <p class="error">{{error}}</p> }
      <footer>Projet pédagogique · Angular 19 · Spring Boot 3.4 · Keycloak</footer>
    </main>
  `,
  styles: [`
    :host{display:block;min-height:100vh;background:#f3f6fb;color:#182338;font-family:Inter,Arial,sans-serif}
    *{box-sizing:border-box} .shell{max-width:1100px;margin:auto;padding:32px 22px}
    .topbar,.section-title,.profile{display:flex;align-items:center;justify-content:space-between;gap:18px}
    .topbar{margin-bottom:28px}h1{font-size:32px;margin:7px 0}h2{font-size:20px;margin:0 0 18px}
    p{color:#64748b}.eyebrow{font-size:11px;letter-spacing:2px;color:#2563eb;font-weight:800}
    .panel,.welcome{background:white;border:1px solid #e3eaf3;border-radius:16px;padding:22px;margin:16px 0;box-shadow:0 8px 24px #1e3a5f0a}
    form,.filters{display:flex;align-items:end;gap:16px;flex-wrap:wrap}label{display:grid;gap:7px;font-size:13px;font-weight:650;color:#475569}
    input{border:1px solid #cbd5e1;border-radius:9px;padding:11px 12px;font:inherit;min-width:190px}
    button{border:0;border-radius:9px;background:#1d4ed8;color:white;padding:11px 16px;font-weight:700;cursor:pointer}
    button:disabled{opacity:.5}.secondary{background:#eaf0fb;color:#1e40af}.danger{background:#b91c1c}
    .credit{border-top:1px solid #e8edf4;padding:15px 0;display:flex;align-items:center;justify-content:space-between;gap:15px;flex-wrap:wrap}
    .credit div:first-child{display:grid;gap:5px}.credit span{color:#64748b;font-size:13px}
    .status{border-radius:20px;padding:6px 10px;background:#fef3c7;color:#92400e!important;font-weight:700}
    .status.accepted{background:#dcfce7;color:#166534!important}.status.rejected{background:#fee2e2;color:#991b1b!important}
    .success{color:#15803d}.error{background:#fee2e2;color:#991b1b;padding:12px;border-radius:9px}
    .stats{display:grid;grid-template-columns:repeat(4,1fr);gap:12px}.stats div{background:#f5f8ff;border-radius:12px;padding:16px;display:grid;gap:8px}
    .stats strong{font-size:26px;color:#1d4ed8}.stats span,.muted,small{color:#64748b;font-size:13px}
    .filters{margin-top:18px}.decision{display:flex;gap:8px;flex-wrap:wrap}.decision input{min-width:220px}
    .notice{padding:12px;border-bottom:1px solid #edf1f6}.notice small{display:block;margin-top:5px}
    .welcome{text-align:center;padding:65px 20px}footer{text-align:center;color:#94a3b8;font-size:12px;margin-top:32px}
    @media(max-width:700px){.stats{grid-template-columns:repeat(2,1fr)}.topbar{align-items:flex-start;flex-direction:column}}
  `]
})
class AppComponent {
  private http = inject(HttpClient);
  authenticated = false;
  username = '';
  isClient = false;
  isAdvisor = false;
  busy = false;
  error = '';
  amount = 10000;
  duration = 24;
  createdReference = '';
  telegramCode = '';
  credits: any[] = [];
  notifications: any[] = [];
  dashboard: any = {pending:0,accepted:0,rejected:0,averageDecisionHours:0};
  reasons: Record<string,string> = {};
  from = '';
  to = '';

  async init() {
    try {
      this.authenticated = await keycloak.init({onLoad:'check-sso', pkceMethod:'S256', checkLoginIframe:false});
      if (this.authenticated) {
        const parsed: any = keycloak.tokenParsed || {};
        this.username = parsed['preferred_username'] || 'Utilisateur';
        const roles: string[] = parsed['realm_access']?.['roles'] || [];
        this.isClient = roles.includes('CLIENT');
        this.isAdvisor = roles.includes('CONSEILLER');
        if (this.isClient) { await this.loadMine(); await this.loadNotifications(); }
        if (this.isAdvisor) await this.loadAdvisor();
      }
    } catch { this.error = 'Keycloak est indisponible. Vérifiez le conteneur et le realm ebank.'; }
  }
  login() { keycloak.login(); }
  logout() { keycloak.logout({redirectUri: window.location.origin}); }
  private headers() { return new HttpHeaders({Authorization: 'Bearer ' + (keycloak.token || '')}); }
  private async request<T>(method:'get'|'post', url:string, body?:any):Promise<T> {
    await keycloak.updateToken(30);
    return await firstValueFrom(method==='get'
      ? this.http.get<T>(API+url,{headers:this.headers()})
      : this.http.post<T>(API+url,body,{headers:this.headers()}));
  }
  async generateTelegramCode() {
    this.error=''; this.telegramCode='';
    try { const result:any=await this.request('post','/credit-service/api/credits/telegram/link-code',{}); this.telegramCode=result.code; }
    catch(e:any) { this.error=e?.error?.message || 'Impossible de générer le code Telegram.'; }
  }
  async submitCredit() {
    this.busy=true; this.error=''; this.createdReference='';
    try {
      const result:any=await this.request('post','/credit-service/api/credits',{amount:this.amount,durationMonths:this.duration});
      this.createdReference=result.reference; await this.loadMine();
    } catch(e:any) { this.error=e?.error?.message || 'Le dépôt a échoué. Vérifiez les services et votre rôle CLIENT.'; }
    finally { this.busy=false; }
  }
  async loadMine() {
    try { this.credits=await this.request<any[]>('get','/credit-service/api/credits/mine'); }
    catch(e:any) { this.error=e?.error?.message || 'Impossible de charger vos demandes.'; }
  }
  async loadNotifications() {
    try { this.notifications=await this.request<any[]>('get','/notification-service/api/notifications/mine'); }
    catch(e:any) { this.error=e?.error?.message || 'Impossible de charger les notifications.'; }
  }
  async loadAdvisor() {
    try {
      const params=new URLSearchParams();
      if(this.from) params.set('from',new Date(this.from).toISOString());
      if(this.to) params.set('to',new Date(this.to).toISOString());
      const query=params.toString()?'?'+params.toString():'';
      this.credits=await this.request<any[]>('get','/credit-service/api/credits'+query);
      this.dashboard=await this.request<any>('get','/credit-service/api/credits/dashboard'+query);
    } catch(e:any) { this.error=e?.error?.message || 'Accès conseiller indisponible.'; }
  }
  async decide(reference:string,decision:'ACCEPT'|'REJECT') {
    const reason=(this.reasons[reference]||'').trim();
    if(!reason){this.error='Le motif est obligatoire.';return;}
    try {
      await this.request('post',`/credit-service/api/credits/${encodeURIComponent(reference)}/decision`,{decision,reason});
      this.error=''; await this.loadAdvisor();
    } catch(e:any) { this.error=e?.error?.message || 'La décision a échoué.'; }
  }
}
bootstrapApplication(AppComponent,{providers:[provideHttpClient()]})
  .then(ref => ref.instance.init())
  .catch(error => console.error(error));
