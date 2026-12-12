# Lyron-Music-Player
A evolução do Tolete Music Mobile

**Aviso:** isso aqui é puro AI Slop então se tu é contra vibe coding só passa longe blz



# Beleza, mas o que é?
 Como eu gosto de resumir, é um player de música rico em funções e milionário em bugs.

 Basicamente, nesse app eu tentei reunir tudo que eu gosto:
- scrobbles
- áudio hi-fi
- áudio DSF
- visualizer de arquivos .milk
- visuais adaptativos à capas
- letras word-by-word
- editor e sincronizador de letras
- minijogos musicais de capa e letra
- um organizador de arquivos por tags
- um gerador de vídeos com letras
- gerador de retrospectivas por scrobbles e histórico local
- separador de tags na biblioteca
- gerador de cards pra compartilhar músicas
- opção de carregar fontes personalizadas



# Scrobbles
 Atualmente, o app tem suporte a enviar scrobbles pro last.fm e salvar em um arquivo csv local, com opção de automaticamente editar scrobbles antes de enviar, manualmente ou automaticamente.
<img width="1268" height="2037" alt="1000200567" src="https://github.com/user-attachments/assets/4ad624ba-5e28-46ed-9c06-0b6b268575e2" />
**Aviso:** *O app não tem chave api própria, sendo necessária inserir a própria do usuário.*



# Áudio hi-fi
 O app reproduz som hi-fi utilizando de funções do próprio android que não são utilizadas por padrão.
<img width="954" height="1669" alt="1000200568" src="https://github.com/user-attachments/assets/ceb9490d-ab73-401b-9a64-55d23cc9bba1" />
*Função disponível somente pra android 14 ou superior. Atualmente só disponível em dispositivos DAC.*



# Áudio DSF
 O player reconhece arquivos `.dsf`, lê suas tags e decodifica o fluxo DSD para PCM usando o decoder FFmpeg já fornecido no projeto. Uma ponte JNI incluída no app configura a taxa e o layout de canais necessários para iniciar o decoder DSD. Para o DSF, o renderer seleciona PCM16 para que o downmix e o filtro FIR ocorram antes da saída Android. O PCM resultante é filtrado e convertido para a maior taxa compatível que a rota anuncia, respeitando a taxa preferida quando ela está disponível. Em Android 14 (API 34) ou superior, com um DAC USB que anuncie e aceite os atributos de mixer solicitados, o app também pede ao sistema que configure o mixer USB para essa taxa. Em versões anteriores, a taxa física do mixer USB é controlada pelo Android/HAL e o app não pode garantir que deixe de aparecer como 48 kHz. DACs/aparelhos que não publicam ou recusam formatos também podem permanecer na taxa padrão. DSF não usa bit-perfect porque o fluxo DSD é decodificado para PCM; não é reprodução DSD nativa/DoP. Conteúdo multicanal é downmixado para estéreo quando a rota não anuncia suporte compatível.



# Visualizador de Arquivos .milk
 O app também conta com ProjectM nativo, contando com arquivos .milk embutidos e possibilade de importar arquivos.

https://github.com/user-attachments/assets/7f7a1196-c542-4e44-a9b6-a0571c95f796





# Visuais Adaptativos à Capas
Autoexplicativo

https://github.com/user-attachments/assets/919bfd41-5224-49da-b957-dbb16731df9c



# Letras word-by-word
 O app também tem suporte à parsers elrc e ttml, com efeitos únicos do app (elrc+); tem suporte à várias fontes de pesquisa de letras

https://github.com/user-attachments/assets/65f0db97-b9cb-4fd2-ae3b-590107f87db1

*Demonstração dos efeitos Sumir {ded} e Arco-Íris {rnb}; há outros efeitos no app, além de efeitos em tela cheia, incluindo Glitch ({glc}).*



# Editor e Sincronizador de Letras
 Tem um editor de letras próprio onde é possível sincronizar a letra manualmente ou clicando no relógio pra pegar o tempo, além de Local pra adicionar tradução e selecionar efeitos.

https://github.com/user-attachments/assets/ba33170e-1bbc-458c-b07c-4b2e3a126aa7



# Minijogos musicais
 A Home inclui a entrada “Jogos de música”, com dois jogos locais: adivinhar o álbum pela capa pixelada (dicas e etapas de revelação custam pontos) e adivinhar a faixa por linhas de uma letra incorporada ou sidecar, com até cinco tentativas. O segundo jogo só utiliza letras já disponíveis na biblioteca e não faz buscas na internet.



# Organizador de Arquivos por Tags
 Uma função do app que move arquivos baseado em suas tags.
<img width="1268" height="544" alt="1000200589" src="https://github.com/user-attachments/assets/47b7f8a3-7c31-4dc3-bedd-e6e97bb77d69" />



# Gerador de vídeos
 Gera um vídeo da música escolhida com ou sem letras, usando de fundo a capa da música borrada ou um preset .milk.

https://github.com/user-attachments/assets/5d5b3fb9-edef-4cc0-b652-90bf22419c33

https://github.com/user-attachments/assets/91649dd5-f56e-478f-a980-e96104349b66



# Gerador de Retrospectivas
 Gera 10 vídeos de retrospectivas inspirados no Rewind e Wrapped

https://github.com/user-attachments/assets/7140a9ec-5f7a-47b6-abb6-d328fd9b8c06
