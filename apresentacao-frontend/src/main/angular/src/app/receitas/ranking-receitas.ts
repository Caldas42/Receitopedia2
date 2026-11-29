import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, effect, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { SessaoApi } from '../contas/sessao-api';
import { ItemRanking, MinhaAvaliacao, Periodo, SocialApi } from './social-api';

@Component({
  selector: 'app-ranking-receitas',
  imports: [DatePipe, DecimalPipe, FormsModule, RouterLink],
  template: `
    <h1>Ranking de receitas</h1>
    <section class="superficie mt-3" aria-label="Receitas mais bem avaliadas">
      <label class="form-label">Período
        <select class="form-select" [ngModel]="periodo" (ngModelChange)="mudarPeriodo($event)" [disabled]="carregando()">
          <option value="TODO">Todo o período</option>
          <option value="MES">Último mês</option>
          <option value="ANO">Último ano</option>
        </select>
      </label>
      @if (erro()) { <p class="text-danger" role="alert">{{ erro() }}</p> }
      @if (carregando()) {
        <p role="status">Carregando ranking…</p>
      } @else if (!receitas().length && !erro()) {
        <p class="text-secondary">Nenhuma receita pública com pelo menos três avaliações neste período.</p>
      }
      <ol class="list-group list-group-numbered mb-3" [start]="pagina * 10 + 1" [style.counter-reset]="'section ' + pagina * 10">
        @for (receita of receitas(); track receita.id) {
          <li class="list-group-item d-flex align-items-center gap-2">
            <a [routerLink]="['/receitas', receita.id]">{{ receita.titulo }}</a>
            <span class="ms-auto text-secondary">{{ receita.media | number:'1.1-1' }} ★ · {{ receita.total }} avaliações</span>
          </li>
        }
      </ol>
      @if (pagina || proxima()) {
        <div class="d-flex align-items-center gap-2">
          <button class="btn btn-outline-secondary" type="button" (click)="carregar(pagina - 1)"
                  [disabled]="!pagina || carregando()">Anterior</button>
          <span>Página {{ pagina + 1 }}</span>
          <button class="btn btn-outline-secondary" type="button" (click)="carregar(pagina + 1)"
                  [disabled]="!proxima() || carregando()">Próxima</button>
        </div>
      }
    </section>
    @if (usuario()) {
      <section class="superficie mt-4">
        <h2>Minhas avaliações</h2>
        @if (erroMinhas()) { <p class="text-danger" role="alert">{{ erroMinhas() }}</p> }
        @else if (minhas()?.length === 0) { <p class="text-secondary">Você ainda não avaliou nenhuma receita.</p> }
        <ul class="list-group list-group-flush">
          @for (avaliacao of minhas(); track avaliacao.id) {
            <li class="list-group-item d-flex flex-wrap align-items-center gap-2">
              @if (avaliacao.titulo) {
                <a [routerLink]="['/receitas', avaliacao.id]">{{ avaliacao.titulo }}</a>
              } @else { <span>Receita privada</span> }
              <span class="text-secondary ms-auto">{{ avaliacao.nota }} ★ · {{ avaliacao.data | date:'dd/MM/yyyy HH:mm' }}</span>
              <button class="btn btn-sm btn-link text-danger" type="button" [disabled]="removendo()"
                      (click)="remover(avaliacao.id)">Remover nota</button>
            </li>
          }
        </ul>
      </section>
    }
  `,
})
export class RankingReceitas {
  protected readonly usuario = inject(SessaoApi).usuario;
  private readonly api = inject(SocialApi);
  protected readonly receitas = signal<ItemRanking[]>([]);
  protected readonly minhas = signal<MinhaAvaliacao[] | null>(null);
  protected readonly proxima = signal(false);
  protected readonly carregando = signal(false);
  protected readonly removendo = signal(false);
  protected readonly erro = signal('');
  protected readonly erroMinhas = signal('');
  protected periodo: Periodo = 'TODO';
  protected pagina = 0;

  constructor() {
    effect(() => {
      if (this.usuario()) void this.carregarMinhas();
      else this.minhas.set(null);
    });
  }

  ngOnInit() {
    void this.carregar(0);
  }

  protected mudarPeriodo(periodo: Periodo) {
    this.periodo = periodo;
    void this.carregar(0);
  }

  protected async carregar(pagina: number) {
    this.carregando.set(true);
    this.erro.set('');
    try {
      const resultado = await this.api.ranking(pagina, this.periodo);
      this.receitas.set(resultado.receitas);
      this.proxima.set(resultado.temProxima);
      this.pagina = pagina;
    } catch {
      this.erro.set('Não foi possível carregar o ranking.');
    } finally {
      this.carregando.set(false);
    }
  }

  private async carregarMinhas() {
    this.erroMinhas.set('');
    try {
      this.minhas.set(await this.api.minhasAvaliacoes());
    } catch {
      this.erroMinhas.set('Não foi possível carregar suas avaliações.');
    }
  }

  protected async remover(id: string) {
    this.removendo.set(true);
    this.erroMinhas.set('');
    try {
      await this.api.removerNota(id);
      await Promise.all([this.carregarMinhas(), this.carregar(this.pagina)]);
      if (this.pagina && !this.receitas().length && !this.erro()) await this.carregar(this.pagina - 1);
    } catch {
      this.erroMinhas.set('Não foi possível remover sua avaliação.');
    } finally {
      this.removendo.set(false);
    }
  }
}
