import { DecimalPipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, effect, inject, input, signal } from '@angular/core';
import { SessaoApi } from '../../contas/sessao-api';
import { mensagemDeErro } from '../receita-api';
import { ResumoAvaliacao, SocialApi } from '../social-api';

@Component({
  selector: 'app-avaliacao-receita',
  imports: [DecimalPipe],
  styles: [`
    .estrelas {
      display: inline-flex;
      max-width: 100%;
    }

    .estrela {
      display: grid;
      place-items: center;
      inline-size: 2.75rem;
      min-inline-size: 0;
      min-block-size: 2.75rem;
      padding: 0;
      border: 0;
      border-radius: 0.35rem;
      background: transparent;
      color: #65574e;
      line-height: 1;
      font-size: 1.5rem;
    }

    .estrela-preenchida {
      color: #995d0b;
    }

    .estrela:focus-visible {
      outline: 2px solid var(--acento);
      outline-offset: -2px;
    }

    .estrela[aria-disabled="true"] {
      cursor: wait;
    }
  `],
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
          <div class="d-flex flex-wrap align-items-center gap-2">
            <span id="titulo-minha-nota">Sua nota</span>
            <div class="estrelas" role="group" aria-labelledby="titulo-minha-nota"
                 [attr.aria-busy]="ocupado()" (pointerleave)="previa.set(null)">
              @for (nota of [1, 2, 3, 4, 5]; track nota) {
                @let preenchida = nota <= estrelasPreenchidas();
                <button type="button" class="estrela" [class.estrela-preenchida]="preenchida"
                        [attr.aria-pressed]="notaAtual() === nota" [attr.aria-disabled]="ocupado()"
                        [attr.aria-label]="nota === 1 ? '1 estrela' : nota + ' estrelas'"
                        (pointerenter)="antever(nota, $event)" (click)="alterar(nota)">
                  <i [class]="preenchida ? 'bi bi-star-fill' : 'bi bi-star'" aria-hidden="true"></i>
                </button>
              }
            </div>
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
  protected readonly previa = signal<number | null>(null);
  private readonly notaPendente = signal<number | null>(null);
  protected readonly notaAtual = computed(() => this.ocupado()
    ? this.notaPendente() : this.resumo()?.minhaNota ?? null);
  protected readonly estrelasPreenchidas = computed(() => this.previa() ?? this.notaAtual() ?? 0);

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

  protected antever(nota: number, evento: PointerEvent) {
    if (!this.ocupado() && evento.pointerType !== 'touch') {
      this.previa.set(nota);
    }
  }

  protected async alterar(nota: number | null) {
    if (this.ocupado()) {
      return;
    }
    this.previa.set(null);
    this.notaPendente.set(nota);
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
