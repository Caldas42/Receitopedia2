import { Component, effect, inject, input, signal } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { mensagemDeErro } from '../receita-api';
import { PreparadasApi, ResumoPreparo } from '../preparadas-api';
import { SessaoApi } from '../../contas/sessao-api';

@Component({
  selector: 'app-receita-preparada',
  template: `
    <div class="mb-3 d-flex align-items-center flex-wrap gap-2">
      @if (resumo(); as dados) {
        <button type="button" class="btn" [class.btn-primary]="dados.preparada"
                [class.btn-outline-primary]="!dados.preparada" [attr.aria-pressed]="dados.preparada"
                [disabled]="ocupado()" (click)="alternar(dados)">
          <i [class]="dados.preparada ? 'bi bi-check-circle-fill' : 'bi bi-check-circle'" aria-hidden="true"></i>
          {{ dados.preparada ? 'Já preparei! (desfazer)' : 'Eu fiz!' }}
        </button>
        <span class="text-secondary" role="status">{{ dados.total }} {{ dados.total === 1 ? 'pessoa visível já preparou' : 'pessoas visíveis já prepararam' }} esta receita.</span>
      } @else if (!falha()) {
        <span role="status">Carregando registros de preparo…</span>
      }
      @if (falha()) { <span class="text-danger" role="alert">{{ falha() }}</span> }
      @if (falha() && !resumo()) {
        <button type="button" class="btn btn-outline-secondary" (click)="carregar()">Tentar novamente</button>
      }
    </div>
  `,
})
export class ReceitaPreparadaBotao {
  readonly receita = input.required<string>();
  private readonly api = inject(PreparadasApi);
  private readonly usuario = inject(SessaoApi).usuario;
  protected readonly resumo = signal<ResumoPreparo | null>(null);
  protected readonly ocupado = signal(false);
  protected readonly falha = signal('');
  private versao = 0;

  constructor() {
    effect(() => { this.receita(); this.usuario(); void this.carregar(); });
  }

  protected async carregar() {
    const versao = ++this.versao;
    this.resumo.set(null);
    this.falha.set('');
    this.ocupado.set(false);
    if (!this.usuario()) return;
    try {
      const dados = await this.api.resumo(this.receita());
      if (versao === this.versao) this.resumo.set(dados);
    } catch (erro) {
      if (versao === this.versao) this.falha.set(mensagemDeErro(erro as HttpErrorResponse, 'Não foi possível consultar os preparos.'));
    }
  }

  protected async alternar(dados: ResumoPreparo) {
    if (this.ocupado()) return;
    const versao = this.versao;
    this.ocupado.set(true);
    this.falha.set('');
    try {
      const atualizado = await this.api.alterar(this.receita(), !dados.preparada);
      if (versao === this.versao) this.resumo.set(atualizado);
    } catch (erro) {
      if (versao === this.versao) this.falha.set(mensagemDeErro(erro as HttpErrorResponse, 'Não foi possível atualizar o preparo.'));
    } finally {
      if (versao === this.versao) this.ocupado.set(false);
    }
  }
}
