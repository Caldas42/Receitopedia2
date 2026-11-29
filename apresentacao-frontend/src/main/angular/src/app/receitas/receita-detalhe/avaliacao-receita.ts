import { DecimalPipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, effect, inject, input, signal } from '@angular/core';
import { SessaoApi } from '../../contas/sessao-api';
import { mensagemDeErro } from '../receita-api';
import { ResumoAvaliacao, SocialApi } from '../social-api';

@Component({
  selector: 'app-avaliacao-receita',
  imports: [DecimalPipe],
  template: `
    <section class="superficie mt-4" aria-labelledby="titulo-avaliacoes">
      <h2 id="titulo-avaliacoes">Avaliações</h2>
      @if (resumo(); as dados) {
        <p>{{ dados.total ? (dados.media | number:'1.1-1') + ' de 5 · ' + dados.total + ' avaliações' : 'Sem avaliações' }}</p>
        <ul class="list-inline" aria-label="Distribuição das notas">
          @for (total of dados.distribuicao; track $index) {
            <li class="list-inline-item border rounded px-2 py-1">{{ $index + 1 }} ★ · {{ total }}</li>
          }
        </ul>
        @if (usuario() && usuario()?.id !== autor()) {
          <div class="d-flex flex-wrap align-items-center gap-2" role="group" aria-label="Sua avaliação">
            <span>Sua nota</span>
            @for (nota of [1, 2, 3, 4, 5]; track nota) {
              <button type="button" class="btn btn-sm" [class.btn-primary]="dados.minhaNota === nota"
                      [class.btn-outline-secondary]="dados.minhaNota !== nota" [disabled]="ocupado()"
                      [attr.aria-pressed]="dados.minhaNota === nota" (click)="alterar(nota)">{{ nota }} ★</button>
            }
            @if (dados.minhaNota) {
              <button type="button" class="btn btn-link text-danger" [disabled]="ocupado()" (click)="alterar(null)">Remover nota</button>
            }
          </div>
        }
      }
      @if (erro()) { <p class="text-danger" role="alert">{{ erro() }}</p> }
    </section>
  `,
})
export class AvaliacaoReceita {
  readonly receita = input.required<string>();
  readonly autor = input<string | null>(null);
  protected readonly usuario = inject(SessaoApi).usuario;
  private readonly api = inject(SocialApi);
  protected readonly resumo = signal<ResumoAvaliacao | null>(null);
  protected readonly ocupado = signal(false);
  protected readonly erro = signal('');

  constructor() {
    effect(() => { this.receita(); this.usuario(); void this.carregar(); });
  }

  private async carregar() {
    try {
      this.resumo.set(await this.api.resumo(this.receita()));
    } catch (erro) {
      this.erro.set(mensagemDeErro(erro as HttpErrorResponse, 'Não foi possível carregar as avaliações.'));
    }
  }

  protected async alterar(nota: number | null) {
    this.ocupado.set(true);
    this.erro.set('');
    try {
      if (nota === null) await this.api.removerNota(this.receita());
      else await this.api.avaliar(this.receita(), nota);
      await this.carregar();
    } catch (erro) {
      this.erro.set(mensagemDeErro(erro as HttpErrorResponse, 'Não foi possível atualizar a avaliação.'));
    } finally {
      this.ocupado.set(false);
    }
  }
}
