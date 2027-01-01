package com.tolete.player.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.text.withStyle
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tolete.player.data.LibrarySettings
import com.tolete.player.data.SourceFolder
import com.tolete.player.ui.ChangelogEntry
import com.tolete.player.ui.MusicViewModel.AppThemeId
import com.tolete.player.ui.MusicViewModel.ShuffleType
import java.io.File

@Composable
internal fun AboutPage(onOpenChangelog: () -> Unit = {}, onOpenLicenses: () -> Unit = {}, onOpenFontCredits: () -> Unit = {}) {
    val context = LocalContext.current
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 12.dp)
    ) {
        Text(
            "Lyron Music Player",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 4.dp)
        )
        Text(
            "Versão ${com.tolete.player.data.UpdateManager.installedVersion(context)} (${com.tolete.player.data.UpdateManager.installedCode(context)})",
            fontSize = 13.sp,
            color = settingsTextColor(0.55f),
            modifier = Modifier.padding(bottom = 16.dp)
        )

        CreditLine(
            label = "Realizador do projeto",
            value = "PGCR Gui",
            isLink = true,
            onLinkClick = {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://linktr.ee/pgcrgui"))
                context.startActivity(intent)
            }
        )
        CreditLine(
            label = "Idealizador do projeto original",
            value = "Matheus França",
            isLink = true,
            onLinkClick = {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.instagram.com/matheusflm4?vrfl=MTRyaDhwNDByNzhycA=="))
                context.startActivity(intent)
            }
        )
        Column(Modifier.padding(vertical = 8.dp)) {
            Text("Beta testers", fontSize = 13.sp, color = settingsTextColor(0.55f))
            Row(Modifier.padding(top = 2.dp)) {
                Text(
                    "Gean Carlos, ",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF82B1FF),
                    textDecoration = TextDecoration.Underline,
                    modifier = Modifier.clickable {
                        val intent = Intent(
                            Intent.ACTION_VIEW,
                            Uri.parse("https://www.instagram.com/cgean0276?srtk=dG4zbDNuNm1vdXBy")
                        )
                        context.startActivity(intent)
                    }
                )
                Text(
                    "Ariel Rodrigues Pires",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF82B1FF),
                    textDecoration = TextDecoration.Underline,
                    modifier = Modifier.clickable {
                        val intent = Intent(
                            Intent.ACTION_VIEW,
                            Uri.parse("https://www.instagram.com/ariel_rodrigues147?utm_source=qr&dlrf=MTJ1ejhoOWZna2didA==")
                        )
                        context.startActivity(intent)
                    }
                )
            }
        }
        CreditLine(label = "Desenhista do ícone do app", value = "Taci")
        CreditLine(
            label = "Ícones Flutuantes, ícones do Gerenciador de Arquivos e da Tela Inicial",
            value = "Good Ware",
            isLink = true,
            onLinkClick = {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.flaticon.com/br/autores/good-ware"))
                context.startActivity(intent)
            }
        )
        CreditLine(
            label = "Ícones do Now Playing",
            value = "Magnific",
            isLink = true,
            onLinkClick = {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.flaticon.com/br/autores/magnific"))
                context.startActivity(intent)
            }
        )

        Spacer(Modifier.height(16.dp))
        
        Spacer(Modifier.height(12.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(settingsSurfaceColor(0.08f))
                .clickable { onOpenFontCredits() }
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.FontDownload, contentDescription = null, tint = settingsTextColor())
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text("Créditos das fontes", fontSize = 16.sp, fontWeight = FontWeight.Medium)
                Text("Informações legais", fontSize = 13.sp, color = settingsTextColor(0.55f))
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = settingsTextColor(0.5f))
        }

        Spacer(Modifier.height(10.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(settingsSurfaceColor(0.08f))
                .clickable { com.tolete.player.data.UpdateManager.check(context, manual = true) }
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = settingsTextColor())
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text("Verificar atualizações", fontSize = 16.sp, fontWeight = FontWeight.Medium)
                Text("Checa novas versões no GitHub Releases", fontSize = 12.sp, color = settingsTextColor(0.5f))
            }
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = settingsTextColor(0.4f)
            )
        }

        Spacer(Modifier.height(10.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(settingsSurfaceColor(0.08f))
                .clickable(onClick = onOpenChangelog)
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Info, contentDescription = null, tint = settingsTextColor())
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text("Logs de atualização", fontSize = 16.sp, fontWeight = FontWeight.Medium)
                Text("Mudanças por versão", fontSize = 12.sp, color = settingsTextColor(0.5f))
            }
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = settingsTextColor(0.4f)
            )
        }

        Spacer(Modifier.height(10.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(settingsSurfaceColor(0.08f))
                .clickable(onClick = onOpenLicenses)
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Description, contentDescription = null, tint = settingsTextColor())
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text("Licenças dos serviços", fontSize = 16.sp, fontWeight = FontWeight.Medium)
                Text("Bibliotecas e serviços usados", fontSize = 12.sp, color = settingsTextColor(0.5f))
            }
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = settingsTextColor(0.4f)
            )
        }

        Spacer(Modifier.height(16.dp))
        CreditLine(
            label = "Versões antigas do app",
            value = "MediaFire",
            isLink = true,
            onLinkClick = {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.mediafire.com/folder/o020wt1jub0sl/Lyrion_Player"))
                context.startActivity(intent)
            }
        )

        Spacer(Modifier.height(12.dp))
        Column(Modifier.padding(vertical = 8.dp)) {
            Text("Splash Screen", fontSize = 13.sp, color = settingsTextColor(0.55f))
            Text(
                "Fotos tiradas por PGCR Gui e música extraída de Diamond Rush",
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(top = 2.dp)
            )
        }

        Spacer(Modifier.height(20.dp))
        Text("Outros Projetos", fontSize = 13.sp, color = settingsTextColor(0.55f))
        Spacer(Modifier.height(8.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(settingsSurfaceColor(0.08f))
                .clickable {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/PGCR-gui/Lyron-Story-Teller"))
                    context.startActivity(intent)
                }
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Description, contentDescription = null, tint = settingsTextColor())
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text("Lyron Story Teller", fontSize = 16.sp, fontWeight = FontWeight.Medium)
                Text(
                    "Um app que fiz pra escrever e ler umas histórias duvidosas",
                    fontSize = 12.sp,
                    color = settingsTextColor(0.5f)
                )
            }
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = settingsTextColor(0.4f)
            )
        }

        Spacer(Modifier.height(20.dp))
        Row {
            Text(
                "Feito com Grok, Claude, Manus e ",
                fontSize = 14.sp,
                color = settingsTextColor(0.7f)
            )
            Text(
                "Code on the Go",
                fontSize = 14.sp,
                color = Color(0xFF82B1FF),
                textDecoration = TextDecoration.Underline,
                modifier = Modifier.clickable {
                    val intent = Intent(
                        Intent.ACTION_VIEW,
                        Uri.parse("https://appdevforall.org/code-on-the-go/")
                    )
                    context.startActivity(intent)
                }
            )
        }
    }
}



