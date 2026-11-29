import { DatePipe, NgTemplateOutlet } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, effect, inject, input, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { SessaoApi } from '../../contas/sessao-api';
import { mensagemDeErro } from '../receita-api';
import { Comentario, Ordem, SocialApi, Topico } from '../social-api';

@Component({
  selector: 'app-comentarios-receita',
  imports: [FormsModule, DatePipe, NgTemplateOutlet],
  templateUrl: './comentarios-receita.html',
})
export class ComentariosReceita {
  readonly receita = input.required<string>();
  readonly autor = input<string | null>(null);
  protected readonly usuario = inject(SessaoApi).usuario;
  private readonly api = inject(SocialApi);
  protected readonly topicos = signal<Topico[]>([]);
  protected readonly erro = signal('');
  protected readonly carregando = signal(false);
  protected readonly ocupado = signal(false);
  protected readonly proxima = signal(false);
  protected pagina = 0;
  protected ordem: Ordem = 'RECENTES';
  protected texto = '';
  protected alvo: Comentario | null = null;
  protected editando = false;

  constructor() {
    effect(() => { this.receita(); this.usuario(); void this.carregar(0); });
  }

  protected async carregar(pagina: number) {
    this.carregando.set(true);
    this.erro.set('');
    try {
      const dados = await this.api.comentarios(this.receita(), pagina, this.ordem);
      this.pagina = pagina;
      this.topicos.set(dados.topicos);
      this.proxima.set(dados.temProxima);
    } catch (erro) {
      this.erro.set(mensagemDeErro(erro as HttpErrorResponse, 'Não foi possível carregar os comentários.'));
    } finally {
      this.carregando.set(false);
    }
  }

  protected preparar(comentario: Comentario, editar: boolean) {
    this.alvo = comentario;
    this.editando = editar;
    this.texto = editar ? comentario.texto : '';
  }

  protected limpar() {
    this.alvo = null;
    this.editando = false;
    this.texto = '';
  }

  protected salvar() {
    const alvo = this.alvo;
    const texto = this.texto;
    const editar = this.editando;
    return this.alterar(async () => {
      if (editar && alvo) {
        await this.api.editar(this.receita(), alvo.id, texto);
      } else {
        await this.api.comentar(this.receita(), texto, alvo?.id ?? null);
      }
      this.limpar();
    }, alvo ? this.pagina : 0);
  }

  protected excluir(comentario: Comentario) {
    return this.alterar(() => this.api.excluir(this.receita(), comentario.id));
  }

  protected curtir(comentario: Comentario) {
    return this.alterar(() => this.api.curtir(this.receita(), comentario.id));
  }

  private async alterar(acao: () => Promise<unknown>, pagina = this.pagina) {
    if (this.ocupado()) return;
    this.ocupado.set(true);
    this.erro.set('');
    try {
      await acao();
      await this.carregar(pagina);
      if (pagina && !this.topicos().length && !this.erro()) {
        await this.carregar(pagina - 1);
      }
    } catch (erro) {
      this.erro.set(mensagemDeErro(erro as HttpErrorResponse, 'Não foi possível salvar a alteração.'));
    } finally {
      this.ocupado.set(false);
    }
  }
}
