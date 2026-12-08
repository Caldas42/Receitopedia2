import { RankingReceitas } from './receitas/ranking-receitas';
import { Routes } from '@angular/router';
import { ReceitaDetalhe } from './receitas/receita-detalhe/receita-detalhe';
import { ReceitaFormulario } from './receitas/receita-formulario/receita-formulario';
import { ReceitaLista } from './receitas/receita-lista/receita-lista';

import { exigeAdmin, exigeSessao } from './contas/sessao-guard';
import { ContaFormulario } from './contas/conta-formulario';
import { ConfiguracoesConta } from './contas/configuracoes-conta';
import { ConfiguracoesPrivacidade } from './contas/configuracoes-privacidade';

import { DenunciasAdmin } from './denuncias/denuncias-admin';
import { CategoriasAdmin } from './receitas/categorias/categorias-admin';

import { PerfilPagina } from './pessoas/perfil-pagina';
import { PessoasPagina } from './pessoas/pessoas-pagina';
import { ChatPagina } from './comunicacao/chat-pagina';

export const routes: Routes = [
  { path: '', redirectTo: 'receitas', pathMatch: 'full' },
  { path: 'entrar', component: ContaFormulario, title: 'Entrar | Receitopédia' },
  { path: 'cadastro', component: ContaFormulario, data: { cadastro: true }, title: 'Cadastro | Receitopédia' },
  { path: 'configuracoes-conta', component: ConfiguracoesConta, canActivate: [exigeSessao], title: 'Configurações da conta | Receitopédia' },
  { path: 'configuracoes-privacidade', component: ConfiguracoesPrivacidade, canActivate: [exigeSessao], title: 'Privacidade | Receitopédia' },
  { path: 'pessoas', component: PessoasPagina, canActivate: [exigeSessao], title: 'Pessoas | Receitopédia' },
  { path: 'perfis/:id', component: PerfilPagina, title: 'Perfil | Receitopédia' },
  { path: 'mensagens', component: ChatPagina, canActivate: [exigeSessao], title: 'Mensagens | Receitopédia' },
  { path: 'denuncias', component: DenunciasAdmin, canActivate: [exigeAdmin], title: 'Denúncias | Receitopédia' },
  { path: 'categorias', component: CategoriasAdmin, canActivate: [exigeAdmin], title: 'Categorias | Receitopédia' },
  { path: 'ranking', component: RankingReceitas, title: 'Ranking | Receitopédia' },
  { path: 'receitas', component: ReceitaLista, title: 'Receitas | Receitopédia' },
  {
    path: 'minhas-receitas',
    component: ReceitaLista,
    data: { minhas: true },
    canActivate: [exigeSessao],
    title: 'Minhas Receitas | Receitopédia',
  },
  { path: 'receitas/nova', component: ReceitaFormulario, canActivate: [exigeSessao], title: 'Nova receita | Receitopédia' },
  { path: 'receitas/:id/editar', component: ReceitaFormulario, canActivate: [exigeSessao], title: 'Editar receita | Receitopédia' },
  { path: 'receitas/:id', component: ReceitaDetalhe, title: 'Receita | Receitopédia' },
];
