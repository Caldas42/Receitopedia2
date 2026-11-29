import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, input, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Pessoa } from '../../pessoas/pessoas-api';
import { SeletorAmigos } from '../../pessoas/seletor-amigos';
import { mensagemDeErro } from '../receita-api';
import { SocialApi } from '../social-api';

@Component({
  selector: 'app-compartilhar-receita',
  imports: [FormsModule, SeletorAmigos],
  template: `
    <button type="button" class="btn btn-primary" (click)="abrir(dialog)">Compartilhar</button>
    @if (confirmacao()) { <span class="ms-2" role="status">{{ confirmacao() }}</span> }
    <dialog #dialog class="border-0 rounded shadow p-4" style="width: min(95vw, 32rem)" aria-label="Compartilhar receita" (close)="fechar()" (cancel)="enviando() && $event.preventDefault()">
      @if (aberto()) {
        <form (ngSubmit)="enviar(dialog)">
          <h2 class="h5">Enviar por mensagem</h2>
          <app-seletor-amigos [mostrarAoAbrir]="true" [(selecionados)]="selecionados" [desativado]="enviando()" />
          <label class="form-label d-block mt-3">Mensagem opcional
            <textarea class="form-control" name="mensagem" maxlength="200" rows="2"
                      [(ngModel)]="mensagem" [disabled]="enviando()"></textarea>
          </label>
          @if (erro()) { <p class="text-danger" role="alert">{{ erro() }}</p> }
          <div class="d-flex gap-2 justify-content-end">
            <button type="button" class="btn btn-outline-secondary" [disabled]="enviando()" (click)="dialog.close()">Fechar</button>
            <button type="submit" class="btn btn-primary" [disabled]="enviando() || !selecionados.length">Enviar</button>
          </div>
        </form>
      }
    </dialog>
  `,
})
export class CompartilharReceita {
  readonly receita = input.required<string>();
  private readonly api = inject(SocialApi);
  protected readonly aberto = signal(false);
  protected readonly enviando = signal(false);
  protected readonly erro = signal('');
  protected readonly confirmacao = signal('');
  protected selecionados: Pessoa[] = [];
  protected mensagem = '';
  private tentativa?: { id: string; texto: string };

  protected abrir(dialog: HTMLDialogElement) {
    this.selecionados = [];
    this.mensagem = '';
    this.tentativa = undefined;
    this.erro.set('');
    this.confirmacao.set('');
    this.aberto.set(true);
    dialog.showModal();
  }

  protected fechar() { this.aberto.set(false); }

  protected async enviar(dialog: HTMLDialogElement) {
    this.enviando.set(true);
    this.erro.set('');
    const selecionados = this.selecionados;
    try {
      const texto = this.mensagem.trim();
      if (this.tentativa?.texto !== texto) {
        this.tentativa = { id: crypto.randomUUID(), texto };
      }
      const resultados = await this.api.compartilhar(this.receita(), selecionados.map(p => p.id), texto, this.tentativa.id);
      const falhas = resultados.filter(resultado => resultado.erro);
      const total = resultados.length - falhas.length;
      if (total) {
        this.confirmacao.set(total === 1 ? 'Enviada por mensagem.' : `Enviada para ${total} amigos.`);
      }
      this.selecionados = selecionados.filter(p => falhas.some(falha => falha.destinatario === p.id));
      if (!falhas.length) {
        dialog.close();
      } else {
        this.erro.set(falhas.map(f => `${selecionados.find(p => p.id === f.destinatario)?.nomeUsuario} — ${f.erro}`).join(' '));
      }
    } catch (erro) {
      this.erro.set(mensagemDeErro(erro as HttpErrorResponse, 'Não foi possível compartilhar a receita.'));
    } finally {
      this.enviando.set(false);
    }
  }
}
