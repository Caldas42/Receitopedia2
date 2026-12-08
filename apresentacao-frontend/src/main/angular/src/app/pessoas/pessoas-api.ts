import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { firstValueFrom } from 'rxjs';

export interface IdentidadePerfil {
  id: string;
  nomeUsuario: string;
  perfilPrivado: boolean;
}

export interface EstadoSeguimento {
  seguindo: boolean;
  solicitado: boolean;
}

export interface Perfil extends IdentidadePerfil {
  visivel: boolean;
  nomeExibicao: string;
  biografia: string;
  fotoPerfil: string;
  seguimento: EstadoSeguimento;
}

export interface Pessoa extends IdentidadePerfil {
  cursor: string;
  solicitado: boolean;
}

export type ListaPessoas = 'SEGUINDO' | 'TODOS' | 'AMIGOS';

export interface PaginaPessoas {
  pessoas: Pessoa[];
  proximo: string | null;
}

@Injectable({ providedIn: 'root' })
export class PessoasApi {
  private readonly http = inject(HttpClient);
  private readonly url = '/backend/pessoas';

  buscarPerfis(busca: string) {
    return this.http.get<IdentidadePerfil[]>(this.url + '/perfis', { params: { busca } });
  }

  perfil(id: string) {
    return this.http.get<Perfil>(this.url + '/perfis/' + encodeURIComponent(id));
  }

  editarPerfil(dados: Pick<Perfil, 'nomeExibicao' | 'biografia' | 'fotoPerfil'>) {
    return firstValueFrom(this.http.put<void>(this.url + '/meu-perfil', dados));
  }

  solicitacoes(cursor = '') {
    return firstValueFrom(this.http.get<PaginaPessoas>(this.url + '/solicitacoes', { params: { cursor } }));
  }

  responder(id: string, aceitar: boolean) {
    const rota = this.url + '/solicitacoes/' + encodeURIComponent(id);
    return firstValueFrom(aceitar ? this.http.put<void>(rota, null) : this.http.delete<void>(rota));
  }

  listar(lista: ListaPessoas, busca: string, cursor = '') {
    return firstValueFrom(this.http.get<PaginaPessoas>(this.url, { params: { lista, busca, cursor } }));
  }

  segue(id: string) {
    return firstValueFrom(this.http.get<EstadoSeguimento>(this.seguimento(id)));
  }

  alterar(id: string, seguir: boolean) {
    const rota = this.seguimento(id);
    return firstValueFrom(seguir ? this.http.put<void>(rota, null) : this.http.delete<void>(rota));
  }

  private seguimento(id: string) {
    return this.url + '/' + encodeURIComponent(id) + '/seguimento';
  }
}
