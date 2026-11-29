import { Component, DestroyRef, inject, OnInit, signal } from '@angular/core';
import { takeUntilDestroyed, toObservable } from '@angular/core/rxjs-interop';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { catchError, combineLatest, map, of, startWith, Subject, switchMap } from 'rxjs';
import { SessaoApi } from '../contas/sessao-api';
import { ReceitaApi, ReceitaResumo } from '../receitas/receita-api';
import { ReceitaCartoes } from '../receitas/receita-lista/receita-cartoes';
import { Perfil, PessoasApi } from './pessoas-api';

@Component({
  selector: 'app-perfil',
  imports: [RouterLink, ReceitaCartoes],
  templateUrl: './perfil-pagina.html',
})
export class PerfilPagina implements OnInit {
  private readonly pessoas = inject(PessoasApi);
  private readonly receitasApi = inject(ReceitaApi);
  private readonly rota = inject(ActivatedRoute);
  private readonly destroy = inject(DestroyRef);
  private readonly atualizar = new Subject<void>();
  protected readonly usuario = inject(SessaoApi).usuario;
  private readonly sessao = toObservable(this.usuario);
  protected readonly perfil = signal<Perfil | null>(null);
  protected readonly receitas = signal<ReceitaResumo[]>([]);
  protected readonly pagina = signal(0);
  protected readonly temProxima = signal(false);
  protected readonly carregando = signal(true);
  protected readonly alterando = signal(false);
  protected readonly falha = signal('');
  protected readonly falhaSeguimento = signal('');

  ngOnInit() {
    combineLatest([
      this.rota.paramMap, this.rota.queryParamMap, this.sessao, this.atualizar.pipe(startWith(undefined)),
    ]).pipe(
      switchMap(([params, consulta]) => {
        const id = params.get('id') ?? '';
        const pagina = Number(consulta.get('pagina') ?? '0');
        this.pagina.set(Number.isSafeInteger(pagina) && pagina >= 0 ? pagina : 0);
        this.carregando.set(true);
        this.falha.set('');
        this.falhaSeguimento.set('');
        return this.pessoas.perfil(id).pipe(
          switchMap(perfil => perfil.visivel
            ? this.receitasApi.listarPerfil(id, this.pagina()).pipe(
              map(({ receitas, temProxima }) => ({ perfil, receitas, temProxima })),
            )
            : of({ perfil, receitas: [], temProxima: false })),
          catchError(erro => {
            this.falha.set(erro.status === 404 ? 'Perfil indisponível.' : 'Não foi possível carregar o perfil.');
            return of(null);
          }),
        );
      }),
      takeUntilDestroyed(this.destroy),
    ).subscribe(dados => {
      this.perfil.set(dados?.perfil ?? null);
      this.receitas.set(dados?.receitas ?? []);
      this.temProxima.set(dados?.temProxima ?? false);
      this.carregando.set(false);
    });
  }

  protected async alternarSeguimento(perfil: Perfil) {
    this.alterando.set(true);
    this.falhaSeguimento.set('');
    try {
      const estado = perfil.seguimento;
      await this.pessoas.alterar(perfil.id, !estado.seguindo && !estado.solicitado);
      this.atualizar.next();
    } catch {
      this.falhaSeguimento.set('Não foi possível atualizar o seguimento.');
    } finally {
      this.alterando.set(false);
    }
  }
}
