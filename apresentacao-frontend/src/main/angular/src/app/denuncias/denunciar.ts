import { Component, computed, inject, input, signal, effect } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { firstValueFrom } from 'rxjs';
import { mensagemDeErro } from '../receitas/receita-api';
import { DenunciasApi, motivosDenuncia, TipoDenuncia } from './denuncias-api';

@Component({
  selector: 'app-denunciar',
  imports: [FormsModule],
  templateUrl: './denunciar.html',
})
export class Denunciar {
  readonly tipo = input.required<TipoDenuncia>();
  readonly alvo = input.required<string>();
  private readonly api = inject(DenunciasApi);
  protected readonly motivos = computed(() => motivosDenuncia.filter(m => this.tipo() === 'PERFIL' || m.valor !== 'PERFIL_FALSO'));
  protected readonly aberto = signal(false);
  protected readonly enviando = signal(false);
  protected readonly feedback = signal('');
  protected readonly falha = signal('');
  protected motivo = '';
  protected descricao = '';

  constructor() {
    effect(() => {
      this.alvo();
      this.aberto.set(false);
      this.feedback.set('');
      this.falha.set('');
      this.motivo = '';
      this.descricao = '';
    });
  }

  protected abrir() {
    this.aberto.set(true);
    this.falha.set('');
    this.feedback.set('');
  }

  protected async enviar() {
    if (this.enviando()) return;
    const alvo = this.alvo();
    this.enviando.set(true);
    this.falha.set('');
    try {
      await firstValueFrom(this.api.denunciar(this.tipo(), alvo, this.motivo, this.descricao));
      if (this.alvo() !== alvo) return;
      this.aberto.set(false);
      this.feedback.set('Denúncia enviada para análise.');
      this.motivo = '';
      this.descricao = '';
    } catch (erro: any) {
      if (this.alvo() === alvo) this.falha.set(mensagemDeErro(erro, 'Não foi possível enviar a denúncia.'));
    } finally {
      this.enviando.set(false);
    }
  }
}