internal val changelogEntries = listOf(
   ChangelogEntry(
        code = "400",
        version = "2.0",
        changes = listOf(
            "Agora dá para transmitir para Chromecast enviando o arquivo original; DSF e áudio acima de 96 kHz são convertidos para até 96 kHz/24 bits",
            "Corrigido o botão de correção automática de tempos do editor, que deslocava linhas para o lugar errado",
            "O ajuste global de tempo do editor agora move também os tempos finais de linhas e palavras",
            "Corrigidas linhas de tradução que perdiam o tempo ao salvar no editor",
            "Corrigidas músicas duplicadas na biblioteca e registros de arquivos movidos",
            "Música aberta por fora do app agora é reconhecida na biblioteca, com o caminho real do arquivo",
            "Nova animação de letra: Balão {bal}",
            "A TV mostra o nome do app e os dados técnicos da música no Chromecast, e a letra com o receptor próprio",
            "Novo app Lyron TV para Android TV e Google TV, com capa, dados técnicos, karaokê, backing vocals, tempo da música e controle remoto, sem cadastro no Google",
            "O gerenciador de arquivos agora acessa cartões SD e armazenamentos USB",
            "Corrigida a linha anterior que reaparecia por um instante depois do backing vocal",
            "Os menus de waveform do pop-up agora seguem o visual de vidro do app",
            "Função de download de capas animadas",
            "Novo app: Lyron Toolbox, focado em converter músicas e baixar capas animadas (ainda em desenvolvimento)",
        )
    ),
   ChangelogEntry(
        code = "398",
        version = "1.8.2",
        changes = listOf(
            "Backing vocals agora aparecem sozinhos quando ainda não há linha normal ou quando ela já terminou",
            "Corrigido o parser que encerrava a linha normal assim que o backing vocal entrava",
            "Equalizador da SeekBar e das bordas com blocos que saltam e caem",
            "Cada waveform agora pode usar a cor do tema, uma cor escolhida ou o modo multicolorido, sem estilos duplicados",
            "Removida a explosão do final da animação de intervalo sem letra",
            "Corrigidas músicas que tocavam por milissegundos, paravam e voltavam ao começar",
            "Corrigido o menu de waveform do pop-up, que não deixava escolher as últimas opções",
        )
    ),
   ChangelogEntry(
        code = "397",
        version = "1.8.1",
        changes = listOf(
            "Adicionada a opção de adicionar a uma playlist no menu de seleção da fila de reprodução",
            "Nova animação de letra: Derreter {mlt}",
            "Editar uma letra não substitui mais a marca d'água; no máximo acrescenta \"Editado por\" com o seu nome",
            "Nova waveform: Líquido, na cor do tema ou em RGB, na SeekBar do Now Playing e nas bordas da tela",
            "As waveforms multicoloridas agora alternam as cores como um RGB de computador",
            "A waveform das bordas da tela não aparece mais no Now Playing, para otimizar",
        )
    ),
   ChangelogEntry(
        code = "396",
        version = "1.8",
        changes = listOf(
            "Reforçado a validação de tempos e linhas no editor, com avisos, edição manual e automática pra tempos sobrepostos",
            "Melhorada a visibilidade de caixas de timestamp do editor",
            "Corrigido erro que fazia que com letras não aparecessem no Now Playing sem fechá-lo e reabri-lo",
            "Nova animação de letras: Explosão {bst}",
            "Nova animação ociosa para letras",
            "Nova animação ociosa de tela cheia nas letras expressivas e na prévia em tela cheia do editor",
            "O efeito de Dentes de Leão {dnd} agora acompanham o tempo da letra ao invés de usar um tempo fixo",
            "Removido prefixos numéricos no compartilhamento de letras",
            "Adicionado pop up que usa as waveforms animadas da seekbar nas laterais do dispositivo",
            "Corrigido erro que impedia gravação de tags quando trocada ou adicionada foto de capa",
            "TODAS AS TELAS DO APP ESTAVAM RENDERIZANDO AO MESMO TEMPO KKKKKKKKKKKJJJKKKKKKKKKKKKKKKKKKAKKKAKKKKKKA (Isso já foi corrigido, agora as telas pausam a renderização quando não estão sendo exibidas)",
        )
    ),
   ChangelogEntry(
        code = "395",
        version = "1.7.5",
        changes = listOf(
            "Melhorias no gerenciador de espaço",
            "Wallpaper melhorado para se tornar mais abrangente (requer mais permissões)",
            "Nova skin --> MAÇÃ DE BOLSO",
            "Correção em toques fantasmas nas demais skins",
            "Adicionado navegador em gerenciador de espaço"
        )
   ),
   ChangelogEntry(
        code = "390",
        version = "O RETORNO DAS SKINS",
        changes = listOf(
            "Skin inspirada no antigo Play Music do google",
            "Skin inspirada no Apple Music chamada Maçã de Newton (você vai entender a piada)",
            "Skin NyxT de volta: Quase funcional dessa vez",
            "Correção no efeito Deslizar {sli}",
            "Adição dos novos metadados na letra compartilhadas",
            "Novos minigames: JOGO DA MEMÓRIA e QUEBRA-CABEÇA",
            "Novo efeito de palavra: CORAÇÕES FLUTUANTES {lov}.",
            "Novas waveforms.",
            "Novas formas de compartilhamento de música e letra.",
            "Novo live wallpaper simples baseado na capa da música atual.",
            "Mudanças gerais de UI.",
            "Widget de controle de wallpaper",
            "Widget de mídia"
        )
   ),
   ChangelogEntry(
        code = "381",
        version = "1.6.1",
        changes = listOf(
            "Efeitos de tela cheia agora renderizam por cima da capa",
            "Novo efeito de tela cheia: Dentes de leão {dnd}",
            "Efeito de Glitch refinado",
            "Novo efeito que une Glitch e Vidro Quebrado {bkg}",
            "Novo efeito de Glitch somente em palavra {bug}",
            "Novo efeito de água escorrendo em palavra {wat}",
            "Novas tags salvas e lidas em letras do Lyron; versão do app e duração da música",
            "Efeito de deslizar {sli} alterado",
            "Cor de palavra inativa em vídeos escurecida"
        )
   ),
   ChangelogEntry(
        code = "378",
        version = "1.6",
        changes = listOf(
            "Letras pop up agora aparecem no Visualizador em Tela Cheia",
            "Correção de efeito de sombra em letras pop up",
            "Adicionados controles de fim individuais para cada palavra do editor",
            "Animação de seekbars com waveforms alterada",
            "Correção do efeito no gerador de vídeo para que linhas sem efeito não façam o efeito reaparecer brevemente.",
            "Fade out de 400 ms dos efeitos no Now Playing quando a linha seguinte não tem efeito.",
            "Adicionado preview de linha ao clicar e segurar no botão de play numa caixa de linha do editor",
            "Clicar no botão de fechar do mini player externo agora para a música",
            "Cor dos sliders de vidro alteradas para cor padrão do tema escolhido no app",
            "Tema de seekbar baseado nos sliders de vidro do app",
            "Otimizações na exibição de letras",
            "Correções nos layouts de menus",
            "Otimizações gerais no app"
        )
   ),
   ChangelogEntry(
        code = "377",
        version = "1.5.7",
        changes = listOf(
            "Otimizações feitas na exibição de letras",
            "Correção no efeito {div}, que antes só funcionava corretamente nas letras expressivas em pop up",
            "Editor de letras mudado para que automaticamente classifique um item dividido em sílaba",
            "Sliders padrão do app substituídos por Slider de Vidro",
            "Transição entre presets e foto no Wallpaper suavizada",
            "Adicionada foto padrão para wallpaper (origem desconhecida)",
            "Novo modo de visualizador em tela cheia adicionado"
        )
   ),
   ChangelogEntry(
        code = "372",
        version = "1.4",
        changes = listOf(
            "Animações novas nas letras: Quebrar, Cair, Ascensão e Ascensão Divina (perfeita pra He'll give us what we need) (na verdade eu fiz pra ela e fodasse)",
            "Novas animações em tela cheia; Vidro Quebrado e Celestial",
            "Novo atalho do Dashboard de scrobbles no Launcher",
            "Diminuída a dependência do Last.fm (por culpa de mudanças da api do last.fm)",
            "Histórico do app atualizado com mais filtros",
            "Mudança na pill de informações técnicas quando o visualizador do ProjectM está ativo",
            "Integração da api do lrc.red pra pesquisa de letras",
            "Créditos de fontes incluídos nas letras baixadas"
        )
   ),
   ChangelogEntry(
        code = "370",
        version = "1.3",
        changes = listOf(
            "Animações novas nas letras: Esticar, sangrar e queimar (sei lá não pergunta de onde tiro essas ideias nem como vou usar isso)",
            "Novidade: Animações em tela cheia. Aplicáveis por linha, tem efeito em todas as áreas que aparecem letras",
            "Temporizador refeito: Agora o tempo é escrito manualmente, sem o teto limite de 60 minutos e podendo escolher terminar depois de um número escolhido de Músicas ou uma música determinada na fila de reprodução",
            "Correção nas Letras Expressivas",
            "Opção de ligar tradução nas letras expressivas",
            "Menu próprio pra busca de letras na Notificação de Letras Pop Up",
            "Correção de bug na inserção manual de tempo no editor de letras",
            "Preview de efeitos no editor de letras",
            "Novo modo de cor das letras de música que se baseia na capa da música em reprodução",
            "Configurações do editor de tags",
            "Nova animação ao iniciar tocar músicas no aleatório",
            "Novo som de notificação para notificações de retrospectiva",
            "Animações em tela cheia contínuas quando a mesma é usada em linhas seguidas"
        )
   ),
   ChangelogEntry(
        code = "365",
        version = "1.2",
        changes = listOf(
        "Correção dos efeitos {pop} e {des} na exibição pop up",
        "Letras pop up agora volta a aparecer dentro do app (exceto na tela do Now Playing por motivos óbvios)",
        "Letras Expressivas: Novo modo de exibição de letras pop up para letras com sincronização Palavra-por-Palavra"
        )
   ),
    ChangelogEntry(
        code = "360",
        version = "1.1",
        changes = listOf(
            "Waveforms animadas na seekbar",
            "Uma ideia que já não era boa executada terrívelmente (O wavy liquid ficou parecendo algo bem... sugestivo)",
            "Correção de bug que mutava últimos 4 segundos de alguns áudios no modo 'fidelidade de som'",
            "Correção nas configurações de borda de letras",
            "Melhorada a busca na seekbar",
            "NetEase, QQ Music e KuGou agora usados também como fontes de Tags",
            "Correção na inserção manual de tempo no editor de letras",
            "Edição de prioridade na pesquisa manual de letras",
            "Opção de busca manual nas letras pop up",
            "Outras melhorias que não me lembro"
        )
    ),
    ChangelogEntry(
        code = "357",
        version = "1.0",
        changes = listOf(
            "Refinamentos no scrobbler do app",
            "Dashboard do Last.fm com gráficos e outras informações",
            "Função nova de exportar vídeos e fotos de Retrospectiva (baseado em Last.fm e arquivos locais)",
            "Novos info cards do Last.fm, com exportação de fotos e vídeos",
            "Efeitos de vidro refinados",
            "Novo slider de A-Z com slider dedicado por letra ao deslizar para a esquerda",
            "Novo Slider Simplificado (isso aqui foi regresso, slk)",
            "Efeitos de vidro configuráveis nas configurações avançadas",
            "Novo ícone de Notificação",
            "Player externo corrigido",
            "Cores de fundo baseadas em capas de álbum agora animadas",
            "Mais presets adicionados",
            "Correção no desempenho da aba de artistas",
            "Cores flutuantes corrigidas",
            "Novo modo de tema por foto",
            "Suporte à DSF",
            "Modo de fidelidade de som: reproduz o som na maior qualidade possível (limitada pelo dispositivo e/ou DAC)",
            "Card de saída de som no Now Playing",
            "Controle de velocidade no Now Playing",
            "Nova opção para busca de letras personalizadas para o Lyron",
            "Novas configurações avançadas: escolha de pasta padrão de dados, intensidade de efeitos de vidro e Gerenciador de Espaço",
            "Novo modo de Gerenciar Espaço substituindo o Limpar dados tradicional",
            "Redesign do menu de presets",
            "Redesign de menus do app",
            "Correções no player do editor de letras",
            "Player do editor de letras separado do player principal",
            "Melhorado o modo em que presets são trocados: por tempo (padrão) ou por música, de forma aleatória ou sequencial; e também modo de filtrar por favoritos",
            "Telas de escolha de fontes melhoradas",
            "Melhoria de desempenho",
            "Correção nas exceções do separador de artistas",
            "Resultados de pesquisa aparecem com uma animação de slide",
            "Notificação do Last.fm agora some depois de 3 minutos de inatividade",
            "Novo modo de exibição de letras em pop-up",
            "Redesign do Now Playing (de noooooooooooovooo kkkkkkkkkk): o menu de presets agora fica em cima e aparece ao deslizar o botão de informações técnicas",
            "Volta da pesquisa automática, agora com mais fontes",
            "Suporte a baixar letras romanizadas no NetEase",
            "Função nova de contribuir com letras para o repositório do app (com histórico das contribuições enviadas)",
            "Estilo Wavy + Liquid adicionado à seekbar",
            "Waveform na seekbar, com escolha do desenho nas configurações do player",
            "Waveform ao cortar música, com 6 novos estilos: Pulso, Linha, Estúdio, Colinas, Espelho e Listras",
            "No cortador de trecho, tocar no meio do trecho adianta o player para aquela posição",
            "Edições automáticas de scrobble (só o primeiro artista, remover texto entre parênteses) e gerenciador de edições",
            "Histórico do Last.fm espelhado localmente: primeira/última reprodução sem consultar a API",
            "Lembretes para gerar a Retrospectiva semanal, mensal e anual",
            "Roteamento para DAC/fone USB com taxa de amostragem real (Android 14+)",
            "Otimização ao abrir o app"
        )
    ),
    ChangelogEntry(
        code = "230",
        version = "0.70",
        changes = listOf(
            "Presets adicionados no gerador de vídeo",
            "Possibilidade de gerar vídeos de músicas sem letras",
            "Animações novas nas letras",
            "Novos modos de escolha de intervalo de tempo no gerador de vídeo",
            "Scrobble no Last.fm adicionado",
            "Presets escolhidos novamente"
        )
    ),
    ChangelogEntry(
        code = "229",
        version = "0.69",
        changes = listOf(
            "Função nova: exportar vídeo",
            "Tentativa de correção em gestos de voltar",
            "Corrigido erro que impedia o uso da barra de navegação/mini-player na aba de Início",
            "Nova configuração de escolha de onde os dados são salvos"
        )
    ),
    ChangelogEntry(
        code = "227",
        version = "0.67",
        changes = listOf(
            "Nova tela de ajuda",
            "Backup revisado: agora você pode escolher o que exportar ou importar",
            "Função de importar favoritos do Last.fm",
            "Função de exportar foto das Mais Tocadas (personalizável em Aparência)",
            "Função de adicionar música à blacklist (pelo Now Playing)",
            "Retorno de fontes embutidas — agora 100% gratuitas (espero não arranjar problemas)",
            "Mudança no contador de plays — primeira vez tocada nas informações da música",
            "Fotos geradas agora podem ser salvas no dispositivo",
            "Gerenciador de arquivos integrado",
            "Organizar arquivos (renomear em massa e mover por tags)",
            "Arquivos salvos em emulated/0/Lyron",
            "Backup seletivo",
            "Novas fotos de Splash Screen",
            "Corrigido Fade in/out fora do app",
            "CrossFade",
            "DPI adaptável (ainda pode falhar em DPI muito baixa)",
            "Correções no gerador de fotos de letras"
        )
    ),

        ChangelogEntry(
            "0.60",
            "220",
            listOf(
                "Re-redesign da tela do now playing (espero que seja o último)",
                "Redesign da notificação (porque não né kkkkkkk)",
                "Letras word-by-word com animação mais suave",
                "Botão de troca de velocidade adicionado",
                "Letras word-by-word no Now Playing",
                "Sincronizador de letras agora conta com sincronizador word-by-word (apenas .elrc)",
                "Corrigido parser do ttml",
                "Seletor de cores HSV (Color Wheel)",
                "Melhoria de visibilidade nas cores das letras exportadas",
                "Corrigido layout de Favoritos, Histórico e Mais Tocadas que deixava um vão na parte inferior da página",
                "Mais opções nas Mais Tocadas (Artistas, Álbuns, Períodos de tempo)",
                "Opção de exportar top 10 mais tocadas em imagem",
                "Backup atualizado para guardar novas configurações",
                "Busca de Tags online pelo Last.fm e Deezer",
                "Nova opção de exportar presets .milk favoritos em .zip (função pensada para o dev)",
                "Removidos itens que não funcionavam porque... não funcionavam né kkkkk",
                "Novas fontes de busca de letras (KuGou, Netease, QQ Music)"
            )
        ),
        ChangelogEntry(
            "0.55",
            "215",
            listOf(
                "Mudança no layout da página de Artista",
                "Mudança em exibição de foto na lista de Artistas",
                "Aumento de limite de linhas exportáveis em foto",
                "Remoção de fontes embutidas pra evitar problemas (se 50 dólares é só pra comprar e poder usar no app, imagina se vier processo)",
                "Mudança no visualizador de letras do Now Playing e no Layout",
                "Opção de personalizar fontes de início e de foto gerada separadamente",
                "Mudanças na forma em que as letras buscadas pelo app são salvas",
                "Adicionado um formulário para relatório de bugs e sugestões de melhorias e funções",
                "Músicas em Favoritos agora selecionáveis (eu esqueci desse na última Atualização kkkkkkkkkk)",
                "Opção de marcar todas e acessar informações no menu pop-up de seleção de Músicas",
                "Melhorias na Fila de reprodução",
                "Tocar na tela durante o splash screen pula a animação",
                "animação da seekbar, sei lá, alguém me mata logo",
            )
        ),
        ChangelogEntry(
            "0.50",
            "210",
            listOf(
                "(Tentativa de) mudança no layout do Now Playing",
                "Removido notificações desnecessárias",
                "Músicas em Artista, Histórico e Mais Tocadas agora selecionáveis",
                "Mais informações sobre arquivos de música",
                "Letras simples agora exibidas em Tela Cheia (sim isso não tava antes lkkkkkkkkk)",
                "Suporte à edição e sincronização de .lrc",
                "Botão de exclusão no menu do now playing",
                "Melhoria no menu de escolha de presets",
                "Correções gramáticas no campo de busca de letras",
                "Opção de gerar fotos ao compartilhar trechos de letra de Música (experimental)",
                "Novos métodos de pesquisa automática de imagem de artista"
            )
        ),
       ChangelogEntry(
            "0.45",
            "200",
            listOf(
                "Tela não apaga mais no Now Playing e na letra em tela cheia",
                "Verificação automática de atualizações no GitHub ao abrir o app",
                "Download e instalação do APK direto pelo app",
                "Pop-up com as novidades aparece automaticamente após atualizar",
                "Seletor de pastas via SAF na opção de BlackList",
                "Ícones flutuantes em tela de pesquisa",
                "Animação de scroll em troca de abas (meh)",
                "FINALMENTE corrigido comportamento da barra de presets que não mostrava o nome correto na troca automática"
            )
        ),
          ChangelogEntry(
            "0.44.2",
            "199",
            listOf(
            "Corrigido a duração da animação de desfavoritar",
            "Álbuns com vários discos agora apresenta divisão de discos",
            "Seção com todas as músicas agora disponível abaixo dos álbuns na página de Artista",
            "Seletor de tom e transparência de menu em Now Playing e Informações técnicas (ainda tá um tolete)"
            )
        ),
           ChangelogEntry(
            "0.44.1",
            "198",
            listOf(
            "Opção \"Desmarcar Todas\" agora funcional",
            "Correção de Ícones Flutuantes em Configurações",
            "Mudança no Layout do Now Playing com nova aparência para os botões",
            "Adicionada função de BlackList (Ainda incompleta)"
            )
        ),
           ChangelogEntry(
            "0.44",
            "197",
            listOf(
                "Novos ícones flutuantes na tela de configurações (Que não funcionaram kkkkkkkk)",
                "Novos ícones e layout ajustado no Now Playing (Que também não funcionaram kkkkkkkkk)",
                "Removida subconfiguração duplicada de fonte das letras; mantido apenas Visualizador de legendas",
                "Opção \"Desmarcar Todas\" no menu de seleção de músicas (Advinha só? Não funcionoukkkkkkkkkkkkk)",
                "Edição em lote: campos Gênero, Ano, Total de Faixas e Total de discos",
                "Botões Tocar todas e Aleatório na página do artista"
            )
        ),
       ChangelogEntry(
            "0.43.3",
            "196",
            listOf(
            "Corrigido comportamento de arrastar em fila de reprodução",
            "Opção de organizar e deletar playlists adicionada",
            "Corrigido a opção de editar foto em tags"
            )
        ),
       ChangelogEntry(
            "0.43.2",
            "195",
            listOf(
                "As músicas selecionadas agora entram na fila de reprodução ou em Playlists na ordem que são selecionadas",
                "Retiradas duplicats de título \"Início\" e \"Favoritas\" de Playlists",
                "Corrigido bug que impedia de salvar Playlists",
                "Corrigidas importação e exportação de Playlists"
            )
        ),
        ChangelogEntry(
            "0.43.1",
            "194",
            listOf(
                "Bug corrigido - Equalizador finalmente funcional",
                "Animação de ícones flutuantes melhorada e otimizada",
                "Layout dos botões do menu inicial alterado",
                "Revisão humana do log de atualizações (finalmente né kkkkkk)"
            )
        ),
        ChangelogEntry(
            "0.43",
            "193",
            listOf(
                "Layout da aba Início redesenhado com botões liquid glass com ícones",
                "Ícones flutuantes no fundo das telas abas principais com opção de ativar/desativar em Aparência",
                "Fontes do Player e das letras agrupadas em submenu em Aparência",
                "Seletor de cor do tema dinâmico agora usa sistema hexadecimal",
                "Caixa de ajuda atualizada com instruções úteis: fontes, presets .milk e gestos no Now Playing (Precisa de melhorias futuras)",
                "Correção de crash ao compartilhar trecho de letra na tela de letras em tela cheia",
                "Botão que redireciona para a página do github para checar atualizações",
                "Equalizador refeito do zero"
            )
        ),
        ChangelogEntry(
            "0.42",
            "192",
            listOf(
                "Equalizador redesenhado no estilo liquid glass (que já nasceu defasado kkkkkkkk)",
                "Opção de trocar foto no editor de tags (não funciona ainda)",
                "Compartilhar trechos de letra (somente em texto por enquanto)",
                "Otimizações internas para melhor navegação entre códigos da tela de configurações (pra mim e pra quem quiser mexer no código fonte)",
                "Visualizer: opção de mudar de música aleatoriamente no intervalo configurado e opção de trocar preset com a mudança de música",
                "Seleção de cores com espectro RGB (HSV) nas opções de cor (defasou rápido kkkkkkk)"
            )
        ),
        ChangelogEntry(
            "0.41",
            "191",
            listOf(
                "Mudanças no visual liquid glass",
                "Ajustes de estabilidade e performance",
                "Correções diversas de UI e biblioteca",
            )
        ),
        ChangelogEntry(
            "0.40",
            "190",
            listOf(
                "Removida a skin NyxT e toda a opção de Skins do app (Só tava quebrando)",
                "Removida a opção \"Visualizer\" do menu de três pontos do Now Playing (Agora acessível por submenu próprio)",
                "Opção de adicionar foto de artista manualmente",
                "Infos de artistas (manuais e automáticas) agora são salvas",
                "Preview de letras no buscador manual",
                "Animação de letras karaokê aprimorada (ainda tá um tolete)",
                "Trocador de presets abaixo da capa; troca manual aleatória; nome correto",
                "Texto de artista/álbum expansível ao toque",
                "Scroll na tela do artista também move foto e bio (inacreditável que isso não tava antes kkkkkkk)",
                "Bug corrigido na fila de reprodução; adicionar duplicata não faz mais crashar",
                "Backup em ZIP com mais preferências e dados do usuário",
                "Barra de abas minimiza/maximiza com gesto de scroll"
            )
        ),
        ChangelogEntry(
            "0.37",
            "187",
            listOf(
                "Visualizer: troca de presets por gestos (deslizar esquerda/direita na capa); chip simplificado com nome + favoritar",
                "Gestos: deslizar para baixo desbloqueia preset; para cima bloqueia",
                "API Wikidata/Wikimedia: foto e biografia na tela do artista; info do álbum abaixo dos artistas (editável manualmente)",
                "Cor padrão do tema dinâmico configurável em Aparência (quando nenhuma música está tocando)",
                "Layout da tela de álbum ajustado com seção de informações do Wikidata"
            )
        ),
        ChangelogEntry(
            "0.36",
            "186",
            listOf(
                "Suporte à codec ALAC no aplocativo",
                "Caixa liquid glass no Now Playing com preset atual, favoritar e anterior/próximo; toque abre a lista",
                "Contagem de plays só após atingir percentual da faixa (70–100%, ajustável em Configurações › Player)",
                "Mais Tocadas mostra o número de plays ao lado de cada música"
            )
        ),
        ChangelogEntry(
            "0.35",
            "185",
            listOf(
                "Correção do seekbar: arrastar a barra de progresso agora busca corretamente a posição",
                "Botão para embaralhar todas as músicas e iniciar reprodução na aba Todas",
                "Tema AMOLED (preto puro) para a skin Ly's Place",
                "Histórico de reprodução com contagem de plays (Mais Tocadas e Últimas Reproduzidas)",
                "Aba Playlists removida da navegação principal",
                "Nova aba Início na skin Ly's Place: Mais Tocadas, Últimas, Playlists, Favoritas (feiiiii kkkkkkkkkkkkkkkkkk)",
                "Now Playing: caixa liquid glass com preset do visualizer, favoritar preset, anterior/próximo; toque abre lista",
                "Removido o link do meu perfil do AO3 (não sei o que eu tava pensando na hora que incluí isso kkkkkkk)"
            )
        ),
        ChangelogEntry(
            "0.30",
            "182",
            listOf(
                "Álbuns mesclados quando têm o mesmo nome e o mesmo artista do álbum nas tags",
                "Animações de favoritar/desfavoritar no Now Playing substituídas por GIFs",
                "Renderizar e exportar vídeo .mp4 no Now Playing (quebradaço, ideia abandonada por enquanto)",
                "Fila de reprodução redesenhada no estilo liquid glass com capa borrada de fundo (Precisa de correção) ",
                "Menu de multi-seleção: renomear arquivos em lote por tags (padrões editáveis)",
                "Abertura de músicas a partir de outros apps com miniplayer (por enquanto tá um tolete lkkkkk)"
            )
        ),
        ChangelogEntry(
            "0.26",
            "178",
            listOf(
                "Contraste corrigido nos diálogos Buscar letra e Informações técnicas (demorei até pra corrigir isso kkkkkkkkk)",
                "Campos de texto na Biblioteca com fonte clara em fundo escuro (outro que demorei corrigir)",
                "Botão para atrasar/adiantar todas as letras em ms na tela de sincronização",
                "Presets .milk embutidos no app (adicionarei mais no futuro quando tiver uma lista mais enxuta e curada)",
                "Menu Visualizer no Now Playing: lista de presets, favoritos no topo, auto-scroll ao preset atual",
                "Gestos no Now Playing: deslizar para cima bloqueia o preset (ícone cadeado); deslizar para a esquerda (era pra ser deslizar pra baixo mas ferrei completamente com isso na época kkkkkkkkkkkk) desbloqueia",
                "Animações mais suaves ao deslizar músicas na fila atual (mas ainda quebradas)",
                "Visualizador para de renderizar ao pausar; sincronia e precisão melhoradas (eu acho)",
            )
        ),
        ChangelogEntry(
            "0.25",
            "177",
            listOf(
                "Implementação experimental do projectM",
                "O projeto agora está no github ʕ•̫͡•ʔ",
            )
        ),
        ChangelogEntry(
            "0.20",
            "170",
            listOf(
                "Transições ao trocar de tela (Tava um tolete seco antes kkkkkkk)",
                "Scan em segundo plano por novas músicas",
                "Opção para desativar completamente a tela de splash (Mas eu sei que você não vai querer fazer isso :)",
                "Fade in/out ao reproduzir/pausar (preciso de corrigir)",
                "Navegação por gestos (deslizar esquerda/direita) para trocar abas na tela principal",
                "BitDepth nas informações técnicas do Now Playing",
                "Ícones de codec (MP3, FLAC, AAC, etc.) no lugar dos nomes de texto",
                "Fonte KOMIKABB removida (estava quebrada)",
                "Edição de tags em lote (Artista, Álbum, Artista do Álbum) no menu de multi-seleção",
                "Submenu de licenças dos serviços na tela de créditos",
                "Links extras e seção Splash Screen na tela de créditos",
                "Otimizações: contador de scan menos agressivo, álbuns calculados em background, keys nas listas Lazy, fade cancelado ao pular faixa"
            )
        ),
        ChangelogEntry(
            "New Glass!",
            "157",
            listOf(
                "Barra de navegação da skin Ly's Place com indicador deslizável de vidro (liquid glass)",
                "Efeitos liquid glass do app refinados",
                "Indicador animado com spring bounce ao trocar de aba (talvez eu mude depois)"
            )
        ),
        ChangelogEntry(
            "0.10",
            "150",
            listOf(
                "Sincronizador de letras movido para o editor de tags (edita letras embutidas no arquivo)",
                "Modo simples do sincronizador: uma única caixa de texto; linhas viram caixas no modo sincronizado",
                "Miniplayer do sincronizador: botões −10s e +10s no lugar de anterior/próxima",
                "Página de artista: grade de álbuns, contagem de músicas e duração total",
                "Página de álbum: capa grande com fade, Reproduzir/Shuffle, artistas clicáveis e lista de faixas"
            )
        ),
        ChangelogEntry(
            "0.9",
            "145",
            listOf(
                "Animação da capa no Now Playing: próxima rola da direita para a esquerda; anterior da esquerda para a direita",
                "Pacote de fontes embutidas para player e legendas",
                "Splash screen com cor e fonte aleatórias a cada abertura",
                "Submenu de logs de atualização em Sobre"
            )
        ),
        ChangelogEntry(
            "0.8",
            "142",
            listOf(
                "Daqui pra trás eu não lembro kkkkkkkkkk"
            )
        )
    )

