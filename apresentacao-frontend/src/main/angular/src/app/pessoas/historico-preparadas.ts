import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, effect, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { SessaoApi } from '../contas/sessao-api';
import { mensagemDeErro } from '../receitas/receita-api';
import { HistoricoPreparo, PreparadasApi } from '../receitas/preparadas-api';

@Component({
  selector: 'app-historico-preparadas',
  imports: [DatePipe, RouterLink],
  template: `
    <section class="superficie mb-3" aria-labelledby="titulo-preparadas">
      <h2 id="titulo-preparadas">Receitas que preparei</h2>
      <p class="text-secondary">Seu histórico pessoal de receitas marcadas com Eu fiz!</p>
      @if (carregando()) { <p role="status">Carregando histórico…</p> }
      @if (falha()) {
        <p class="text-danger" role="alert">{{ falha() }}</p>
        <button type="button" class="btn btn-outline-secondary" (click)="carregar(pagina())">Tentar novamente</button>
      }
      @if (historico(); as dados) {
        @if (dados.receitas.length) {
          <ul class="list-group list-group-flush">
            @for (item of dados.receitas; track item.id) {
              <li class="list-group-item d-flex justify-content-between flex-wrap gap-2">
                <a [routerLink]="['/receitas', item.id]">{{ item.titulo }}</a>
                <span class="text-secondary">{{ item.data | date:'dd/MM/yyyy' }}</span>
              </li>
            }
          </ul>
        } @else { <p>Nenhuma receita preparada nesta página.</p> }
        @if (pagina() > 0 || dados.temProxima) {
          <nav class="d-flex gap-2 align-items-center mt-3" aria-label="Páginas do histórico">
            <button type="button" class="btn btn-outline-secondary" [disabled]="pagina() === 0 || carregando()" (click)="carregar(pagina() - 1)">Anterior</button>
            <span>Página {{ pagina() + 1 }}</span>
            <button type="button" class="btn btn-outline-secondary" [disabled]="!dados.temProxima || carregando()" (click)="carregar(pagina() + 1)">Próxima</button>
          </nav>
        }
      }
    </section>
  `,
})
export class HistoricoPreparadas {
  private readonly api = inject(PreparadasApi);
  private readonly usuario = inject(SessaoApi).usuario;
  protected readonly historico = signal<HistoricoPreparo | null>(null);
  protected readonly pagina = signal(0);
  protected readonly carregando = signal(false);
  protected readonly falha = signal('');
  private versao = 0;

  constructor() {
    effect(() => { this.usuario(); void this.carregar(0); });
  }

  protected async carregar(pagina: number) {
    const versao = ++this.versao;
    this.historico.set(null);
    this.pagina.set(pagina);
    this.falha.set('');
    if (!this.usuario()) { this.carregando.set(false); return; }
    this.carregando.set(true);
    try {
      const dados = await this.api.minhas(pagina);
      if (versao === this.versao) this.historico.set(dados);
    } catch (erro) {
      if (versao === this.versao) this.falha.set(mensagemDeErro(erro as HttpErrorResponse, 'Não foi possível carregar o histórico.'));
    } finally {
      if (versao === this.versao) this.carregando.set(false);
    }
  }
}
