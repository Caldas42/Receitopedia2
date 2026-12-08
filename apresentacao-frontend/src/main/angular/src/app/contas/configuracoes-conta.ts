import { Component, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { finalize } from 'rxjs';
import { SessaoApi } from './sessao-api';

@Component({
  selector: 'app-configuracoes-conta',
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './configuracoes-conta.html',
})
export class ConfiguracoesConta {
  private readonly sessao = inject(SessaoApi);
  private readonly router = inject(Router);
  private readonly destroy = inject(DestroyRef);
  protected readonly usuario = this.sessao.usuario;
  protected readonly carregando = signal(true);
  protected readonly carregado = signal(false);
  protected readonly enviando = signal(false);
  protected readonly aviso = signal('');
  protected readonly campos = signal<Record<string, string>>({});
  protected readonly formulario = inject(FormBuilder).nonNullable.group({
    email: '', nomeUsuario: '', senhaAtual: '', novaSenha: '', confirmarSenha: '',
  });

  constructor() {
    this.sessao.dadosConta().pipe(takeUntilDestroyed(this.destroy),
      finalize(() => this.carregando.set(false))).subscribe({
      next: dados => { this.formulario.patchValue(dados); this.carregado.set(true); },
      error: () => this.aviso.set('Não foi possível carregar os dados da conta.'),
    });
  }

  protected salvar() {
    if (!this.carregado() || this.enviando()) return;
    this.aviso.set('');
    this.campos.set({});
    const { email, nomeUsuario, senhaAtual, novaSenha, confirmarSenha } = this.formulario.getRawValue();
    if (novaSenha !== confirmarSenha) {
      this.campos.set({ confirmarSenha: 'As senhas não coincidem.' });
      return;
    }
    this.enviando.set(true);
    this.sessao.editarConta(email, nomeUsuario, senhaAtual, novaSenha).pipe(
      takeUntilDestroyed(this.destroy), finalize(() => this.enviando.set(false)),
    ).subscribe({
      next: () => {
        this.formulario.reset();
        void this.router.navigate(['/entrar'], { queryParams: { conta: 'alterada' } });
      },
      error: erro => {
        this.campos.set(erro.error?.campos ?? {});
        this.aviso.set(erro.status === 401 ? 'Sua sessão expirou. Entre novamente.' : 'Não foi possível alterar a conta. Confira os dados.');
      },
    });
  }
}
