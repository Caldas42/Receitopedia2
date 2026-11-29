import { finalize } from 'rxjs';
import { Component, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { SessaoApi } from './contas/sessao-api';

@Component({
  selector: 'app-root',
  imports: [RouterLink, RouterLinkActive, RouterOutlet],
  templateUrl: './app.html',
})
export class App {
  private readonly router = inject(Router);
  private readonly destroy = inject(DestroyRef);
  protected readonly sessao = inject(SessaoApi);
  protected readonly alterandoPrivacidade = signal(false);
  protected readonly falhaPrivacidade = signal(false);
  protected readonly falhaAoSair = signal(false);

  constructor() {
    this.sessao.consultar().pipe(takeUntilDestroyed(this.destroy)).subscribe({ error: () => {} });
  }

  protected alternarPrivacidade(privado: boolean) {
    this.falhaPrivacidade.set(false);
    this.alterandoPrivacidade.set(true);
    this.sessao.alterarPrivacidade(privado).pipe(
      takeUntilDestroyed(this.destroy),
      finalize(() => this.alterandoPrivacidade.set(false)),
    ).subscribe({ error: () => this.falhaPrivacidade.set(true) });
  }

  protected sair() {
    this.falhaAoSair.set(false);
    this.sessao.sair().pipe(takeUntilDestroyed(this.destroy)).subscribe({
      next: () => void this.router.navigate(['/receitas']),
      error: () => this.falhaAoSair.set(true),
    });
  }
}
