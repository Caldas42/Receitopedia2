import { DatePipe, NgTemplateOutlet } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { afterNextRender, Component, effect, ElementRef, inject, Injector, input, signal, viewChild } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { SessaoApi } from '../../contas/sessao-api';
import { mensagemDeErro } from '../receita-api';
import { Comentario, Ordem, SocialApi, Topico } from '../social-api';

type Acao = 'editar' | 'responder';

interface Rascunho {
  acao: Acao;
  alvo: string;
  texto: string;
}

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
  private readonly injector = inject(Injector);
  private readonly campoInline = viewChild<ElementRef<HTMLTextAreaElement>>('campoInline');
  private gatilho: HTMLButtonElement | null = null;
  protected readonly topicos = signal<Topico[]>([]);
  protected readonly erro = signal('');
  protected readonly erroInline = signal('');
  protected readonly carregando = signal(false);
  protected readonly ocupado = signal(false);
  protected readonly proxima = signal(false);
  protected pagina = 0;
  protected ordem: Ordem = 'RECENTES';
  protected texto = '';
  protected inline: Rascunho | null = null;

  constructor() {
    effect(() => {
      this.receita();
      this.usuario();
      this.limparInline();
      void this.carregar(0);
    });
  }

  protected async carregar(pagina: number) {
    this.carregando.set(true);
    this.erro.set('');
    try {
      const dados = await this.api.comentarios(this.receita(), pagina, this.ordem);
      this.pagina = pagina;
      this.topicos.set(dados.topicos);
      this.proxima.set(dados.temProxima);
      const alvo = this.inline?.alvo;
      if (alvo && !dados.topicos.some(({ comentario, respostas }) =>
        comentario.id === alvo || respostas.some(resposta => resposta.id === alvo))) {
        this.limparInline();
      }
    } catch (erro) {
      this.erro.set(mensagemDeErro(erro as HttpErrorResponse, 'Não foi possível carregar os comentários.'));
    } finally {
      this.carregando.set(false);
    }
  }

  protected rascunho(acao: Acao, id: string) {
    const atual = this.inline;
    return atual?.acao === acao && atual.alvo === id ? atual : null;
  }

  protected preparar(comentario: Comentario, acao: Acao, gatilho: HTMLButtonElement) {
    this.erroInline.set('');
    this.gatilho = gatilho;
    this.inline = { acao, alvo: comentario.id, texto: acao === 'editar' ? comentario.texto : '' };
    afterNextRender(() => this.campoInline()?.nativeElement.focus(), { injector: this.injector });
  }

  protected cancelar() {
    const gatilho = this.gatilho;
    this.limparInline();
    afterNextRender(() => gatilho?.focus(), { injector: this.injector });
  }

  private limparInline() {
    this.inline = null;
    this.gatilho = null;
    this.erroInline.set('');
  }

  protected publicar() {
    const texto = this.texto;
    return this.alterar(async () => {
      await this.api.comentar(this.receita(), texto, null);
      this.texto = '';
    }, 0);
  }

  protected salvar(rascunho: Rascunho) {
    return this.alterar(async () => {
      if (rascunho.acao === 'editar') {
        await this.api.editar(this.receita(), rascunho.alvo, rascunho.texto);
      } else {
        await this.api.comentar(this.receita(), rascunho.texto, rascunho.alvo);
      }
      this.limparInline();
    }, this.pagina, this.erroInline);
  }

  protected excluir(comentario: Comentario) {
    return this.alterar(() => this.api.excluir(this.receita(), comentario.id));
  }

  protected curtir(comentario: Comentario) {
    return this.alterar(() => this.api.curtir(this.receita(), comentario.id));
  }

  private async alterar(acao: () => Promise<unknown>, pagina = this.pagina, falha = this.erro) {
    if (this.ocupado()) return;
    this.ocupado.set(true);
    falha.set('');
    try {
      await acao();
      await this.carregar(pagina);
      if (pagina && !this.topicos().length && !this.erro()) {
        await this.carregar(pagina - 1);
      }
    } catch (erro) {
      falha.set(mensagemDeErro(erro as HttpErrorResponse, 'Não foi possível salvar a alteração.'));
    } finally {
      this.ocupado.set(false);
    }
  }
}