@Composable
internal fun ChangelogPage() {
    val entries = changelogEntries
    val context = LocalContext.current
    val secretPrefs = remember(context) {
        context.getSharedPreferences("tolete", android.content.Context.MODE_PRIVATE)
    }
    var newGlassTapCount by remember(secretPrefs) {
        mutableIntStateOf(secretPrefs.getInt("secret_new_glass_157_taps", 0))
    }
    var retornoSkinsTapCount by remember(secretPrefs) {
        mutableIntStateOf(secretPrefs.getInt("secret_return_skins_390_taps", 0))
    }
    LazyColumn(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        items(entries) { e ->
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(settingsSurfaceColor(0.08f))
                    .border(1.dp, settingsDividerColor(0.12f), RoundedCornerShape(16.dp))
                    .then(
                        if (e.version == "New Glass!" && e.code == "157") {
                            Modifier.clickable(interactionSource = null, indication = null) {
                                if (!secretPrefs.getBoolean(SecretFeature.ANIMATED_COVER.preferenceKey, false)) {
                                    newGlassTapCount = (newGlassTapCount + 1).coerceAtMost(12)
                                    secretPrefs.edit()
                                        .putInt("secret_new_glass_157_taps", newGlassTapCount)
                                        .apply()
                                    if (newGlassTapCount >= 12) {
                                        SecretFeatureRegistry.unlock(context, SecretFeature.ANIMATED_COVER)
                                    }
                                }
                            }
                        } else if (e.version == "O RETORNO DAS SKINS" && e.code == "390") {
                            Modifier.clickable(interactionSource = null, indication = null) {
                                if (!secretPrefs.getBoolean(SecretFeature.LRC_TO_ASS.preferenceKey, false)) {
                                    retornoSkinsTapCount = (retornoSkinsTapCount + 1).coerceAtMost(12)
                                    secretPrefs.edit()
                                        .putInt("secret_return_skins_390_taps", retornoSkinsTapCount)
                                        .apply()
                                    if (retornoSkinsTapCount >= 12) {
                                        SecretFeatureRegistry.unlock(context, SecretFeature.LRC_TO_ASS)
                                    }
                                }
                            }
                        } else Modifier
                    )
                    .padding(16.dp)
            ) {
                Text(
                    "${e.version}  ·  code ${e.code}",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = settingsTextColor()
                )
                Spacer(Modifier.height(8.dp))
                e.changes.forEach { change ->
                    Row(Modifier.padding(vertical = 3.dp)) {
                        Text("•  ", color = settingsTextColor(0.5f), fontSize = 14.sp)
                        Text(emphasizeCaps(change, MaterialTheme.colorScheme.primary), color = settingsTextColor(0.85f), fontSize = 14.sp)
                    }
                }
            }
        }
    }
}

