import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { firstValueFrom } from 'rxjs';

export interface Vinculo {
  id: string;
  nome: string;
  estado: 'AMIGO' | 'ENVIADA' | 'RECEBIDA';
}

export type AcaoAmizade = 'SOLICITAR' | 'ACEITAR' | 'RECUSAR' | 'DESFAZER';
export type AcaoCompartilhamento = 'VER' | 'REMOVER' | 'REVOGAR';
export type Ordem = 'RECENTES' | 'CURTIDOS';
export type Periodo = 'TODO' | 'MES' | 'ANO';

export interface Comentario {
  id: string;
  pai: string | null;
  autorId: string;
  autor: string;
  texto: string;
  criadoEm: string;
  editadoEm: string | null;
  curtidas: number;
  curtido: boolean;
}

export interface Topico {
  comentario: Comentario;
  respostas: Comentario[];
}

export interface ResumoAvaliacao {
  media: number | null;
  total: number;
  distribuicao: number[];
  minhaNota: number | null;
}

export interface ItemRanking { id: string; titulo: string; media: number; total: number }
export interface MinhaAvaliacao { id: string; titulo: string | null; nota: number; data: string }

const raiz = '/backend/social';

@Injectable({ providedIn: 'root' })
export class SocialApi {
  private readonly http = inject(HttpClient);

  amizades() {
    return firstValueFrom(this.http.get<Vinculo[]>(raiz + '/amizades'));
  }

  amizade(alvo: string, acao: AcaoAmizade) {
    return firstValueFrom(this.http.put<void>(`${raiz}/amizades/${alvo}/${acao}`, null));
  }

  compartilhar(id: string, destinatarios: string[], mensagem: string) {
    return firstValueFrom(this.http.post<{ destinatario: string; erro: string | null }[]>(
      this.receita(id) + '/compartilhamentos', { destinatarios, mensagem }));
  }

  compartilhamento(id: string, acao: AcaoCompartilhamento) {
    return firstValueFrom(this.http.put<void>(`${raiz}/compartilhamentos/${id}/${acao}`, null));
  }

  comentarios(id: string, pagina: number, ordem: Ordem) {
    return firstValueFrom(this.http.get<{ topicos: Topico[]; temProxima: boolean }>(
      this.receita(id) + '/comentarios', { params: { pagina, ordem } }));
  }

  comentar(id: string, texto: string, pai: string | null) {
    return firstValueFrom(this.http.post(this.receita(id) + '/comentarios', { texto, pai }));
  }

  editar(id: string, comentario: string, texto: string) {
    return firstValueFrom(this.http.put<void>(`${this.receita(id)}/comentarios/${comentario}`, { texto }));
  }

  excluir(id: string, comentario: string) {
    return firstValueFrom(this.http.delete<void>(`${this.receita(id)}/comentarios/${comentario}`));
  }

  curtir(id: string, comentario: string) {
    return firstValueFrom(this.http.post<void>(`${this.receita(id)}/comentarios/${comentario}/curtida`, null));
  }

  resumo(id: string) {
    return firstValueFrom(this.http.get<ResumoAvaliacao>(this.receita(id) + '/avaliacoes'));
  }

  avaliar(id: string, nota: number) {
    return firstValueFrom(this.http.put<void>(this.receita(id) + '/avaliacoes', { nota }));
  }

  removerNota(id: string) {
    return firstValueFrom(this.http.delete<void>(this.receita(id) + '/avaliacoes'));
  }

  ranking(pagina: number, periodo: Periodo) {
    return firstValueFrom(this.http.get<{ receitas: ItemRanking[]; temProxima: boolean }>(
      raiz + '/ranking', { params: { pagina, periodo } }));
  }

  minhasAvaliacoes() {
    return firstValueFrom(this.http.get<MinhaAvaliacao[]>(raiz + '/minhas-avaliacoes'));
  }

  private receita(id: string) {
    return `${raiz}/receitas/${id}`;
  }
}
