package com.aicollab.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.UUID

private val Ink = Color(0xFF101827)
private val Panel = Color(0xFF1B2738)
private val Accent = Color(0xFF7C9CFF)
private val Muted = Color(0xFF9AA8BC)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { AICollabApp() }
    }
}

enum class AgentRole(val label: String, val description: String) {
    MANAGER("Manager", "วางแผนและกระจายงาน"),
    RESEARCHER("Researcher", "วิเคราะห์และรวบรวมข้อมูล"),
    DEVELOPER("Developer", "สร้างโค้ดและต้นแบบ"),
    DESIGNER("Designer", "ออกแบบประสบการณ์ใช้งาน"),
    TESTER("Tester", "ตรวจสอบและทดสอบ"),
    REVIEWER("Reviewer", "ตรวจคุณภาพผลงาน")
}

data class Agent(val id: String, val role: AgentRole, val modelName: String)
data class TaskEvent(val id: String = UUID.randomUUID().toString(), val agent: String, val message: String)
data class ModelEntry(val name: String, val engine: String, val status: String)

interface LocalModelProvider {
    val displayName: String
    suspend fun generate(model: String, prompt: String): String
}

class DemoLocalProvider : LocalModelProvider {
    override val displayName = "Demo (ยังไม่เชื่อมโมเดล)"
    override suspend fun generate(model: String, prompt: String): String {
        delay(650)
        return "[$model] รับงานแล้ว: ${prompt.take(180)}"
    }
}

class CollabViewModel : ViewModel() {
    private val provider: LocalModelProvider = DemoLocalProvider()
    var prompt by mutableStateOf("")
        private set
    var busy by mutableStateOf(false)
        private set
    var events by mutableStateOf(listOf(
        TaskEvent(agent = "System", message = "ยินดีต้อนรับสู่ AI COLLAB"),
        TaskEvent(agent = "System", message = "โหมดเริ่มต้นเป็น Demo — ยังไม่มีการเรียกใช้โมเดล AI จริง")
    ))
        private set
    var models by mutableStateOf(listOf(
        ModelEntry("Local model slot 1", "On-device adapter", "ยังไม่เชื่อมต่อ"),
        ModelEntry("Local model slot 2", "On-device adapter", "ยังไม่เชื่อมต่อ"),
        ModelEntry("Local model slot 3", "On-device adapter", "ยังไม่เชื่อมต่อ")
    ))
        private set
    val agents = listOf(
        Agent("manager", AgentRole.MANAGER, "Local model slot 1"),
        Agent("research", AgentRole.RESEARCHER, "Local model slot 1"),
        Agent("developer", AgentRole.DEVELOPER, "Local model slot 2"),
        Agent("designer", AgentRole.DESIGNER, "Local model slot 2"),
        Agent("tester", AgentRole.TESTER, "Local model slot 3"),
        Agent("reviewer", AgentRole.REVIEWER, "Local model slot 3")
    )

    fun updatePrompt(value: String) { prompt = value }
    fun sendTask() {
        val task = prompt.trim()
        if (task.isEmpty() || busy) return
        prompt = ""
        busy = true
        viewModelScope.launch {
            try {
                add("You", task)
                add("Manager", "กำลังแบ่งงานให้ทีม...")
                val plan = provider.generate("Local model slot 1", "แบ่งงานนี้เป็นขั้นตอน: $task")
                add("Manager", plan)
                for (agent in agents.filter { it.role != AgentRole.MANAGER }) {
                    val result = provider.generate(agent.modelName, "บทบาท: ${agent.role.label}. งาน: $task. แผน: $plan")
                    add(agent.role.label, result)
                }
                add("Manager", "ทีมทำงานครบตามลำดับสาธิตแล้ว กรุณาตรวจผลลัพธ์")
            } finally {
                busy = false
            }
        }
    }
    private fun add(agent: String, message: String) {
        events = events + TaskEvent(agent = agent, message = message)
    }
}

