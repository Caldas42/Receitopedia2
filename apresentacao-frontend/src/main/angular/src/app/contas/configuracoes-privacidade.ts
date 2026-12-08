import { Component, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { finalize } from 'rxjs';
import { SessaoApi } from './sessao-api';

@Component({
  selector: 'app-configuracoes-privacidade',
  imports: [RouterLink],
  templateUrl: './configuracoes-privacidade.html',
})
export class ConfiguracoesPrivacidade {
  private readonly sessao = inject(SessaoApi);
  private readonly destroy = inject(DestroyRef);
  protected readonly usuario = this.sessao.usuario;
  protected readonly enviando = signal(false);
  protected readonly sucesso = signal(false);
  protected readonly falha = signal(false);

  protected salvar(privado: boolean) {
    if (this.enviando() || !this.usuario() || this.usuario()?.perfilPrivado === privado) return;
    this.enviando.set(true);
    this.sucesso.set(false);
    this.falha.set(false);
    this.sessao.alterarPrivacidade(privado).pipe(
      takeUntilDestroyed(this.destroy), finalize(() => this.enviando.set(false)),
    ).subscribe({ next: () => this.sucesso.set(true), error: () => this.falha.set(true) });
  }
}
