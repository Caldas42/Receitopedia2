import { Component, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TagsReceita } from '../categorias/tags-receita';
import { caminhoFoto, formatarTempo, ReceitaResumo } from '../receita-api';

@Component({
  selector: 'app-receita-cartoes',
  imports: [RouterLink, TagsReceita],
  templateUrl: './receita-cartoes.html',
})
export class ReceitaCartoes {
  readonly receitas = input.required<ReceitaResumo[]>();
  readonly destino = input('/receitas');
  protected readonly caminhoFoto = caminhoFoto;
  protected readonly formatarTempo = formatarTempo;
}