internal data class ChangelogEntry(val version: String, val code: String, val changes: List<String>)

private val capsRun = Regex("\\p{Lu}{2,}(?: \\p{Lu}{2,})*")

/**
 * Trechos em MAIÚSCULAS (ex.: "MINIJOGOS", "LYRON WALLPAPER") ficam em negrito, na cor de destaque
 * do tema, para servir de título dentro de um item do changelog.
 */
internal fun emphasizeCaps(text: String, accent: Color): androidx.compose.ui.text.AnnotatedString =
    androidx.compose.ui.text.buildAnnotatedString {
        var last = 0
        for (m in capsRun.findAll(text)) {
            append(text.substring(last, m.range.first))
            withStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.Bold, color = accent)) { append(m.value) }
            last = m.range.last + 1
        }
        append(text.substring(last))
    }


@Composable
internal fun LicensesPage() {
    val licenses = listOf(
        "AndroidX / Jetpack Compose" to "Apache License 2.0",
        "Media3 (ExoPlayer)" to "Apache License 2.0",
        "Coil" to "Apache License 2.0",
        "jaudiotagger" to "LGPL 2.1 / Apache 2.0",
        "projectM" to "LGPL 2.1",
        "Milkdrop (preset format / community presets)" to "Public domain / author licenses",
        "Kotlin Coroutines" to "Apache License 2.0",
        "Material Icons" to "Apache License 2.0",
        "Palette" to "Apache License 2.0"
    )
    LazyColumn(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        items(licenses) { (name, license) ->
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(settingsSurfaceColor(0.08f))
                    .padding(16.dp)
            ) {
                Text(name, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                Text(license, fontSize = 13.sp, color = settingsTextColor(0.55f), modifier = Modifier.padding(top = 4.dp))
            }
        }
    }
}

