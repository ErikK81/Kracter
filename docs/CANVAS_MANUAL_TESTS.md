# Roteiro manual do Canvas/Dialog

Use Paper 1.21.10, cliente vanilla compativel e jogador operador.

1. Inicie o servidor e confirme `interfaces.yml`, `canvas.yml`, `themes.yml` e
   `resource-pack.yml`.
2. Execute `/kracter canvas list` e confirme os Canvas demonstrativos.
3. Execute `/kracter canvas validate` e depois
   `/kracter resourcepack export`.
4. Sem Resource Pack, execute `/kracter create`. Selecione uma raca e confirme
   que selecionar nao avanca a etapa; a confirmacao continua separada.
5. Na etapa de atributos, confirme que cada atributo aparece como um slider
   `numberRange` nativo. Teste valores iniciais, limites, reset e pontos
   restantes. O botao `Confirmar atributos` deve validar todos os sliders.
6. Em individualidades, teste selecao, remocao, requisitos, incompatibilidades
   e contador.
7. Repita com o pack carregado e confira glifo, textura, alinhamento, quebra de
   linha e sobreposicao nas escalas de GUI 2 a 5.
8. Feche com ESC e reconecte. Confirme restauracao de camera, jogador, efeitos
   temporarios e rascunho conforme as regras existentes.
9. Execute `/kracter gui preview race` e
   `/kracter canvas preview race-selection`; devem apenas inspecionar a
   configuracao.

Limitacao esperada: nao existe clique em coordenada arbitraria, posicionamento
pixel-perfect ou captura livre de mouse. A camada grafica usa texto/glifo e as
acoes continuam sendo componentes nativos do Dialog.
