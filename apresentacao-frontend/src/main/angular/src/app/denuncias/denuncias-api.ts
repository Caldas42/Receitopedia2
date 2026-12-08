import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';

export type TipoDenuncia = 'RECEITA' | 'PERFIL';
export type EstadoDenuncia = 'PENDENTE' | 'PROCEDENTE' | 'IMPROCEDENTE';
export const motivosDenuncia = [
  { valor: 'CONTEUDO_OFENSIVO', rotulo: 'Conteúdo ofensivo' },
  { valor: 'SPAM', rotulo: 'Spam' },
  { valor: 'CONTEUDO_IMPROPRIO', rotulo: 'Conteúdo impróprio' },
  { valor: 'PERFIL_FALSO', rotulo: 'Perfil falso' },
  { valor: 'OUTROS', rotulo: 'Outros' },
];
export interface Denuncia {
  id: string;
  denunciante: string;
  tipo: TipoDenuncia;
  alvo: string;
  nomeAlvo: string;
  motivo: string;
  descricao: string;
  estado: EstadoDenuncia;
  criadaEm: string;
  moderador: string | null;
  analisadaEm: string | null;
}

@Injectable({ providedIn: 'root' })
export class DenunciasApi {
  private readonly http = inject(HttpClient);
  private readonly url = '/backend/denuncias';

  denunciar(tipo: TipoDenuncia, alvo: string, motivo: string, descricao: string) {
    return this.http.post<void>(this.url, { tipo, alvo, motivo, descricao });
  }

  listar(estado: EstadoDenuncia, pagina: number) {
    return this.http.get<Denuncia[]>(this.url, { params: { estado, pagina } });
  }

  analisar(id: string, estado: EstadoDenuncia) {
    return this.http.put<Denuncia>(this.url + '/' + encodeURIComponent(id), { estado });
  }
}