@Composable
internal fun CreditLine(
    label: String,
    value: String,
    isLink: Boolean = false,
    onLinkClick: (() -> Unit)? = null
) {
    Column(Modifier.padding(vertical = 8.dp)) {
        Text(label, fontSize = 13.sp, color = settingsTextColor(0.55f))
        if (isLink && onLinkClick != null) {
            Text(
                value,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF82B1FF),
                textDecoration = TextDecoration.Underline,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .clickable(onClick = onLinkClick)
            )
        } else {
            Text(
                value,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}




@Composable
internal fun FontCreditsPage() {
    data class FontCredit(val name: String, val author: String, val license: String, val notes: String)
    val fonts = listOf(
        FontCredit(
            "Shareit",
            "Khurasan (Khurasan Studio)",
            "Gratuita para uso pessoal e comercial (conforme pacote Creative Fabrica / autor)",
            "Contato: khurasantype@gmail.com · khurasanstudio.com"
        ),
        FontCredit(
            "JuliaMetal Regular",
            "cormullion",
            "Fonte gratuita (conforme readme do pacote)",
            "Artista da comunidade Julia; materiais em cormullion/graphics no GitHub"
        ),
        FontCredit(
            "Buba Outline",
            "Genilson L. Santos",
            "Fonte gratuita",
            "Perfil referido: https://flic.kr/ps/2aCSKi"
        ),
        FontCredit(
            "Grim Creeper",
            "Chad Savage (Sinister Fonts)",
            "Gratuita para uso pessoal e comercial",
            "https://www.sinisterfonts.com · savage@sinistervisions.com"
        ),
        FontCredit(
            "Pixelise",
            "Galathée L'Escargot",
            "Uso livre; não associar o nome do autor ao conteúdo do texto",
            "Crédito opcional ao nome artístico Galathée L'Escargot"
        ),
        FontCredit(
            "Ryga",
            "GGBotNet",
            "SIL Open Font License 1.1 (OFL)",
            "Copyright © 2025 GGBotNet · https://ggbot.net · Nome reservado “Ryga”"
        ),
        FontCredit(
            "Terminal 16 Unicode",
            "artdzyk",
            "Fonte gratuita (conforme readme do pacote)",
            "Informações adicionais limitadas no pacote"
        ),
        FontCredit(
            "Better VCR",
            "Domínio público / comunidade",
            "GPL / OFL (domínio público conforme readme)",
            "Conforme readme incluso no pacote"
        ),
        FontCredit(
            "Matcha Style",
            "Khurasan (Khurasan Studio)",
            "100% gratuita para uso pessoal e comercial",
            "hi@khurasanstudio.com · www.khurasanstudio.com"
        ),
        FontCredit(
            "Gak Tahu",
            "Khurasan (Khurasan Studio)",
            "100% gratuita para uso pessoal e comercial",
            "khurasantype@gmail.com · www.khurasanstudio.com"
        ),
    )
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Text(
            "Fontes embutidas",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Text(
            "Disponíveis em Aparência → Fontes. Respeite a licença de cada autor.",
            fontSize = 13.sp,
            color = settingsTextColor(0.55f),
            modifier = Modifier.padding(bottom = 16.dp)
        )
        fonts.forEach { f ->
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(settingsSurfaceColor(0.07f))
                    .padding(14.dp)
            ) {
                Text(f.name, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Text("Autor: ${f.author}", fontSize = 13.sp, color = settingsTextColor(0.8f), modifier = Modifier.padding(top = 6.dp))
                Text("Licença: ${f.license}", fontSize = 13.sp, color = settingsTextColor(0.75f), modifier = Modifier.padding(top = 4.dp))
                Text(f.notes, fontSize = 12.sp, color = settingsTextColor(0.5f), modifier = Modifier.padding(top = 4.dp))
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}
