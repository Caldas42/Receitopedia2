import { Component, inject, OnInit, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { mensagemDeErro } from '../receitas/receita-api';
import { Denuncia, DenunciasApi, EstadoDenuncia, motivosDenuncia } from './denuncias-api';

@Component({
  selector: 'app-denuncias-admin',
  imports: [DatePipe, RouterLink],
  templateUrl: './denuncias-admin.html',
})
export class DenunciasAdmin implements OnInit {
  private readonly api = inject(DenunciasApi);
  protected readonly denuncias = signal<Denuncia[]>([]);
  protected readonly estado = signal<EstadoDenuncia>('PENDENTE');
  protected readonly pagina = signal(0);
  protected readonly carregando = signal(false);
  protected readonly analisando = signal(false);
  protected readonly falha = signal('');
  protected readonly feedback = signal('');
  protected readonly estados: { valor: EstadoDenuncia; rotulo: string }[] = [
    { valor: 'PENDENTE', rotulo: 'Pendentes' },
    { valor: 'PROCEDENTE', rotulo: 'Procedentes' },
    { valor: 'IMPROCEDENTE', rotulo: 'Improcedentes' },
  ];

  ngOnInit() { this.carregar(); }

  protected motivo(denuncia: Denuncia) {
    return motivosDenuncia.find(m => m.valor === denuncia.motivo)?.rotulo ?? denuncia.motivo;
  }

  protected filtrar(estado: EstadoDenuncia) {
    this.estado.set(estado);
    this.pagina.set(0);
    this.feedback.set('');
    this.carregar();
  }

  protected mudarPagina(pagina: number) {
    this.pagina.set(pagina);
    this.carregar();
  }

  protected async carregar() {
    this.carregando.set(true);
    this.falha.set('');
    try {
      const dados = await firstValueFrom(this.api.listar(this.estado(), this.pagina()));
      this.denuncias.set(dados);
    } catch (erro: any) {
      this.denuncias.set([]);
      this.falha.set(mensagemDeErro(erro, 'Não foi possível carregar as denúncias.'));
    } finally {
      this.carregando.set(false);
    }
  }

  protected async analisar(denuncia: Denuncia, estado: EstadoDenuncia) {
    this.analisando.set(true);
    this.falha.set('');
    this.feedback.set('');
    try {
      await firstValueFrom(this.api.analisar(denuncia.id, estado));
      this.feedback.set('Denúncia analisada.');
      await this.carregar();
    } catch (erro: any) {
      this.falha.set(mensagemDeErro(erro, 'Não foi possível analisar a denúncia.'));
    } finally {
      this.analisando.set(false);
    }
  }
}
