package br.com.controle.tcl

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.controle.tcl.protocol.TvRemote
import java.util.concurrent.Executors

private val Ink=Color(0xFF10131B); private val Panel=Color(0xFF1A1F2B); private val Accent=Color(0xFF9AA7FF); private val Muted=Color(0xFFA7ADBB)
class MainActivity:ComponentActivity(){ override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState); val remote=TvRemote(applicationContext); setContent { MaterialTheme(colorScheme=darkColorScheme(primary=Accent,background=Ink,surface=Panel)){ RemoteHome(remote) } } } }
@Composable private fun RemoteHome(remote:TvRemote){
    var show by remember{mutableStateOf(false)}; var ip by remember{mutableStateOf("")}; var code by remember{mutableStateOf("")}; var connected by remember{mutableStateOf(false)}; var status by remember{mutableStateOf("Adicione sua TV para começar")}; var busy by remember{mutableStateOf(false)}; val scope=rememberCoroutineScope()
    Surface(Modifier.fillMaxSize(),color=Ink){ Column(Modifier.fillMaxSize().systemBarsPadding().padding(horizontal=22.dp,vertical=12.dp),horizontalAlignment=Alignment.CenterHorizontally){
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween){Column{Text("CONTROLE TCL",color=Muted,fontSize=12.sp,fontWeight=FontWeight.Bold,letterSpacing=2.sp);Text("Android TV",color=Color.White,fontSize=25.sp,fontWeight=FontWeight.SemiBold)}; IconButton(onClick={show=true}){Icon(Icons.Default.Add,"Adicionar TV",tint=Accent)}}
        Spacer(Modifier.height(16.dp)); Card(colors=CardDefaults.cardColors(containerColor=Panel),shape=RoundedCornerShape(18.dp),modifier=Modifier.fillMaxWidth()){Row(Modifier.padding(16.dp),verticalAlignment=Alignment.CenterVertically){Box(Modifier.size(10.dp).background(if(connected)Color(0xFF66D19E) else Color(0xFFFFB74D),CircleShape));Spacer(Modifier.width(10.dp));Column(Modifier.weight(1f)){Text(if(connected)"TV conectada" else "TCL Android TV",color=Color.White,fontWeight=FontWeight.Medium);Text(status,color=Muted,fontSize=12.sp)};TextButton(onClick={show=true}){Text(if(connected)"Trocar" else "Parear")}}}
        Spacer(Modifier.height(16.dp));Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly){Action(Icons.Default.PowerSettingsNew,"Power"){remote.key(26)};Action(Icons.Default.VolumeDown,"Volume −"){remote.key(25)};Action(Icons.Default.VolumeUp,"Volume +"){remote.key(24)};Action(Icons.Default.VolumeOff,"Mudo"){remote.key(164)}}
        Spacer(Modifier.height(16.dp));Box(Modifier.size(250.dp).background(Panel,CircleShape),contentAlignment=Alignment.Center){Column(horizontalAlignment=Alignment.CenterHorizontally){Action(Icons.Default.KeyboardArrowUp,"Cima"){remote.key(19)};Row(verticalAlignment=Alignment.CenterVertically){Action(Icons.Default.KeyboardArrowLeft,"Esquerda"){remote.key(21)};FilledIconButton(onClick={remote.key(23)},modifier=Modifier.padding(8.dp).size(82.dp),shape=CircleShape,colors=IconButtonDefaults.filledIconButtonColors(containerColor=Color(0xFF35405A))){Text("OK",fontWeight=FontWeight.Bold)};Action(Icons.Default.KeyboardArrowRight,"Direita"){remote.key(22)}};Action(Icons.Default.KeyboardArrowDown,"Baixo"){remote.key(20)}}}
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly){TextButton(onClick={remote.key(4)}){Text("Voltar",color=Muted)};TextButton(onClick={remote.key(3)}){Text("Início",color=Muted)};TextButton(onClick={remote.key(82)}){Text("Menu",color=Muted)}}
        Spacer(Modifier.weight(1f));Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly){Action(Icons.Default.SkipPrevious,"Anterior"){remote.key(88)};Action(Icons.Default.PlayArrow,"Play/Pause"){remote.key(85)};Action(Icons.Default.SkipNext,"Próximo"){remote.key(87)};Action(Icons.Default.Keyboard,"Teclado"){remote.key(84)}}
    } }
    if(show) AlertDialog(onDismissRequest={show=false},title={Text(if(code.isEmpty())"Parear com a TV" else "Digite o código da TV")},text={Column{Text(if(code.isEmpty())"Celular e TV devem estar na mesma rede Wi‑Fi. Informe o IP da TV.") else "A TV mostra um código de 6 caracteres. Digite-o aqui.",color=Muted);Spacer(Modifier.height(12.dp));OutlinedTextField(value=ip,onValueChange={ip=it},label={Text("IP da TV")},placeholder={Text("192.168.1.25")},singleLine=true);if(code.isNotEmpty())OutlinedTextField(value=code,onValueChange={code=it.uppercase().filter{c->c.isDigit()||c in 'A'..'F'}.take(6)},label={Text("Código de pareamento")},singleLine=true)}},confirmButton={TextButton(enabled=!busy,onClick={if(code.isEmpty()){busy=true; Executors.newSingleThreadExecutor().execute{try{remote.beginPair(ip.trim());runOnUiThread{code=" ";status="Digite o código mostrado na tela da TV"}}catch(e:Exception){runOnUiThread{code="";status=e.message?:"Confira o IP e tente novamente"}}finally{runOnUiThread{busy=false}}}}else{busy=true; Executors.newSingleThreadExecutor().execute{try{remote.completePair(code.trim());remote.connect(ip.trim()){ok,msg->runOnUiThread{connected=ok;status=msg}};runOnUiThread{status="Pareamento concluído; conectando…";show=false}}catch(e:Exception){runOnUiThread{status=e.message?:"Falha no pareamento"}}finally{runOnUiThread{busy=false}}}}}){Text(if(busy)"Conectando…" else if(code.isEmpty())"Iniciar" else "Parear")}},dismissButton={TextButton(onClick={show=false}){Text("Cancelar")}})
}
@Composable private fun Action(icon:androidx.compose.ui.graphics.vector.ImageVector,label:String,onClick:()->Unit){FilledIconButton(onClick=onClick,shape=CircleShape,colors=IconButtonDefaults.filledIconButtonColors(containerColor=Color(0xFF252C3A),contentColor=Color.White)){Icon(icon,label)}}


