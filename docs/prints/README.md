# Prints das telas

Capturas geradas em 06/11/2026.

- **App (`app/`):** modo mock, com os dados de demonstração, renderizado com Robolectric (tela de 393×851 dp).
- **Área do administrador no app (`app/15` a `app/24`):** modo mock, renderizada com Robolectric em 29/11/2026.
- **Página web do administrador (`admin/`):** versão anterior, removida do back em 29/11/2026. Capturada no Chrome, com a API ligada a um Oracle de teste com dados de exemplo.

## App Android

| Arquivo | Tela | Requisitos |
|---|---|---|
| [01-login.png](app/01-login.png) | Login | RF02 |
| [02-cadastro.png](app/02-cadastro.png) | Cadastro | RF01 |
| [03-inicio.png](app/03-inicio.png) | Início com a próxima reserva | RF05 |
| [04-nova-reserva.png](app/04-nova-reserva.png) | Nova reserva: calendário e horários | RF03 |
| [05-nova-reserva-resumo.png](app/05-nova-reserva-resumo.png) | Nova reserva: resumo e confirmação | RF04 |
| [06-reservas-futuras.png](app/06-reservas-futuras.png) | Reservas futuras | RF06 |
| [07-confirmar-cancelamento.png](app/07-confirmar-cancelamento.png) | Confirmação de cancelamento | RF07 |
| [08-reservas-passadas.png](app/08-reservas-passadas.png) | Reservas passadas (situação "Concluída") | RF06 |
| [09-perfil.png](app/09-perfil.png) | Perfil e "Sair da conta" | RF08, RF09 |
| [10-sessao-expirada.png](app/10-sessao-expirada.png) | Volta ao login com "Sessão expirada. Entre novamente." | RF11 |

## Área do administrador no app (29/11/2026)

Capturas do modo mock com a conta `admin@teste.com`, renderizadas com Robolectric no mesmo tamanho das telas acima. Tema Material 3; as duas últimas mostram o tema escuro.

| Arquivo | Tela | Requisitos |
|---|---|---|
| [15-admin-painel.png](app/15-admin-painel.png) | Painel: acessos dos últimos 7 dias por situação, usuários e acessos recentes | RF11, RF12 |
| [16-admin-historico.png](app/16-admin-historico.png) | Histórico de acessos com filtros de período, usuário e situação | RF10, RF11, RF12 |
| [17-admin-detalhes-acesso.png](app/17-admin-detalhes-acesso.png) | Detalhes de um acesso: entrada, saída "Não registrada", validade e encerramento | RF11, RF12 |
| [18-admin-filtro-usuario.png](app/18-admin-filtro-usuario.png) | Escolha do usuário no filtro, com busca | RF12 |
| [19-admin-historico-usuario.png](app/19-admin-historico-usuario.png) | Histórico filtrado por usuário (Ana Silva em dois aparelhos) | RF10, RF11, RF12 |
| [20-admin-sem-resultados.png](app/20-admin-sem-resultados.png) | "Nenhum acesso encontrado para os filtros informados" | RF12 |
| [21-admin-usuarios.png](app/21-admin-usuarios.png) | Contas cadastradas, com perfil e busca | RF12 |
| [22-admin-conta.png](app/22-admin-conta.png) | Conta do administrador e "Sair da conta" | RF09, RF11 |
| [23-admin-painel-escuro.png](app/23-admin-painel-escuro.png) | Painel no tema escuro | RF12 |
| [24-admin-historico-escuro.png](app/24-admin-historico-escuro.png) | Histórico no tema escuro | RF12 |

## Área do administrador (web, versão anterior)

A página web abaixo foi substituída pela área do administrador no app e removida do back em 29/11/2026. Os prints ficam como registro da versão anterior.

| Arquivo | Tela | Requisitos |
|---|---|---|
| [11-admin-entrar.png](admin/11-admin-entrar.png) | Entrada do administrador | RF12 |
| [12-admin-acesso-restrito.png](admin/12-admin-acesso-restrito.png) | Cliente tentando entrar: "Acesso restrito ao administrador." | RF12 |
| [13-admin-historico.png](admin/13-admin-historico.png) | Histórico com as três situações: em aberto, saída confirmada e expirada | RF10, RF11, RF12 |
| [14-admin-filtro-usuario.png](admin/14-admin-filtro-usuario.png) | Histórico filtrado por usuário (Ana Silva em dois aparelhos) | RF10, RF11, RF12 |

Os nomes, e-mails e CPFs são fictícios.
