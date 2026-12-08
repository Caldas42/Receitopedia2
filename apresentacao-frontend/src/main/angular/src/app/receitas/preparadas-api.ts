import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { firstValueFrom } from 'rxjs';

export interface ResumoPreparo { total: number; preparada: boolean }
export interface ReceitaPreparada { id: string; titulo: string; data: string }
export interface HistoricoPreparo { receitas: ReceitaPreparada[]; temProxima: boolean }

@Injectable({ providedIn: 'root' })
export class PreparadasApi {
  private readonly http = inject(HttpClient);
  private readonly raiz = '/backend/preparadas';

  resumo(id: string) { return firstValueFrom(this.http.get<ResumoPreparo>(`${this.raiz}/${id}`)); }
  alterar(id: string, preparada: boolean) {
    return firstValueFrom(this.http.put<ResumoPreparo>(`${this.raiz}/${id}`, { preparada }));
  }
  minhas(pagina: number) {
    return firstValueFrom(this.http.get<HistoricoPreparo>(this.raiz, { params: { pagina } }));
  }
}
