import { Component, DestroyRef, inject, OnInit, signal } from '@angular/core';
import { takeUntilDestroyed, toObservable } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { catchError, combineLatest, map, of, startWith, Subject, switchMap } from 'rxjs';
import { SessaoApi } from '../contas/sessao-api';
import { ReceitaApi, ReceitaResumo } from '../receitas/receita-api';
import { ReceitaCartoes } from '../receitas/receita-lista/receita-cartoes';
import { HistoricoPreparadas } from './historico-preparadas';
import { Denunciar } from '../denuncias/denunciar';
import { Perfil, PessoasApi } from './pessoas-api';

@Component({
  selector: 'app-perfil',
  imports: [RouterLink, ReceitaCartoes, FormsModule, Denunciar, HistoricoPreparadas],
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

  protected editando = signal(false);
  protected salvando = signal(false);
  protected falhaEdicao = signal('');
  protected nomeExibicao = '';
  protected biografia = '';
  protected fotoPerfil = '';

  protected iniciarEdicao(perfil: Perfil) {
    this.nomeExibicao = perfil.nomeExibicao;
    this.biografia = perfil.biografia;
    this.fotoPerfil = perfil.fotoPerfil;
    this.falhaEdicao.set('');
    this.editando.set(true);
  }

  protected async escolherFoto(evento: Event) {
    const arquivo = (evento.target as HTMLInputElement).files?.[0];
    if (!arquivo) return;
    if (!['image/png', 'image/jpeg'].includes(arquivo.type) || arquivo.size > 524288) {
      this.falhaEdicao.set('Use uma imagem PNG ou JPEG de até 512 KB.');
      return;
    }
    this.salvando.set(true);
    try {
      this.fotoPerfil = await new Promise<string>((resolve, reject) => {
        const leitor = new FileReader();
        leitor.onload = () => resolve(String(leitor.result));
        leitor.onerror = reject;
        leitor.readAsDataURL(arquivo);
      });
      this.falhaEdicao.set('');
    } catch {
      this.falhaEdicao.set('Não foi possível ler a foto.');
    } finally {
      this.salvando.set(false);
    }
  }

  protected async salvarPerfil() {
    this.salvando.set(true);
    this.falhaEdicao.set('');
    try {
      await this.pessoas.editarPerfil({ nomeExibicao: this.nomeExibicao, biografia: this.biografia, fotoPerfil: this.fotoPerfil });
      this.editando.set(false);
      this.atualizar.next();
    } catch {
      this.falhaEdicao.set('Não foi possível salvar o perfil. Confira os dados.');
    } finally {
      this.salvando.set(false);
    }
  }

  ngOnInit() {
    combineLatest([
      this.rota.paramMap, this.rota.queryParamMap, this.sessao, this.atualizar.pipe(startWith(undefined)),
    ]).pipe(
      switchMap(([params, consulta]) => {
        const id = params.get('id') ?? '';
        const pagina = Number(consulta.get('pagina') ?? '0');
        this.pagina.set(Number.isSafeInteger(pagina) && pagina >= 0 ? pagina : 0);
        this.editando.set(false);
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