@Composable
fun AICollabApp(vm: CollabViewModel = viewModel()) {
    var tab by remember { mutableIntStateOf(0) }
    MaterialTheme(colorScheme = darkColorScheme(
        primary = Accent, background = Ink, surface = Panel,
        onBackground = Color.White, onSurface = Color.White
    )) {
        Scaffold(
            containerColor = Ink,
            bottomBar = {
                NavigationBar(containerColor = Panel) {
                    NavigationBarItem(selected = tab == 0, onClick = { tab = 0 },
                        icon = { Icon(Icons.Default.Groups, null) }, label = { Text("ทีม AI") })
                    NavigationBarItem(selected = tab == 1, onClick = { tab = 1 },
                        icon = { Icon(Icons.Default.Hub, null) }, label = { Text("โมเดล") })
                    NavigationBarItem(selected = tab == 2, onClick = { tab = 2 },
                        icon = { Icon(Icons.Default.AccountTree, null) }, label = { Text("Workflow") })
                }
            }
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Hub, contentDescription = null, tint = Accent, modifier = Modifier.size(32.dp))
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("AI COLLAB", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Text("LOCAL MULTI-AGENT WORKSPACE", color = Muted, style = MaterialTheme.typography.labelSmall)
                    }
                }
                Spacer(Modifier.height(18.dp))
                when (tab) {
                    0 -> TeamScreen(vm)
                    1 -> ModelsScreen(vm)
                    else -> WorkflowScreen(vm)
                }
            }
        }
    }
}

@Composable
fun TeamScreen(vm: CollabViewModel) {
    Text("ทีมผู้ช่วย AI", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(10.dp))
    LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(vm.agents) { agent ->
            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(14.dp)) {
                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.SmartToy, null, tint = Accent, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(agent.role.label, fontWeight = FontWeight.SemiBold)
                        Text(agent.role.description, color = Muted, style = MaterialTheme.typography.bodySmall)
                    }
                    Text(agent.modelName.substringAfterLast(" "), color = Accent, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
    Card(colors = CardDefaults.cardColors(containerColor = Panel)) {
        Column(Modifier.padding(12.dp)) {
            OutlinedTextField(
                value = vm.prompt, onValueChange = vm::updatePrompt,
                modifier = Modifier.fillMaxWidth(), label = { Text("สั่งงานทีม AI") },
                placeholder = { Text("เช่น วางแผนสร้างเกม RPG...") },
                minLines = 2, maxLines = 4
            )
            Spacer(Modifier.height(8.dp))
            Button(onClick = vm::sendTask, enabled = !vm.busy && vm.prompt.isNotBlank(),
                modifier = Modifier.fillMaxWidth()) {
                if (vm.busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                else Icon(Icons.Default.PlayArrow, null)
                Spacer(Modifier.width(6.dp))
                Text(if (vm.busy) "กำลังทำงาน..." else "เริ่มทำงานร่วมกัน")
            }
        }
    }
}

@Composable
fun ModelsScreen(vm: CollabViewModel) {
    Text("Local Model Center", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(6.dp))
    Text("ช่องเชื่อมต่อโมเดลบนอุปกรณ์นี้", color = Muted)
    Spacer(Modifier.height(12.dp))
    vm.models.forEach { model ->
        Card(Modifier.fillMaxWidth().padding(bottom = 8.dp), colors = CardDefaults.cardColors(containerColor = Panel)) {
            Column(Modifier.padding(14.dp)) {
                Text(model.name, fontWeight = FontWeight.Bold)
                Text(model.engine, color = Muted, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Circle, null, tint = Color(0xFFFFC266), modifier = Modifier.size(9.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(model.status, color = Color(0xFFFFC266), style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
    Card(colors = CardDefaults.cardColors(containerColor = Panel)) {
        Text("รองรับการเพิ่ม Adapter สำหรับ inference engine ในเครื่อง เช่น llama.cpp หรือ MediaPipe โดยต้องติดตั้ง/นำเข้าโมเดลที่เข้ากันได้และทดสอบกับอุปกรณ์จริง", Modifier.padding(14.dp), color = Muted)
    }
}

@Composable
fun WorkflowScreen(vm: CollabViewModel) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("บันทึกการทำงาน", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Spacer(Modifier.weight(1f))
        Text("${vm.events.size} events", color = Muted, style = MaterialTheme.typography.labelSmall)
    }
    Spacer(Modifier.height(10.dp))
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(vm.events.reversed()) { event ->
            Card(colors = CardDefaults.cardColors(containerColor = Panel)) {
                Column(Modifier.fillMaxWidth().padding(12.dp)) {
                    Text(event.agent, color = Accent, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(event.message, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}
